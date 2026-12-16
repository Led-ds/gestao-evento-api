package br.com.alexsoares.gestaoeventos.application.resources;

import br.com.alexsoares.gestaoeventos.domain.entities.Evento;
import br.com.alexsoares.gestaoeventos.infrastructure.repositories.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EventoResourceIntegracaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventRepository eventRepository;

    @BeforeEach
    void limparBase() {
        eventRepository.deleteAll();
    }

    @Test
    @DisplayName("Deve listar eventos ativos paginados ignorando eventos excluídos logicamente")
    void deveListarEventosPaginadosIgnorandoExcluidos() throws Exception {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);

        eventRepository.save(Evento.construtor()
                .titulo("Fórum Nacional de Inovação Portuária 2027")
                .descricao("Encontro sobre logística marítima e automação de terminais")
                .inicioEm(agora.plusDays(1))
                .terminoEm(agora.plusDays(1).plusHours(3))
                .local("Terminal de Passageiros - Porto de Santos")
                .capacidade(150)
                .agora(agora)
                .criar());

        Evento excluido = Evento.construtor()
                .titulo("Evento Excluído")
                .inicioEm(agora.plusDays(2))
                .terminoEm(agora.plusDays(2).plusHours(2))
                .local("Sala 2")
                .capacidade(50)
                .agora(agora)
                .criar();
        excluido.excluirLogicamente(agora.plusMinutes(1));
        eventRepository.save(excluido);

        mockMvc.perform(get("/api/events")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title").value("Fórum Nacional de Inovação Portuária 2027"))
                .andExpect(jsonPath("$.content[0].status").value("DRAFT"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1));
    }
}
