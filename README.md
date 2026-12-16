# Gestão de Eventos API

API REST construída com Java 21, Spring Boot e Maven, junto ao banco de dados PostgreSQL.

## Pré-requisitos
- Docker
- Docker Compose

## Executando

### Configurar variáveis de ambiente

Copie o arquivo de exemplo para criar o `.env`:

```bash
cp .env.example .env
```

### Validar a configuração

```bash
docker compose config
```

### Subir os serviços

```bash
docker compose up --build -d
```

- O serviço `backend` inicia a API na porta `8080` (`http://localhost:8080`).

- Caso a porta `8080` da máquina já esteja em uso por outro processo, você pode publicar em outra porta local:

```bash
APP_PORT=8081 docker compose up --build -d
```

### Consultar status e logs

```bash
docker compose ps
docker compose logs -f backend
docker compose logs -f db
```

### Parar os containers

```bash
docker compose down
```

Parar os containers e remover o volume do banco:

```bash
docker compose down -v
```
