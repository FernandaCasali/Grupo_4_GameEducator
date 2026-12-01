# GameEducator — Educação Continuada Gamificada com IA

**Grupo 4 · Avaliação Final (AF) de DevOps e QA**

| Integrante (nome completo) | RA | Requisitos que implementou |
|---|---|---|
| Fernanda Theodoro Casali | 235329 | _(preencher)_ |
| Carolina Leamari | 235249 | _(preencher)_ |
| Eduarda Gomes Abreu e Almeida | 236021 | _(preencher)_ |
| _(preencher, se houver)_ | _(preencher)_ | _(preencher)_ |

**Data da apresentação:** _(preencher: dd/mm/aaaa)_ · **Repositório:** https://github.com/FernandaCasali/Grupo_4_GameEducator

> Roteiro da apresentação: [1. Problema](#1-problema-da-af) → [2. Requisitos](#2-requisitos) → [3. C4](#3-arquitetura-c4) → [4. Serviços e módulos](#4-serviços-e-módulos) → [5. Microservices e gateway](#5-microservices-e-gateway) → [6. Hexagonal](#6-arquitetura-hexagonal-ports--adapters) → [7. Síncrono x assíncrono](#7-comunicação-síncrona-x-assíncrona) → [8. Qualidade](#8-qualidade) → [9. Como rodar](#9-como-rodar) → [10. Limitações](#10-limitações) → [11. Considerações finais](#11-considerações-finais)

---

## 1. Problema da AF

O GameEducator é uma plataforma de educação continuada gamificada: o colaborador faz cursos, acumula moedas pelo engajamento, desbloqueia cursos bônus e aparece num ranking. A AF pede para evoluir a plataforma com **Inteligência Artificial**, em dois estudos de caso:

- **Caso 1: IA a serviço do colaborador.** Classificar o nível de competência com Machine Learning, recomendar cursos com base nos documentos institucionais (RAG), oferecer um agente de IA que só age com autorização do colaborador e treinar o modelo de forma assíncrona, com status acompanhável.
- **Caso 2: isolar a IA das operações transacionais.** Treino de ML e agentes não podem degradar as operações do dia a dia (p95 ≤ 300 ms), cada parte precisa escalar sozinha, a IA fora do ar não pode derrubar o Core e os contratos que já existiam não podem mudar.

## 2. Requisitos

| Requisito | O que pede | Onde está no código | Responsável |
|---|---|---|---|
| **RF01** | Dados do colaborador para a IA | `backend/.../classificacao/application/ClassificacaoAppService.java` | _(preencher)_ |
| **RF02** | Classificação de competência com ML | `ia-service/app/ml.py`, `POST /api/alunos/{id}/competencia` | _(preencher)_ |
| **RF03** | Recomendação com RAG (documentos + LLM) | `ia-service/app/rag.py`, `backend/.../recomendacao/`, `GET /api/alunos/{id}/recomendacoes-rag` | _(preencher)_ |
| **RF04** | Agente de IA com autorização do colaborador | `backend/.../agentes/`, `ia-service/app/agente.py` | _(preencher)_ |
| **RF05** | Treino assíncrono do modelo com status | `backend/.../treinamento/`, `ia-service/app/worker.py`, `POST/GET /api/ml/treinamentos` | _(preencher)_ |
| **RNF01** | p95 ≤ 2 s com 300 usuários na IA | `carga/af-300-usuarios.js` (k6) | _(preencher)_ |
| **RNF02** | Treino aceito mesmo com o ML fora | `backend/.../treinamento/internal/RabbitTreinamentoPublisher.java` (fila durável) | _(preencher)_ |
| **RNF03** | Proteção de dados e acesso controlado do agente | `backend/.../agentes/application/AgenteAppService.java` (token, consentimento, auditoria) | _(preencher)_ |
| **RNF04** | IA evolui sem mexer no Core | Portas `*Port.java` + containers separados | _(preencher)_ |
| **RNF05** | Baixo custo | Modelo leve (regressão logística), TF-IDF sem banco vetorial, LLM só com chave | _(preencher)_ |
| **Caso 2** | p95 transacional ≤ 300 ms, escala independente, contratos preservados | `docker-compose.yml` (limites por serviço), `ranking/application/RankingAppService.java` (leitura leve) | _(preencher)_ |
| **Extra: Spring AI** | LLM também no Core: feedback de desempenho | `backend/.../feedback/`, `GET /api/alunos/{id}/feedback-ia?nota=` | _(preencher)_ |
| **Extra: Gateway** | Ponto único de entrada dos microservices | `gateway/` (Spring Cloud Gateway) | _(preencher)_ |
| **Extra: Front** | Telas da AF rodando no Docker | `frontend/src/views/`, `frontend/Dockerfile` | _(preencher)_ |

Detalhamento (ASRs, ADR-AF1 a ADR-AF6, roteiro de evidências): [docs/af/README.md](docs/af/README.md).

## 3. Arquitetura (C4)

Os diagramas seguem o `docker-compose.yml` real.

### Nível 1 — Contexto

```mermaid
C4Context
    title GameEducator - Contexto

    Person(colab, "Colaborador", "Faz cursos, acumula moedas, pede classificação, recomendação, orientação e feedback")
    Person(ops, "Equipe de operação / RH", "Acompanha métricas e dispara o treino do modelo")
    System(ge, "GameEducator", "Plataforma de educação continuada gamificada com IA")
    System_Ext(gemini, "Google Gemini", "LLM (API): RAG, agente e feedback")
    System_Ext(disp, "Dispositivos do laboratório", "Enviam eventos de presença/uso por MQTT")

    Rel(colab, ge, "Usa pelo navegador", "HTTP")
    Rel(ops, ge, "Opera e observa", "HTTP / Grafana")
    Rel(ge, gemini, "Gera texto", "HTTPS")
    Rel(disp, ge, "Eventos", "MQTT")
```

### Nível 2 — Containers

```mermaid
C4Container
    title GameEducator - Containers

    Person(colab, "Colaborador")
    Person(ops, "Equipe de operação")

    System_Boundary(s, "GameEducator (docker compose)") {
        Container(fe, "frontend", "Vue 3 + Vite, nginx", "Telas do B1 e da AF")
        Container(gw, "gateway", "Spring Cloud Gateway WebMVC, Boot 4.2", ":8088 - rotas, CORS, timeout por rota, correlation-id")
        Container(core, "app (Core)", "Java 21, Spring Boot 4.1, Spring AI", "Monólito modular hexagonal com as regras de negócio")
        ContainerDb(db, "db", "PostgreSQL 16", "Dados transacionais")
        Container(ia, "ia-service", "Python, FastAPI", "ML em memória, RAG, agente")
        Container(worker, "ml-worker", "Python, scikit-learn", "Treina o modelo fora do Core")
        ContainerQueue(mq, "rabbitmq", "RabbitMQ 3.13", "Filas duráveis do treino")
        Container(iotgw, "iot-gateway", "Python", "MQTT -> HTTP para o Core")
        ContainerQueue(mqtt, "mosquitto", "MQTT", "Broker dos dispositivos")
        Container(obs, "prometheus + grafana", "", "Métricas e dashboards")
    }
    System_Ext(gemini, "Google Gemini", "LLM")

    Rel(colab, gw, "Navega e usa a API", "HTTP :8088")
    Rel(gw, fe, "/", "HTTP")
    Rel(gw, core, "/api/**, Swagger", "HTTP")
    Rel(gw, ia, "/ia/**", "HTTP")
    Rel(core, db, "Lê e grava", "JDBC")
    Rel(core, ia, "Classificar, RAG, agente", "HTTP/JSON + timeout + fallback")
    Rel(ia, core, "Ferramentas do agente", "HTTP + X-Agente-Token")
    Rel(core, mq, "Pedido de treino", "AMQP")
    Rel(mq, worker, "Entrega o pedido", "AMQP")
    Rel(worker, mq, "Resultado do treino", "AMQP")
    Rel(core, gemini, "Feedback (Spring AI)", "HTTPS")
    Rel(ia, gemini, "RAG e agente", "HTTPS")
    Rel(mqtt, iotgw, "Eventos QoS 1", "MQTT")
    Rel(iotgw, core, "POST /api/iot/eventos", "HTTP")
    Rel(obs, core, "Coleta métricas", "/actuator/prometheus")
    Rel(ops, obs, "Dashboards", "HTTP :3000")
```

### Nível 3 — Componentes do Core

Cada módulo tem `api` (contrato público), `application` (casos de uso e **portas**), `domain` (regras puras) e `internal` (**adapters**). Módulos só conversam pelo `api` de outro módulo.

```mermaid
C4Component
    title Core (app) - Componentes

    Container_Boundary(core, "Core - Spring Boot 4.1") {
        Component(aluno, "aluno", "módulo", "Cadastro e estado do aluno. Porta AlunoRepositorio -> adapter JPA")
        Component(cursos, "cursos", "módulo", "Conclusão de curso e desbloqueio de bônus; publica CursoConcluidoEvent")
        Component(moedas, "moedas", "módulo", "Crédito de moedas e conversão em cripto (Premium)")
        Component(ranking, "ranking", "módulo", "Ranking com leitura leve listarResumos (Caso 2)")
        Component(conq, "conquistas", "módulo", "Conquistas do aluno")
        Component(notif, "notificacoes", "módulo", "Consome o evento @Async; porta NotificadorPort")
        Component(iot, "iot", "módulo", "Eventos do laboratório, idempotente por eventoId")
        Component(rec, "recomendacao", "módulo", "Recomendação (B1) e RAG (AF); portas RecomendadorPort e RecomendadorRagPort")
        Component(cls, "classificacao", "módulo", "Nível de competência; porta ClassificadorPort + fallback por regra")
        Component(trn, "treinamento", "módulo", "Pedido e status do treino; porta FilaTreinamentoPort -> RabbitMQ")
        Component(age, "agentes", "módulo", "Consentimento, token, auditoria e ferramentas /api/agente/**")
        Component(fb, "feedback", "módulo", "Feedback com Spring AI; porta GeradorTextoPort -> ChatClient")
    }
    ContainerDb(db, "PostgreSQL")
    Container(ia, "ia-service")
    ContainerQueue(mq, "RabbitMQ")
    System_Ext(gemini, "Google Gemini")

    Rel(cursos, aluno, "api")
    Rel(moedas, aluno, "api")
    Rel(ranking, aluno, "api")
    Rel(conq, aluno, "api")
    Rel(cursos, notif, "CursoConcluidoEvent (em processo)")
    Rel(rec, aluno, "api")
    Rel(cls, aluno, "api")
    Rel(age, cls, "api")
    Rel(age, rec, "api")
    Rel(fb, cls, "api")
    Rel(fb, aluno, "api")
    Rel(aluno, db, "JPA")
    Rel(cls, ia, "/classificar")
    Rel(rec, ia, "/recomendacoes, /rag/recomendar")
    Rel(age, ia, "/agente/orientar")
    Rel(trn, mq, "AMQP")
    Rel(fb, gemini, "Spring AI")
```

### Nível 3 — Componentes do ia-service

```mermaid
C4Component
    title ia-service / ml-worker - Componentes

    Container_Boundary(ia, "ia-service (FastAPI) - mesma imagem do ml-worker") {
        Component(main, "main.py", "FastAPI", "Rotas /classificar, /rag/recomendar, /agente/orientar, /recomendacoes, /modelo, /health")
        Component(ml, "ml.py", "scikit-learn", "Regressão logística em memória; recarrega o modelo novo do volume")
        Component(rag, "rag.py", "TF-IDF + google-genai", "Busca nos documentos e gera com o Gemini; sem LLM devolve só os trechos")
        Component(agente, "agente.py", "", "Usa 3 ferramentas do Core com X-Agente-Token e monta o plano")
        Component(worker, "worker.py", "pika", "python -m app.worker: consome a fila, treina e publica o resultado")
    }
    ContainerDb(vol, "volume modelos", "joblib")
    ContainerQueue(mq, "RabbitMQ")
    Container(core, "Core")
    System_Ext(gemini, "Google Gemini")

    Rel(main, ml, "classificar")
    Rel(main, rag, "recomendar")
    Rel(main, agente, "orientar")
    Rel(agente, core, "Ferramentas", "HTTP")
    Rel(agente, gemini, "Plano", "HTTPS")
    Rel(rag, gemini, "Geração", "HTTPS")
    Rel(ml, vol, "Lê o modelo")
    Rel(worker, vol, "Grava o modelo (escrita atômica)")
    Rel(worker, mq, "Consome e publica", "AMQP")
```

## 4. Serviços e módulos

| Serviço (container) | Tecnologia | Responsabilidade | Porta |
|---|---|---|---|
| `gateway` | Spring Cloud Gateway (Boot 4.2) | Entrada única: rotas, CORS, timeout por rota, correlation-id | **8088** |
| `frontend` | Vue 3 + Vite + nginx | Telas do B1 e da AF | 5173 |
| `app` (Core) | Spring Boot 4.1 + Spring AI | Regras de negócio (12 módulos abaixo) | 8080 (debug) |
| `ia-service` | Python + FastAPI | ML, RAG, agente | 8000 (debug) |
| `ml-worker` | Python + scikit-learn | Treino assíncrono | — |
| `rabbitmq` | RabbitMQ | Filas do treino | 5672 / 15672 |
| `db` / `pgadmin` | PostgreSQL 16 / pgAdmin | Persistência | 5432 / 5050 |
| `mosquitto` / `iot-gateway` | MQTT / Python | Eventos dos laboratórios | 1883 |
| `prometheus` / `grafana` | Observabilidade | Métricas e dashboards | 9090 / 3000 |

| Módulo do Core | Entrega | O que faz |
|---|---|---|
| `aluno` | AC1/B1 | Cadastro e estado do aluno (contrato `AlunoGateway`) |
| `cursos` | AC1/B1 | Conclusão de curso, desbloqueio de 3 cursos bônus |
| `moedas` | AC1/B1 | Crédito de moedas e conversão em cripto |
| `ranking` | B1/AF | Ranking; na AF passou a usar leitura leve (sem N+1) |
| `conquistas` | B1 | Conquistas do aluno |
| `notificacoes` | B1 | Notificação assíncrona de curso concluído, com reenvio |
| `iot` | B1 | Eventos dos dispositivos, idempotentes |
| `recomendacao` | B1/AF | Recomendação por regra (B1) e com RAG (AF) |
| `classificacao` | AF | Nível de competência com ML + fallback |
| `treinamento` | AF | Treino assíncrono via RabbitMQ |
| `agentes` | AF | Agente com consentimento, token e auditoria |
| `feedback` | AF | Feedback de desempenho com Spring AI |

## 5. Microservices e Gateway

O sistema roda como **microservices**: cada serviço tem processo, imagem, recursos (CPU/memória no compose) e ciclo de vida próprios. O **Core** concentra as regras de negócio (monólito modular por dentro, para não espalhar transações), e a **IA** fica em serviços separados: `ia-service` atende pedidos síncronos e o `ml-worker` treina em segundo plano. Assim a IA evolui, escala (`docker compose up --scale ml-worker=3`) e cai sem levar o Core junto.

O **API Gateway** é o ponto único de entrada (`http://localhost:8088`):

| Rota | Destino |
|---|---|
| `/api/**`, `/swagger-ui/**`, `/v3/api-docs/**` | Core (`app:8080`) |
| `/ia/**` | `ia-service:8000`, sem o prefixo `/ia` |
| `/actuator/health` | o próprio gateway |
| `/` e o resto | `frontend` |

**Por que o gateway:**

- **Clientes estáveis.** O front e o k6 só conhecem o gateway; os endereços internos podem mudar.
- **CORS em um lugar só.** O gateway responde CORS e remove o `Origin` antes de repassar, para o navegador não receber dois cabeçalhos.
- **Timeout por rota.** Circuit breaker com TimeLimiter: 504 se o serviço demorar, 503 se estiver fora, sempre em JSON e nunca 500.
- **Rastreio.** O `X-Correlation-Id` é repassado aos serviços e registrado no log.
- **Versão própria.** O gateway usa Spring Boot 4.2 + Spring Cloud 2026.0, e o Core continua no 4.1, porque nenhum Spring Cloud suporta o 4.1. Cada microservice evolui na sua versão ([ADR-AF6](docs/af/README.md)).

## 6. Arquitetura hexagonal (Ports & Adapters)

A regra de negócio não conhece tecnologia: `application` depende de **portas** (interfaces), e os **adapters** em `internal` implementam essas portas com HTTP, JPA, RabbitMQ ou Spring AI.

**Exemplo real: classificação de competência.**

```
ClassificacaoController (api)
   -> ClassificacaoAppService (application) --usa--> ClassificadorPort (porta, application)
                                                          ^ implementa
                                         IaServiceClassificador (adapter HTTP, internal) -> ia-service /classificar
   ia-service fora -> ClassificadorIndisponivelException -> RegraNivelFallback (domain, Java puro) -> degradado: true
```

Outros pares porta → adapter: `AlunoRepositorio` → `JpaAlunoRepositorio`, `FilaTreinamentoPort` → `RabbitTreinamentoPublisher`, `RecomendadorRagPort` → `IaServiceRecomendadorRag`, `AgenteIaPort` → `IaServiceAgente`, `GeradorTextoPort` → `SpringAiGeradorTexto`, `NotificadorPort` → `LogNotificador`. Nos testes, os adapters são trocados por versões em memória ou falsas, sem Spring, sem rede e sem banco.

**As regras são verificadas por teste** (`FronteirasModulosTest`, ArchUnit), e o build quebra se alguém violar:

- `domain` não depende de Spring, Jakarta, `application`, `api` nem `internal`;
- `application` não depende de `internal` nem de JPA/Spring Data;
- o `internal` de cada módulo é privado;
- cada módulo só depende dos módulos permitidos, e não há ciclos;
- o agente não acessa a persistência do aluno;
- só os adapters conhecem o Spring AI e o SDK do Gemini.

## 7. Comunicação síncrona x assíncrona

| Chamada | Protocolo | Tipo | Por quê | Proteção |
|---|---|---|---|---|
| Navegador → gateway → Core / ia-service | HTTP/JSON | Síncrona | O usuário espera a resposta na tela | Timeout por rota no gateway (35 s / 10 s), 504/503 em JSON |
| Core → ia-service `/classificar` | HTTP/JSON | Síncrona | Inferência rápida (modelo em memória) e o usuário espera | Timeout 1,5 s → regra de domínio (`FALLBACK_REGRA`) |
| Core → ia-service `/rag/recomendar` | HTTP/JSON | Síncrona | Resposta imediata para o usuário | Timeout 15 s → texto de indisponível; sem LLM → só trechos |
| Core → ia-service `/agente/orientar` | HTTP/JSON | Síncrona | Conversa com o usuário | Timeout 30 s; consentimento + auditoria |
| ia-service → Core `/api/agente/**` | HTTP/JSON | Síncrona | O agente precisa dos dados para decidir | `X-Agente-Token` + consentimento, tudo auditado |
| Core → Gemini (Spring AI) | HTTPS | Síncrona | Feedback na tela | Timeout 20 s, sem retry → feedback por regra |
| Core → RabbitMQ → ml-worker → RabbitMQ → Core | AMQP | **Assíncrona** | Treinar leva de segundos a minutos e o pedido precisa ser aceito mesmo com o ML fora (RNF02) | **Fila durável + mensagem persistente**, ACK manual, `prefetch=1`; responde **202** na hora e o status vai de PENDENTE a CONCLUIDO |
| `cursos` → `notificacoes` | Evento em processo (`@Async`) | **Assíncrona** | Notificar não pode atrasar nem quebrar a conclusão do curso | Falha isolada, reenvio manual |
| Dispositivos → Mosquitto → iot-gateway → Core | MQTT QoS 1 → HTTP | **Assíncrona** até o gateway | Dispositivo não pode depender do Core estar no ar | Sessão persistente, idempotência por `eventoId` |

**Regra usada:** síncrono quando o usuário espera e a resposta é rápida, sempre com timeout e fallback; assíncrono quando o trabalho é demorado, precisa sobreviver a falhas ou não deve atrasar a operação principal.

## 8. Qualidade

| Item | Resultado | Evidência |
|---|---|---|
| Core: JUnit + ArchUnit | **232 testes**, 0 falhas | [build-100.png](docs/af/evidencias/build-100.png) |
| Core: cobertura JaCoCo | **100% de linha e de branch**, e o build quebra abaixo disso | [jacoco-100.png](docs/af/evidencias/jacoco-100.png) |
| Gateway: testes de integração | **14 testes** (rotas, CORS, correlation-id, 504, 503), JaCoCo 100% | `cd gateway && mvn verify` |
| ia-service: pytest | **32 testes** | [pytest.png](docs/af/evidencias/pytest.png) |
| Front: vitest | 7 testes do cliente da API | `cd frontend && npm test` |
| Jenkins | Estágios paralelos: Core, Gateway, ia-service, iot-gateway | [Jenkinsfile](Jenkinsfile), [d6-1-pipeline-verde.png](docs/arquitetura/evidencias/d6-1-pipeline-verde.png) |
| Carga (k6) | 300 usuários na IA + carga transacional pelo gateway | `docker compose --profile carga run --rm k6` |

Evidências funcionais: [rf02-classificacao.png](docs/af/evidencias/rf02-classificacao.png) · [rf03-rag.png](docs/af/evidencias/rf03-rag.png) · [rf05-treino-status.png](docs/af/evidencias/rf05-treino-status.png) · [rnf02-fila.png](docs/af/evidencias/rnf02-fila.png) · [rnf02-concluido.png](docs/af/evidencias/rnf02-concluido.png). Roteiro completo em [docs/af/README.md](docs/af/README.md#7-roteiro-de-evidências-prints-para-docsafevidencias).

## 9. Como rodar

Um único comando sobe tudo (front, gateway, Core, IA, fila, banco e observabilidade):

```bash
docker compose up --build
```

| O quê | URL |
|---|---|
| **Front (entrada principal)** | http://localhost:8088 |
| API pelo gateway | http://localhost:8088/api/alunos · http://localhost:8088/ia/health |
| Swagger | http://localhost:8088/swagger-ui/index.html |
| Saúde do gateway | http://localhost:8088/actuator/health |
| RabbitMQ | http://localhost:15672 (`guest` / `guest`) |
| Grafana | http://localhost:3000 (`admin` / `admin`) → GameEducator |
| Prometheus | http://localhost:9090 |

**Gemini (opcional).** Sem chave tudo sobe e funciona: RAG, agente e feedback respondem em **modo degradado**. Para usar o LLM:

```bash
cp .env.example .env    # e preencha GEMINI_API_KEY (o .env não vai para o git)
docker compose up --build
```

Teste de carga: `docker compose --profile carga run --rm k6`.

## 10. Limitações

- **Estado em memória.** Status do treino, consentimento e auditoria do agente ficam em memória na PoC e se perdem se o Core reiniciar. Em produção iriam para o PostgreSQL atrás das mesmas portas (`TreinamentoRepositorio`, `ConsentimentoRepositorio`, `AuditoriaRepositorio`).
- **Segurança do agente.** O token do agente é fixo (`X-Agente-Token`), sem OAuth2, escopos ou rotação.
- **Consentimento sem login.** O consentimento é dado por ID de aluno, sem autenticação do colaborador.
- **RAG simples.** O RAG usa TF-IDF, sem embeddings nem banco vetorial: não entende sinônimos. A troca fica atrás da mesma porta.
- **Dependência do provedor de LLM.** Vimos dois incidentes reais nos testes: modelo descontinuado (**404**, `gemini-2.5-flash` → `gemini-3.8-flash`) e sobrecarga (**503 UNAVAILABLE**). Nos dois o sistema respondeu degradado, sem erro para o usuário, mas sem o texto gerado.
- **Gateway básico.** Não há rate limit nem autenticação no gateway (o filtro Bucket4j do Spring Cloud Gateway seria o próximo passo).
- **Duas versões do Spring Boot.** O Core usa 4.1 e o gateway 4.2, então são duas para acompanhar.

## 11. Considerações finais

A PoC mostra que dá para colocar IA no GameEducator **sem pôr o Core em risco**. A IA ficou em serviços separados, atrás de portas, com timeout e fallback em toda chamada síncrona. O treino é assíncrono por fila durável, e o gateway virou a porta de entrada única. As decisões foram tomadas por evidência, não por catálogo: cada uma tem ADR, teste automatizado (100% de cobertura e regras de arquitetura no build) e medição (k6, Prometheus e Grafana). Os incidentes reais com o provedor de LLM confirmaram na prática a escolha de degradar em vez de falhar.

**Próximos passos:** persistir status, consentimento e auditoria; OAuth2 para o agente e login para o colaborador; embeddings no RAG; rate limit e autenticação no gateway.

---

## Anexo — Entregas anteriores (mantidas como estavam)

Conteúdo das entregas AC1 (ATDD) e B1, preservado para referência. A documentação completa do B1 (Desafios 1 a 6, ADR-001 a ADR-006) está em [docs/arquitetura/README.md](docs/arquitetura/README.md).

### Estudo de caso original (ATDD)

Estudo de caso desenvolvido em aula aplicando **ATDD** (Acceptance Test-Driven
Development), integrando o fluxo **User Stories → BDD (Scenarios / Acceptance
Criteria) → TDD**.

#### Descrição do estudo de caso

Case **Educação Continuada Gamificada**, apresentado em aula.

Plataforma de cursos online em que o aluno acumula moedas conforme seu
engajamento (conclusão de cursos e participação no fórum), acompanha saldo e
histórico, tem novos cursos liberados automaticamente ao atingir bom
desempenho e, no plano Premium, pode converter as moedas acumuladas em
criptomoeda. O objetivo é incentivar o progresso contínuo na trilha de
aprendizagem por meio de recompensas e gamificação.

#### Equipe e User Stories

Cada integrante redigiu **uma User Story**. Identificação de quem escreveu cada uma:

| Integrante | US redigida | Perfil | Resumo da US |
|---|---|---|---|
| **Carolina** | US1 | ALU | COMO aluno, QUERO acumular moedas conforme meu engajamento e visualizar saldo e histórico, PARA acompanhar meu progresso e as recompensas conquistadas. |
| **Eduarda** | US2 | ALU | COMO aluno, QUERO que o sistema libere automaticamente 3 novos cursos ao concluir um curso com média ≥ 7,0, PARA avançar na trilha sem depender de liberação manual. |
| **Fernanda** | US3 | ALU-PREM | COMO aluno Premium (12 cursos conquistados), QUERO converter as moedas acumuladas em criptomoeda de forma segura e com câmbio transparente, PARA ter liberdade de decidir como usar minhas recompensas. |

#### US escolhida para o desenvolvimento

A US escolhida como foco do desenvolvimento foi a **US2 — Liberação automática
de 3 novos cursos ao concluir um curso com média ≥ 7,0 (Eduarda)**, que originou
os cenários de liberação automática, bloqueio por limite de plano e verificação
de elegibilidade explorados nos BDDs e TDDs abaixo.

#### BDDs e TDDs por integrante

Os BDDs foram escritos de forma cruzada: cada integrante ficou **responsável
(Resp.)** por detalhar os critérios de aceitação (Given/When/Then) em três (3) TDDs


##### Carolina — BDD e TDDs da US2 (bloqueio por limite do plano)

**BDD**
- **Given** o aluno concluiu um curso elegível **And** já possui o número máximo de cursos do plano
- **When** o sistema tenta liberar 3 novos cursos **And** verifica o limite do plano
- **Then** a liberação deve ser bloqueada **And** o aluno deve ser notificado do limite atingido

**TDDs**

| TDD | SCENARIO (Green) | EXECUTION (Blue) | RESULTS / ASSERTS (Red) |
|---|---|---|---|
| `naoDeveLiberarQuandoLimiteDoPlanoAtingido` | `var aluno = new Aluno("Eduarda");` `aluno.setPlano(new Plano("Basico", 10));` `aluno.setTotalCursos(10);` `var curso = new Curso("Redes");` `curso.setStatus(StatusCurso.CONCLUIDO);` `var service = new AlunoService();` | `service.processarDesbloqueio(aluno, curso, 8.0);` | `assertEquals(0, aluno.getCursosDesbloqueados().size());` |
| `deveNotificarSobreLimiteAtingido` | `var aluno = new Aluno("Eduarda");` `aluno.setPlano(new Plano("Basico", 10));` `aluno.setTotalCursos(10);` `var curso = new Curso("Redes");` `curso.setStatus(StatusCurso.CONCLUIDO);` `var service = new AlunoService();` | `service.processarDesbloqueio(aluno, curso, 8.0);` | `assertTrue(aluno.getNotificacoes().contains("LIMITE_ATINGIDO"));` |
| `deveLiberarQuandoAbaixoDoLimiteDoPlano` | `var aluno = new Aluno("Eduarda");` `aluno.setPlano(new Plano("Basico", 10));` `aluno.setTotalCursos(5);` `var curso = new Curso("Redes");` `curso.setStatus(StatusCurso.CONCLUIDO);` `var service = new AlunoService();` | `service.processarDesbloqueio(aluno, curso, 8.0);` | `assertEquals(3, aluno.getCursosDesbloqueados().size());` |

##### Eduarda — BDD e TDDs da US3 (curso em andamento)

**BDD**
- **Given** o aluno está com um curso em andamento **And** ainda não o finalizou
- **When** o sistema verifica a elegibilidade para desbloqueio **And** o curso não está concluído
- **Then** nenhum cálculo de liberação deve ser realizado **And** nenhuma notificação deve ser enviada

**TDDs**

| TDD | SCENARIO (Green) | EXECUTION (Blue) | RESULTS / ASSERTS (Red) |
|---|---|---|---|
| `naoDeveLiberarSeCursoEmAndamento` | `var aluno = new Aluno("Fernanda");` `var curso = new Curso("Inteligência Artificial");` `curso.setStatus(StatusCurso.EM_ANDAMENTO);` `var service = new AlunoService();` | `service.verificarElegibilidade(aluno, curso);` | `assertEquals(0, aluno.getCursosDesbloqueados().size());` |
| `naoDeveNotificarSeCursoNaoConcluido` | `var aluno = new Aluno("Fernanda");` `var curso = new Curso("Inteligência Artificial");` `curso.setStatus(StatusCurso.EM_ANDAMENTO);` `var service = new AlunoService();` | `service.verificarElegibilidade(aluno, curso);` | `assertFalse(aluno.foiNotificado());` |
| `deveRetornarElegibilidadeFalsaParaCursoEmAndamento` | `var aluno = new Aluno("Fernanda");` `var curso = new Curso("Inteligência Artificial");` `curso.setStatus(StatusCurso.EM_ANDAMENTO);` `var service = new AlunoService();` | `boolean elegivel = service.verificarElegibilidade(aluno, curso);` | `assertFalse(elegivel);` |


##### Fernanda — BDD e TDDs da US1 (liberação por média > 7,0)

**BDD**
- **Given** o aluno está matriculado em um curso **And** concluiu todas as atividades
- **When** a média final é calculada como média > 7,0 **And** o desbloqueio é processado
- **Then** 3 novos cursos devem ser liberados no catálogo **And** o aluno deve ser notificado

**TDDs**

| TDD | SCENARIO (Green) | EXECUTION (Blue) | RESULTS / ASSERTS (Red) |
|---|---|---|---|
| `deveLiberar3CursosQuandoMediaAcimaDe7` | `var aluno = new Aluno("Carolina");` `var curso = new Curso("Lógica de Programação");` `curso.setStatus(StatusCurso.CONCLUIDO);` `var service = new AlunoService();` | `service.processarDesbloqueio(aluno, curso, 8.5);` | `assertEquals(3, aluno.getCursosDesbloqueados().size());` |
| `naoDeveLiberarQuandoMediaIgualOuMenorQue7` | `var aluno = new Aluno("Carolina");` `var curso = new Curso("Lógica de Programação");` `curso.setStatus(StatusCurso.CONCLUIDO);` `var service = new AlunoService();` | `service.processarDesbloqueio(aluno, curso, 6.9);` | `assertEquals(0, aluno.getCursosDesbloqueados().size());` |
| `deveNotificarAlunoAposLiberacao` | `var aluno = new Aluno("Carolina");` `var curso = new Curso("Lógica de Programação");` `curso.setStatus(StatusCurso.CONCLUIDO);` `var service = new AlunoService();` | `service.processarDesbloqueio(aluno, curso, 9.0);` | `assertTrue(aluno.foiNotificado());` |


### Tecnologias

- **Java**
- **Maven** (build e gerenciamento de dependências — `mvnw` incluído)
- **JUnit** (testes unitários / TDD)
- **BDD** (Gherkin: Given / When / Then)
- Desenvolvido no **IntelliJ IDEA**
- **Spring Boot 4** (Web, Data JPA)
- **H2** (perfil local) e **PostgreSQL** (perfil Docker)
- **pgAdmin** (administração do Postgres via container)
- **springdoc-openapi** (Swagger UI)
- **Vue 3 + Vite** (frontend)
- **Docker + Docker Compose**
- AF: **Spring AI** (Google Gemini), **Spring Cloud Gateway**, **FastAPI**, **scikit-learn**, **RabbitMQ**, **Vue Router**, **k6**, **Prometheus + Grafana**, **Jenkins**

### Estrutura do repositório

```
Grupo_4_GameEducator/
├── backend/               # Core Spring Boot (monólito modular hexagonal)
│   ├── src/main/          # módulos: aluno, cursos, moedas, ranking, conquistas, notificacoes,
│   │                      #          iot, recomendacao, classificacao, treinamento, agentes, feedback
│   ├── src/test/          # JUnit + ArchUnit (FronteirasModulosTest)
│   └── pom.xml
├── gateway/               # AF: API Gateway (Spring Cloud Gateway)
├── frontend/              # Vue 3 + Vite (telas do B1 e da AF) + Dockerfile/nginx
├── ia-service/            # Python FastAPI (ML, RAG, agente) e ml-worker
├── iot-gateway/           # B1/D5: MQTT -> Core
├── carga/                 # AF: script k6 (300 usuários)
├── observabilidade/       # Prometheus + Grafana
├── docs/
│   ├── af/                # AF: requisitos, ADRs, evidências
│   ├── arquitetura/       # B1: Desafios 1 a 6
│   └── evidencias/        # AC1: prints de RED/GREEN/BLUE, Postgres, H2
├── docker-compose.yml
├── Jenkinsfile
└── readme.md
```

### Execução local para desenvolvimento (sem Docker)

#### Backend local (H2)

    cd backend
    mvnw spring-boot:run

- API: http://localhost:8080/api/alunos
- Swagger: http://localhost:8080/swagger-ui/index.html
- Console H2: http://localhost:8080/h2-console (JDBC URL: `jdbc:h2:mem:gamificacaodb`)

#### Backend + PostgreSQL + pgAdmin via Docker

    docker compose up --build

- API: http://localhost:8080/api/alunos
- Swagger: http://localhost:8080/swagger-ui/index.html
- pgAdmin: http://localhost:5050 (login `admin@admin.com` / `admin`; servidor com host `db`, porta `5432`, usuário/senha `postgres`)

#### Frontend (Vue)

    cd frontend
    npm install
    npm run dev

Acesse http://localhost:5173. O front chama a API pelo gateway (`http://localhost:8088`); para apontar para outro endereço, use `VITE_API_URL`.

#### Observabilidade (B1 / D6): Prometheus + Grafana

    docker compose up --build

- Métricas do Core: http://localhost:8080/actuator/prometheus
- Prometheus: http://localhost:9090 (Status → Targets: `gameeducator-api` UP)
- Grafana: http://localhost:3000 (`admin` / `admin`) → Dashboards → GameEducator → **GameEducator - Core**

#### Pipeline (B1 / D6): Jenkins

O `Jenkinsfile` na raiz testa em paralelo o Core (JUnit + ArchUnit + cobertura mínima de 100%), o gateway (JUnit + cobertura de 100%), o `ia-service` e o `iot-gateway` (pytest).
Detalhes no `docs/arquitetura/README.md`, Desafio 6 (ADR-006).

#### AF (PoC de IA): classificação, RAG com Gemini, agente e treino assíncrono

    cp .env.example .env      # opcional: GEMINI_API_KEY (sem ela o RAG e o agente respondem em modo degradado)
    docker compose up --build

- RabbitMQ: http://localhost:15672 (`guest` / `guest`)
- ia-service: http://localhost:8000/docs
- Teste de carga (300 usuários): `docker compose --profile carga run --rm k6`
- Requisitos, C4, ASRs, ADRs e roteiro de evidências: `docs/af/README.md`

### Como executar os testes

Dentro da pasta backend/ (onde fica o Maven Wrapper):

```bash
# Linux / macOS
./mvnw test

# Windows
mvnw.cmd test
```

Ou, com Maven instalado globalmente:

```bash
cd backend && mvn verify       # Core: testes + ArchUnit + JaCoCo 100%
cd gateway && mvn verify       # Gateway
cd ia-service && python -m pytest -q
cd frontend && npm test
```

No **IntelliJ IDEA**: clique com o botão direito sobre a pasta 'backend/src/test' e
selecione **Run 'All Tests'**.

### Evidências (AC1)

Prints em `docs/evidencias/`:
- `red.png` — testes falhando antes da implementação do AlunoService
- `green.png` — testes passando após a implementação
- `blue-cobertura.png` — cobertura de 100% nos métodos do cenário trabalhado em grupo (JaCoCo)
- `postgres.png` — dados do aluno criado pela API, vistos no pgAdmin (PostgreSQL via Docker)
- `h2.png` — dados do aluno criado pela API, vistos no console do H2 (perfil local)
