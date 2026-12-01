# AF — Prova de Conceito (PoC): IA no GameEducator

Esta PoC evolui o monólito modular do B1 para atender **os dois estudos de caso da AF**:

- **Caso 1:** classificação por ML, recomendação com RAG, agentes de IA com autorização do colaborador e treino assíncrono do modelo.
- **Caso 2:** isolar o treino de ML e os agentes das operações transacionais, sem mudar os contratos que já existem.

## 1. Requisitos atendidos e onde estão

| Requisito | Como a PoC atende | Onde está |
|---|---|---|
| **RF01** Dados do colaborador para a IA | O Core monta a entrada com os dados do aluno (cursos, moedas, cursos liberados) e envia só o necessário | `classificacao/application/ClassificacaoAppService` |
| **RF02** Classificação de competência (ML) | Regressão logística (scikit-learn) treinada num dataset de 600 colaboradores; o modelo fica carregado em memória | `ia-service/app/ml.py`, `POST /api/alunos/{id}/competencia` |
| **RF03** Recomendação com RAG | Busca TF-IDF nos documentos institucionais (`ia-service/documentos/`) + geração com **Gemini**; a resposta traz as fontes usadas | `ia-service/app/rag.py`, `GET /api/alunos/{id}/recomendacoes-rag` |
| **RF04** Agente de IA com autorização | O colaborador autoriza o agente; o agente usa 3 ferramentas do Core (contexto, competência, recomendações) | `agentes/`, `ia-service/app/agente.py` |
| **RF05** Status do treino | `POST /api/ml/treinamentos` → **202** com `id`; `GET /api/ml/treinamentos/{id}` mostra PENDENTE → CONCLUIDO/FALHOU com acurácia e F1 | `treinamento/`, `ia-service/app/worker.py` |
| **Extra — Spring AI** Feedback personalizado de desempenho | O **Core** junta os dados do aluno e o nível de competência (classificação) e pede ao Gemini, via **Spring AI `ChatClient`**, um feedback de até 5 frases com pontos fortes e próximos passos. Sem chave, com erro ou timeout: texto por regra de domínio (`degradado: true`, `origem: FALLBACK_REGRA`) | `feedback/`, `GET /api/alunos/{id}/feedback-ia?nota=` |
| **RNF01** p95 ≤ 2 s com 300 usuários | Inferência em memória, timeouts curtos e fallback; medido com k6 | `carga/af-300-usuarios.js` |
| **RNF02** Treino aceito com ML fora | Quem publica na fila é o **Core**; fila durável + mensagem persistente: com o `ml-worker` parado o pedido é aceito e espera na fila | `treinamento/internal/RabbitTreinamentoPublisher` |
| **RNF03** Proteção de dados e acesso do agente | Consentimento (padrão: negado), token próprio do agente, dados mínimos, auditoria de todo acesso (permitido ou negado) | `agentes/application/AgenteAppService` |
| **RNF04** Evolução independente da IA | ia-service e ml-worker são containers separados, com contrato HTTP/JSON e fila; o Core depende de **portas** | `*Port.java`, `docker-compose.yml` |
| **RNF05** Baixo custo | Modelo leve (logreg), TF-IDF sem banco vetorial, Gemini só quando há chave, tudo em Docker Compose | — |
| **Caso 2** p95 ≤ 300 ms transacional | Treino e agente rodam fora do Core, com limites de CPU/memória próprios; ranking usa leitura leve (`listarResumos`) | `docker-compose.yml`, `ranking/application/RankingAppService` |
| **Caso 2** 99,9% / escala independente | Cada parte é um serviço: escala com `docker compose up --scale ml-worker=3`; IA fora não derruba o Core (modo degradado) | — |
| **Caso 2** contratos preservados | Nenhum endpoint existente mudou; tudo de IA é endpoint novo | — |

## 2. C4 — Nível 2 (Containers)

```mermaid
C4Container
    title GameEducator + IA - Containers (AF)

    Person(colab, "Colaborador")
    Person(ops, "Equipe de operação")

    System_Boundary(s, "GameEducator") {
        Container(fe, "Front-end", "Vue 3 + Vite (nginx)", "Dashboard do B1 + telas da AF")
        Container(gw, "API Gateway", "Spring Cloud Gateway (WebMVC) + Boot 4.2", "Ponto único de entrada :8088 — rotas, CORS, timeout por rota, correlation-id")
        Container(core, "Core", "Java 21 + Spring Boot 4 + Spring AI", "Módulos: aluno, cursos, moedas, ranking... + classificacao, recomendacao (RAG), agentes, treinamento, feedback (Spring AI)")
        ContainerDb(db, "PostgreSQL", "16", "Dados transacionais")
        Container(ia, "ia-service", "Python + FastAPI", "/classificar (modelo em memória), /rag/recomendar, /agente/orientar")
        Container(worker, "ml-worker", "Python + scikit-learn", "Consome a fila e treina o modelo")
        ContainerQueue(mq, "RabbitMQ", "3.13", "ml.treinamento.solicitado / ml.treinamento.concluido (duráveis)")
        ContainerDb(vol, "Volume modelos", "joblib", "Modelo treinado, compartilhado ia-service ↔ ml-worker")
        Container(obs, "Prometheus + Grafana", "", "Métricas e dashboards")
    }
    System_Ext(gemini, "Google Gemini", "LLM (API)")

    Rel(colab, gw, "Usa (navegador)", "HTTP :8088")
    Rel(gw, fe, "/ (telas)", "HTTP")
    Rel(fe, gw, "Chama a API (no navegador)", "HTTP/JSON :8088")
    Rel(gw, core, "/api/**, Swagger", "HTTP + timeout 35 s")
    Rel(gw, ia, "/ia/** (sem o prefixo)", "HTTP + timeout 35 s")
    Rel(core, db, "Lê e grava", "JDBC")
    Rel(core, ia, "Classificação, RAG, agente", "HTTP/JSON + timeout + fallback")
    Rel(ia, core, "Ferramentas do agente", "HTTP + X-Agente-Token")
    Rel(core, mq, "Publica pedido de treino", "AMQP")
    Rel(mq, worker, "Entrega pedido", "AMQP, ACK manual")
    Rel(worker, mq, "Publica resultado", "AMQP")
    Rel(mq, core, "Entrega resultado", "AMQP")
    Rel(worker, vol, "Grava modelo (escrita atômica)")
    Rel(ia, vol, "Recarrega modelo novo")
    Rel(ia, gemini, "RAG e agente", "HTTPS (google-genai)")
    Rel(core, gemini, "Feedback de desempenho", "HTTPS (Spring AI ChatClient) + timeout + fallback")
    Rel(obs, core, "Coleta", "/actuator/prometheus")
    Rel(ops, obs, "Visualiza")
```

## 3. Microservices e Gateway

O sistema roda como **serviços independentes**, cada um no seu container, com deploy, recursos (CPU/memória) e escala próprios:

| Serviço | Tecnologia | O que faz | Como se comunica |
|---|---|---|---|
| **gateway** | Spring Cloud Gateway Server WebMVC (Boot 4.2) | Ponto único de entrada (`:8088`): roteia, aplica CORS, timeout por rota e correlation-id | HTTP síncrono para Core, ia-service e front |
| **app (Core)** | Spring Boot 4.1 + Spring AI | Regras de negócio (monólito modular hexagonal): alunos, cursos, moedas, ranking, classificação, RAG, agentes, treino, feedback | HTTP com o ia-service; AMQP com o ml-worker; JDBC com o PostgreSQL |
| **ia-service** | Python + FastAPI | Inferência do modelo de ML, RAG com Gemini, agente | HTTP (chamado pelo Core e pelo gateway; chama as ferramentas do Core) |
| **ml-worker** | Python + scikit-learn | Treina o modelo fora do Core | AMQP (consome e publica no RabbitMQ) |
| **frontend** | Vue 3 + Vite + Vue Router (nginx) | Telas do colaborador: dashboard do B1 + telas da AF (competência, treino, RAG, agente, feedback) | HTTP para o gateway |
| **rabbitmq** | RabbitMQ 3.13 | Fila durável do treino | AMQP |

**Por que um gateway:**

- **Ponto único de entrada.** O front e o k6 conhecem só `http://localhost:8088`. Os endereços internos (`app:8080`, `ia-service:8000`) podem mudar, escalar ou ser trocados sem mexer nos clientes.
- **CORS centralizado.** Só o gateway responde CORS (inclusive o preflight). O header `Origin` é removido antes de repassar, para o Core não responder CORS de novo (o navegador recusaria dois `Access-Control-Allow-Origin`).
- **Timeout por rota.** Cada rota tem um circuit breaker (Resilience4J) com TimeLimiter próprio: `core` e `ia` 35 s (cobrem o agente, que o Core espera por até 30 s), `docs` e `frontend` 10 s. Estourou o tempo: **504** em JSON. Serviço fora ou circuito aberto: **503** em JSON, nunca 500.
- **Observabilidade.** O filtro `CorrelationIdFilter` reaproveita ou gera o `X-Correlation-Id`, repassa ao serviço, devolve na resposta e registra `método caminho -> status em X ms`. O gateway tem `/actuator/health`.
- **Escala.** As chamadas do proxy usam threads virtuais (Tomcat e circuit breaker), então os 300 usuários do k6 não esgotam um pool fixo de threads.
- **Rate limit:** não implementado na PoC. O Spring Cloud Gateway tem filtro pronto (Bucket4j) para quando for preciso.

| Rota no gateway | Destino |
|---|---|
| `/api/**` | `app:8080` (Core) |
| `/ia/**` | `ia-service:8000`, sem o `/ia` (ex.: `/ia/health` → `/health`) |
| `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**` | `app:8080` |
| `/actuator/health` | o próprio gateway |
| `/` e o resto | `frontend:80` (nginx; rotas do Vue como `/competencia` caem no `index.html`) |

### ADR-AF6 — API Gateway com Spring Cloud Gateway em versão própria do Spring Boot

- **Contexto:** a arquitetura de microservices pede um gateway. O Core usa Spring Boot 4.1.1, e nenhum release train do Spring Cloud suporta o Boot 4.1: o 2025.1 usa o Boot 4.0 e o 2026.0 usa o Boot 4.2.
- **Decisão:** o gateway é **outro microservice, com o seu próprio `pom`**. Usa o par oficialmente suportado Spring Boot **4.2.0** + Spring Cloud **2026.0.0** (Gateway Server WebMVC 5.1.0). O Core segue no 4.1.1. O timeout por rota vem do circuit breaker com TimeLimiter, porque o gateway WebMVC só tem timeout global no cliente HTTP.
- **Alternativas:** nginx (mais leve, mas sem testes Java, sem circuit breaker e sem actuator); forçar o Spring Cloud 2025.1 sobre o Boot 4.1 desligando o verificador de compatibilidade (combinação não suportada).
- **Consequências:** (+) mostra na prática a independência dos microservices (cada um com a sua versão); 14 testes de integração com serviços falsos e JaCoCo 100%; estágio próprio no Jenkins; (−) duas versões do Spring Boot para acompanhar; um salto de rede a mais em cada chamada.

## 4. ASRs (requisitos arquiteturalmente significativos)

| ASR | Estímulo | Resposta esperada | Medida |
|---|---|---|---|
| ASR-AF1 Desempenho da IA | 300 colaboradores pedindo classificação ao mesmo tempo | Core responde com o modelo em memória ou com a regra de fallback | p95 ≤ 2 s (k6, threshold `grupo:ia`) |
| ASR-AF2 Disponibilidade do treino | `ml-worker` parado e um treino é pedido | Core responde 202 e a mensagem fica na fila | 100% dos pedidos aceitos; treino conclui quando o worker volta |
| ASR-AF3 Segurança do agente | Agente chama ferramenta sem token ou sem consentimento | 401 / 403, nenhum dado sai, tentativa auditada | 0 acessos sem registro em `/auditoria-agente` |
| ASR-AF4 Isolamento (Caso 2) | Carga de IA + treino rodando | Operações transacionais não pioram | p95 transacional ≤ 300 ms (k6, threshold `grupo:transacional`) |
| ASR-AF5 Degradação | ia-service ou Gemini fora | Core continua no ar, respostas marcadas `degradado: true` | 0 erros 5xx no Core |

## 5. ADRs

### ADR-AF1 — Treino assíncrono com RabbitMQ, publicado pelo Core

- **Contexto:** treinar o modelo leva segundos ou minutos e consome CPU; RNF02 exige aceitar o pedido mesmo com o ML fora.
- **Decisão:** o Core grava o pedido como PENDENTE e publica em `ml.treinamento.solicitado` (fila durável, mensagem persistente). O `ml-worker` consome com `prefetch=1` e ACK manual, treina, grava o modelo com escrita atômica e publica o resultado em `ml.treinamento.concluido`, que o Core consome.
- **Alternativas:** HTTP síncrono para o ia-service (falha se o ML estiver fora); o próprio FastAPI publicar na fila, como na aplicação de referência do A4 (se o FastAPI cair, o pedido não é aceito).
- **Consequências:** (+) RNF02 garantido e o treino não ocupa CPU do Core; (−) mais um componente (broker); na PoC o status fica em memória e se perde se o Core reiniciar. A mensagem não se perde. Em produção, uma tabela no PostgreSQL atrás da mesma porta `TreinamentoRepositorio`.

### ADR-AF2 — RAG com TF-IDF + Gemini, com modo degradado

- **Contexto:** RF03 pede recomendações baseadas em documentos institucionais; RNF05 pede baixo custo.
- **Decisão:** recuperação TF-IDF (scikit-learn) por parágrafo nos documentos de `ia-service/documentos/`, top-3 trechos no prompt, geração com Gemini (`gemini-3.8-flash`) via `google-genai`. Sem `GEMINI_API_KEY`, ou se o Gemini falhar, a resposta traz só os trechos encontrados (`degradado: true`).
- **Alternativas:** banco vetorial + embeddings (melhor para muitos documentos, mas mais custo e infraestrutura); LLM local (custo de hardware).
- **Consequências:** (+) barato, sem infraestrutura nova, as fontes sempre aparecem (rastreável); (−) TF-IDF não entende sinônimos, e a troca para embeddings fica atrás da mesma interface.
- **Incidentes reais nos testes:** o provedor de LLM falhou de dois jeitos: modelo descontinuado (`gemini-2.5-flash` passou a responder **404 NOT_FOUND** para contas novas, e o padrão foi trocado para `gemini-3.8-flash`) e sobrecarga do provedor (**503 UNAVAILABLE**). Nos dois casos o sistema respondeu em modo degradado (`degradado: true`, só os trechos dos documentos), sem erro para o usuário, o que confirma na prática a decisão de degradar em vez de falhar.

### ADR-AF3 — Agente com ferramentas no Core, token próprio, consentimento e auditoria

- **Contexto:** RF04/RNF03: o agente precisa de dados do colaborador, mas não pode ter acesso livre.
- **Decisão:** o agente (no ia-service) **não acessa o banco**. Ele só chama 3 ferramentas do Core em `/api/agente/**`, com header `X-Agente-Token` comparado em tempo constante. Toda ferramenta passa pelo mesmo portão: token → consentimento do colaborador (padrão **negado**) → auditoria. O contexto entregue é mínimo (nome, nº de cursos, moedas). Uma regra ArchUnit impede o módulo `agentes` de usar a persistência do aluno.
- **Alternativas:** agente lendo o banco direto (sem controle); OAuth2 com escopos por colaborador (o caminho de produção, e o token fixo é a simplificação da PoC).
- **Consequências:** (+) o acesso é controlado, revogável e auditado; (−) token compartilhado (em produção: segredo do ambiente, rotação, OAuth2); auditoria em memória na PoC.

### ADR-AF4 — Isolamento da IA em processos separados (Caso 2)

- **Contexto:** o Caso 2 exige p95 ≤ 300 ms nas operações transacionais e escala independente.
- **Decisão:** treino (`ml-worker`) e IA (`ia-service`) rodam em containers próprios, com limites de CPU e memória no compose. O Core fala com a IA por HTTP com timeout e fallback, e com o treino só por fila. Os módulos novos são separados e verificados por ArchUnit (`treinamento` não conhece nenhum módulo transacional). O ranking passou a usar leitura leve (`listarResumos`), sem carregar as coleções do aluno (N+1 medido no D6).
- **Consequências:** (+) pico de IA não afeta o transacional e cada parte escala sozinha (`--scale ml-worker=N`); (−) mais containers para operar.

### ADR-AF5 — Spring AI no Core (LLM nos dois lados)

- **Contexto:** a disciplina exige Spring AI, e até aqui o LLM só era chamado pelo Python. Faltava um requisito que fosse do próprio Core.
- **Decisão:** novo módulo `feedback` no Core: `GET /api/alunos/{id}/feedback-ia?nota=` junta os dados do aluno e o nível de competência e pede ao Gemini um feedback curto via **Spring AI `ChatClient`** (`spring-ai-starter-model-google-genai`, Spring AI **2.0.3**, a linha compilada contra o Spring Boot 4.1; a 2.1 já usa o Boot 4.2). Hexagonal: a porta `GeradorTextoPort` fica em `application`, e o adapter `SpringAiGeradorTexto` em `internal`. Uma regra ArchUnit impede `api`, `application` e `domain` de usar o Spring AI. As autoconfigurações do Google GenAI exigem a chave na subida, por isso ficam desligadas (`spring.ai.model.chat=none`) e o `ChatClient` só é criado quando `GEMINI_API_KEY` tem valor (`GeminiSpringAiConfig`). Sem chave, com erro (404/503) ou timeout (10 s, sem novas tentativas), o domínio monta o feedback por regra (`degradado: true`).
- **Por que LLM nos dois lados:** o **Python** continua com o RAG e o agente, porque lá estão a recuperação TF-IDF (scikit-learn), os documentos e o laço de ferramentas do agente; levar isso para Java duplicaria a base de conhecimento. O **Core** usa Spring AI quando a geração depende só de dados que ele já tem (aluno + nível): evita um salto de rede extra até o ia-service e o feedback não depende dele estar no ar.
- **Alternativas:** mover todo o LLM para o Spring AI (reescrever RAG e agente em Java); chamar o ia-service também para o feedback (mais um ponto de falha e sem Spring AI).
- **Consequências:** (+) requisito atendido com a integração oficial do Spring AI, testável com mock do `ChatClient` e sem quebrar a subida sem chave; (−) dois clientes de LLM para manter (SDK `google-genai` no Python e Spring AI no Java), com o mesmo `GEMINI_MODEL` e a mesma chave.

## 6. Como rodar

```bash
cp .env.example .env          # opcional: coloque sua GEMINI_API_KEY (o .env não vai para o git)
docker compose up --build
```

| O quê | Onde |
|---|---|
| **Front (pelo gateway)** | http://localhost:8088 — telas Início, Competência, Treinamento, Recomendação (RAG), Agente e Feedback (Spring AI) |
| Front direto (nginx) | http://localhost:5173 — chama a API pelo gateway (`VITE_API_URL=http://localhost:8088`, definido no build) |
| **API Gateway (entrada única)** | http://localhost:8088/api/... e http://localhost:8088/ia/... — ex.: http://localhost:8088/api/alunos, http://localhost:8088/ia/health |
| Swagger (pelo gateway) | http://localhost:8088/swagger-ui/index.html |
| Saúde do gateway | http://localhost:8088/actuator/health |
| Swagger direto no Core (debug) | http://localhost:8080/swagger-ui/index.html |
| RabbitMQ | http://localhost:15672 (`guest`/`guest`) |
| ia-service | http://localhost:8000/docs |
| Grafana | http://localhost:3000 → GameEducator → linha **AF - IA** |

## 7. Roteiro de evidências (prints para `docs/af/evidencias/`)

1. **RF02:** crie um aluno e chame `POST /api/alunos/1/competencia` com `{"notaAvaliacao": 8.5}` → `origem: "ML"` e probabilidades.
2. **Degradação:** `docker compose stop ia-service` → mesma chamada responde `origem: "FALLBACK_REGRA"`, `degradado: true`. Depois `docker compose start ia-service`.
3. **RF05:** `POST /api/ml/treinamentos` → 202 + `id`; `GET /api/ml/treinamentos/{id}` → CONCLUIDO com acurácia e F1.
4. **RNF02:** `docker compose stop ml-worker` → `POST /api/ml/treinamentos` continua 202 (PENDENTE); no RabbitMQ a fila `ml.treinamento.solicitado` mostra 1 mensagem; `docker compose start ml-worker` → vira CONCLUIDO.
5. **RF03:** `GET /api/alunos/1/recomendacoes-rag?interesses=backend` → texto do Gemini + `fontes` (sem chave: só trechos, `degradado: true`).
6. **RF04/RNF03:** `POST /api/alunos/1/orientacao` sem consentimento → **403**; `PUT /api/alunos/1/consentimento-agente` `{"permitido": true}` → `POST /orientacao` devolve plano + passos; `GET /api/alunos/1/auditoria-agente` lista os acessos.
7. **Spring AI:** `GET /api/alunos/1/feedback-ia?nota=8` → `origem: "SPRING_AI"` e `modelo: "gemini-3.8-flash"` (sem chave: `origem: "FALLBACK_REGRA"`, `degradado: true`).
8. **RNF03 (token):** `curl http://localhost:8080/api/agente/alunos/1/contexto` sem header → **401**, e aparece "token invalido" na auditoria.
9. **RNF01 + Caso 2:** `docker compose --profile carga run --rm k6` → print do resumo com os thresholds `grupo:ia` (p95 < 2 s) e `grupo:transacional` (p95 < 300 ms) + painéis AF no Grafana.
10. **Qualidade:** `mvn clean verify` com 100% (JaCoCo) e ArchUnit verde; `pytest` do ia-service.
