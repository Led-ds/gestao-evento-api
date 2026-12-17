package br.com.alexsoares.gestaoeventos.application.resources;

import br.com.alexsoares.gestaoeventos.domain.entities.Evento;
import br.com.alexsoares.gestaoeventos.domain.entities.SituacaoEvento;
import br.com.alexsoares.gestaoeventos.domain.services.EventoFiltro;
import br.com.alexsoares.gestaoeventos.domain.services.EventoServico;
import br.com.alexsoares.gestaoeventos.infrastructure.repositories.EventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.in;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EventoResourceIntegracaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventoServico eventoServico;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void limparBase() {
        eventRepository.deleteAll();
    }

    @Test
    @DisplayName("POST cria evento como PUBLISHED e grava status PUBLISHED com deleted_at nulo")
    void deveCriarEventoComoPublicado() throws Exception {
        OffsetDateTime inicio = OffsetDateTime.now(ZoneOffset.UTC).withNano(0).plusDays(5);
        OffsetDateTime termino = inicio.plusHours(3);

        MvcResult result = mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadEvento(
                                "Fórum Nacional de Inovação Portuária 2027",
                                "Encontro sobre logística marítima",
                                inicio,
                                termino,
                                "Terminal de Passageiros - Porto de Santos",
                                150
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Fórum Nacional de Inovação Portuária 2027"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andReturn();

        String location = result.getResponse().getHeader("Location");
        assertThat(location).isNotBlank();
        Long id = Long.valueOf(location.substring(location.lastIndexOf('/') + 1));

        Map<String, Object> linha = jdbcTemplate.queryForMap(
                "SELECT status, deleted_at FROM events WHERE id = ?",
                id
        );
        assertThat(linha.get("STATUS")).isEqualTo("PUBLISHED");
        assertThat(linha.get("DELETED_AT")).isNull();
    }

    @Test
    @DisplayName("DELETE mantém linha, preenche deleted_at, sincroniza status, retorna como CANCELLED na listagem paginada e preserva 404 no GET por ID e PUT")
    void deveCancelarLogicamenteEIncluirNaListagemEPaginacao() throws Exception {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);
        OffsetDateTime inicio1 = agora.plusDays(1);
        OffsetDateTime inicio2 = agora.plusDays(2);

        Evento ativo = eventRepository.save(Evento.construtor()
                .titulo("Evento Ativo")
                .descricao("Descrição ativo")
                .inicioEm(inicio1)
                .terminoEm(inicio1.plusHours(3))
                .local("Auditório A")
                .capacidade(100)
                .agora(agora)
                .criar());

        Evento paraCancelar = eventRepository.save(Evento.construtor()
                .titulo("Evento Para Cancelar")
                .descricao("Descrição cancelar")
                .inicioEm(inicio2)
                .terminoEm(inicio2.plusHours(2))
                .local("Auditório B")
                .capacidade(50)
                .agora(agora)
                .criar());

        mockMvc.perform(delete("/api/events/{id}", paraCancelar.getId()))
                .andExpect(status().isNoContent());

        Map<String, Object> linhaCancelada = jdbcTemplate.queryForMap(
                "SELECT status, deleted_at FROM events WHERE id = ?",
                paraCancelar.getId()
        );
        assertThat(linhaCancelada.get("STATUS")).isEqualTo("CANCELLED");
        assertThat(linhaCancelada.get("DELETED_AT")).isNotNull();

        mockMvc.perform(get("/api/events")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[0].id").value(ativo.getId()))
                .andExpect(jsonPath("$.content[0].title").value("Evento Ativo"))
                .andExpect(jsonPath("$.content[0].status").value("PUBLISHED"))
                .andExpect(jsonPath("$.content[1].id").value(paraCancelar.getId()))
                .andExpect(jsonPath("$.content[1].title").value("Evento Para Cancelar"))
                .andExpect(jsonPath("$.content[1].status").value("CANCELLED"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        // Paginação com tamanho 1 confirma que totalElements e totalPages contam publicados + cancelados
        mockMvc.perform(get("/api/events")
                        .param("page", "1")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(paraCancelar.getId()))
                .andExpect(jsonPath("$.content[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // GET por ID preserva comportamento anterior (apenas ativos)
        mockMvc.perform(get("/api/events/{id}", paraCancelar.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/events/{id}", ativo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        // Evento cancelado não volta a ser editável
        mockMvc.perform(put("/api/events/{id}", paraCancelar.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadEvento(
                                "Tentativa de Edição",
                                "Não deveria editar",
                                inicio2.plusDays(1),
                                inicio2.plusDays(1).plusHours(2),
                                "Auditório B",
                                60
                        )))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Eventos cancelados não bloqueiam a agenda para cadastro ou edição no mesmo local e horário")
    void canceladosNaoBloqueiamAgenda() throws Exception {
        OffsetDateTime inicio = OffsetDateTime.now(ZoneOffset.UTC).withNano(0).plusDays(4);
        OffsetDateTime termino = inicio.plusHours(2);
        String local = "Sala Principal - Porto de Santos";

        MvcResult criacaoInicial = mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadEvento("Evento Original", "Desc", inicio, termino, local, 80)))
                .andExpect(status().isCreated())
                .andReturn();

        String location = criacaoInicial.getResponse().getHeader("Location");
        Long idOriginal = Long.valueOf(location.substring(location.lastIndexOf('/') + 1));

        // Enquanto publicado, bloqueia novo evento no mesmo local e horário
        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadEvento("Evento Conflitante", "Desc", inicio.plusMinutes(30), termino, local, 40)))
                .andExpect(status().isConflict());

        // Após DELETE lógico (cancelamento), o mesmo horário e local ficam livres
        mockMvc.perform(delete("/api/events/{id}", idOriginal))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadEvento("Novo Evento no Mesmo Horário", "Desc", inicio, termino, local, 90)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));

        mockMvc.perform(get("/api/events").param("page", "0").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    @DisplayName("Dados legados (DRAFT, COMPLETED e divergências com deleted_at) nunca vazam e apenas PUBLISHED/CANCELLED são serializados")
    void dadosLegadosNaoVazamEUnicosEstadosSerializados() throws Exception {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);

        inserirLinhaLegada("Legado Draft Ativo", "Local 1", agora.plusDays(1), agora.plusDays(1).plusHours(2), "DRAFT", null, agora);
        inserirLinhaLegada("Legado Completed Ativo", "Local 2", agora.plusDays(2), agora.plusDays(2).plusHours(2), "COMPLETED", null, agora);
        inserirLinhaLegada("Legado Cancelled Sem DeletedAt", "Local 3", agora.plusDays(3), agora.plusDays(3).plusHours(2), "CANCELLED", null, agora);
        inserirLinhaLegada("Legado Draft Excluido", "Local 4", agora.plusDays(4), agora.plusDays(4).plusHours(2), "DRAFT", agora.plusMinutes(1), agora);
        inserirLinhaLegada("Legado Published Excluido", "Local 5", agora.plusDays(5), agora.plusDays(5).plusHours(2), "PUBLISHED", agora.plusMinutes(2), agora);
        inserirLinhaLegada("Legado Completed Excluido", "Local 6", agora.plusDays(6), agora.plusDays(6).plusHours(2), "COMPLETED", agora.plusMinutes(3), agora);

        mockMvc.perform(get("/api/events")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(6)))
                .andExpect(jsonPath("$.totalElements").value(6))
                .andExpect(jsonPath("$.content[*].status", everyItem(in(new String[]{"PUBLISHED", "CANCELLED"}))))
                .andExpect(jsonPath("$.content[0].title").value("Legado Draft Ativo"))
                .andExpect(jsonPath("$.content[0].status").value("PUBLISHED"))
                .andExpect(jsonPath("$.content[1].title").value("Legado Completed Ativo"))
                .andExpect(jsonPath("$.content[1].status").value("PUBLISHED"))
                .andExpect(jsonPath("$.content[2].title").value("Legado Cancelled Sem DeletedAt"))
                .andExpect(jsonPath("$.content[2].status").value("PUBLISHED"))
                .andExpect(jsonPath("$.content[3].title").value("Legado Draft Excluido"))
                .andExpect(jsonPath("$.content[3].status").value("CANCELLED"))
                .andExpect(jsonPath("$.content[4].title").value("Legado Published Excluido"))
                .andExpect(jsonPath("$.content[4].status").value("CANCELLED"))
                .andExpect(jsonPath("$.content[5].title").value("Legado Completed Excluido"))
                .andExpect(jsonPath("$.content[5].status").value("CANCELLED"));

        // Filtros não relacionados e filtro por situação baseado em deleted_at continuam funcionando
        var paginaBusca = eventoServico.listar(
                new EventoFiltro("Excluido", null, null, null),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "inicioEm"))
        );
        assertThat(paginaBusca.totalElementos()).isEqualTo(3);
        assertThat(paginaBusca.conteudo()).extracting("situacao").containsOnly("CANCELLED");

        var paginaPublicados = eventoServico.listar(
                new EventoFiltro(null, SituacaoEvento.PUBLICADO, null, null),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "inicioEm"))
        );
        assertThat(paginaPublicados.totalElementos()).isEqualTo(3);
        assertThat(paginaPublicados.conteudo()).extracting("situacao").containsOnly("PUBLISHED");
    }

    @Test
    @DisplayName("GET /api/events filtra por search, status, startFrom, startTo (inclusivos), combinação e paginação filtrada")
    void deveFiltrarEventosViaQueryParamsEPaginacao() throws Exception {
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC).withNano(0);
        OffsetDateTime d1 = agora.plusDays(1);
        OffsetDateTime d2 = agora.plusDays(2);
        OffsetDateTime d3 = agora.plusDays(3);
        OffsetDateTime d4 = agora.plusDays(4);

        Evento e1 = eventRepository.save(Evento.construtor()
                .titulo("Fórum Portuário Norte")
                .descricao("Desc 1")
                .inicioEm(d1)
                .terminoEm(d1.plusHours(2))
                .local("Porto de Santos")
                .capacidade(100)
                .agora(agora)
                .criar());

        Evento e2 = eventRepository.save(Evento.construtor()
                .titulo("Workshop Java")
                .descricao("Desc 2")
                .inicioEm(d2)
                .terminoEm(d2.plusHours(2))
                .local("Porto de Santos")
                .capacidade(80)
                .agora(agora)
                .criar());

        Evento e3 = eventRepository.save(Evento.construtor()
                .titulo("Seminário Portuário Sul")
                .descricao("Desc 3")
                .inicioEm(d3)
                .terminoEm(d3.plusHours(2))
                .local("Auditório Central")
                .capacidade(60)
                .agora(agora)
                .criar());
        mockMvc.perform(delete("/api/events/{id}", e3.getId())).andExpect(status().isNoContent());

        Evento e4 = eventRepository.save(Evento.construtor()
                .titulo("Congresso Cloud")
                .descricao("Desc 4")
                .inicioEm(d4)
                .terminoEm(d4.plusHours(2))
                .local("Centro de Convenções")
                .capacidade(200)
                .agora(agora)
                .criar());

        // 1. search (título ou local, case-insensitive)
        mockMvc.perform(get("/api/events").param("search", "santos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(e1.getId()))
                .andExpect(jsonPath("$.content[1].id").value(e2.getId()));

        // 2. status (PUBLISHED e CANCELLED)
        mockMvc.perform(get("/api/events").param("status", "PUBLISHED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[*].status", everyItem(in(new String[]{"PUBLISHED"}))));

        mockMvc.perform(get("/api/events").param("status", "CANCELLED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(e3.getId()))
                .andExpect(jsonPath("$.content[0].status").value("CANCELLED"));

        // 3. startFrom inclusivo (com offset diferente de UTC representando o mesmo instante)
        String d2ComOffset = d2.withOffsetSameInstant(ZoneOffset.ofHours(-3)).toString();
        mockMvc.perform(get("/api/events").param("startFrom", d2ComOffset))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].id").value(e2.getId()));

        // 4. startTo inclusivo
        mockMvc.perform(get("/api/events").param("startTo", d2.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(e1.getId()))
                .andExpect(jsonPath("$.content[1].id").value(e2.getId()));

        // 5. Combinação + paginação filtrada (search=portuário + status=PUBLISHED + período)
        mockMvc.perform(get("/api/events")
                        .param("search", "santos")
                        .param("status", "PUBLISHED")
                        .param("startFrom", d1.toString())
                        .param("startTo", d4.toString())
                        .param("page", "1")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(e2.getId()));

        assertThat(e4.getId()).isNotNull();
    }

    @Test
    @DisplayName("GET /api/events retorna 400 ApiError para status inválido, data malformada e intervalo invertido")
    void deveRetornar400ParaFiltrosInvalidos() throws Exception {
        // Status inválido (incluindo nome interno do enum Java)
        mockMvc.perform(get("/api/events").param("status", "PUBLICADO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/events").param("status", "DRAFT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());

        // Data malformada
        mockMvc.perform(get("/api/events").param("startFrom", "2027-05-10"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/events").param("startTo", "data-invalida"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());

        // Intervalo invertido (startTo < startFrom)
        mockMvc.perform(get("/api/events")
                        .param("startFrom", "2027-05-10T18:00:00-03:00")
                        .param("startTo", "2027-05-10T09:00:00-03:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    private void inserirLinhaLegada(
            String titulo,
            String local,
            OffsetDateTime inicio,
            OffsetDateTime termino,
            String statusLegado,
            OffsetDateTime deletedAt,
            OffsetDateTime agora
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO events (
                    title, description, start_at, end_at, location, capacity,
                    registered_count, status, created_at, updated_at, deleted_at, version
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                titulo,
                "Legado",
                Timestamp.from(inicio.toInstant()),
                Timestamp.from(termino.toInstant()),
                local,
                50,
                0,
                statusLegado,
                Timestamp.from(agora.toInstant()),
                Timestamp.from(agora.toInstant()),
                deletedAt == null ? null : Timestamp.from(deletedAt.toInstant()),
                0L
        );
    }

    private String payloadEvento(
            String titulo,
            String descricao,
            OffsetDateTime inicio,
            OffsetDateTime termino,
            String local,
            int capacidade
    ) {
        return """
                {
                  "title": "%s",
                  "description": "%s",
                  "startAt": "%s",
                  "endAt": "%s",
                  "location": "%s",
                  "capacity": %d
                }
                """.formatted(titulo, descricao, inicio, termino, local, capacidade);
    }
}
