# GameEducator — Educação Continuada Gamificada com IA

**Grupo 4 · Avaliação Final (AF) de DevOps e QA**

| Integrante (nome completo) | RA | Requisitos que implementou |
|---|---|---|
| Fernanda Theodoro Casali | 235329 | RF03, RF04 e RNF03 |
| Carolina Leamari | 235249 | RF02 e RNF01 |
| Eduarda Gomes Abreu e Almeida | 236021 | RF05 e RNF02 |

**Data da apresentação:** _01/12/2026_ · **Repositório:** https://github.com/FernandaCasali/Grupo_4_GameEducator

> Roteiro da apresentação: [1. Problema](#1-problema-da-af) → [2. Requisitos](#2-requisitos) → [3. C4](#3-arquitetura-c4) → [4. Serviços e módulos](#4-serviços-e-módulos) → [5. Microservices e gateway](#5-microservices-e-gateway) → [6. Hexagonal](#6-arquitetura-hexagonal-ports--adapters) → [7. Síncrono x assíncrono](#7-comunicação-síncrona-x-assíncrona) → [8. Qualidade](#8-qualidade) → [9. Como rodar](#9-como-rodar) → [10. Limitações](#10-limitações) → [11. Considerações finais](#11-considerações-finais)

---

## 1. Problema da AF

O GameEducator é uma plataforma de educação continuada gamificada: o colaborador realiza cursos, acumula moedas pelo engajamento, desbloqueia cursos bônus e aparece em um ranking.

A Avaliação Final (AF) propõe evoluir a plataforma com **Inteligência Artificial**, mantendo as funcionalidades existentes e adicionando recursos para personalizar e acompanhar o desenvolvimento dos colaboradores.

A evolução contempla dois estudos de caso:

- **Caso 1 — IA a serviço do colaborador:** classificar o nível de competência utilizando Machine Learning, recomendar cursos com base nos documentos institucionais por meio de RAG, disponibilizar um agente inteligente que somente atua com autorização explícita do colaborador e permitir acompanhar o treinamento dos modelos.
- **Caso 2 — Isolamento e desempenho:** separar o processamento de IA das operações transacionais, garantindo que o treinamento e os agentes não comprometam o desempenho do sistema principal, com escalabilidade independente, tolerância a falhas e preservação dos contratos existentes.

A solução utiliza Spring Boot, Spring AI e FastAPI, além de uma interface web e uma arquitetura baseada em microsserviços.

O sistema também utiliza mecanismos de comunicação síncrona e assíncrona, API Gateway, mensageria e monitoramento para garantir maior disponibilidade e isolamento entre os componentes.

## 2. Requisitos

Os requisitos foram distribuídos igualmente entre as três integrantes, com dois requisitos principais por pessoa. Cada integrante ficou responsável por implementar suas funcionalidades em uma branch individual, realizar commits e abrir um Pull Request, posteriormente aprovado pelo Tech Lead.

| Requisito | O que pede | Onde está no código | Responsável |
|---|---|---|---|
| **RF01** | Disponibilizar os dados do colaborador necessários às funcionalidades de IA. | `backend/.../classificacao/application/ClassificacaoAppService.java` | Suporte ao RF02 |
| **RF02** | Classificar o nível de competência utilizando Machine Learning, considerando cursos, moedas e notas. | `ia-service/app/ml.py`, `POST /api/alunos/{id}/competencia` | **Carolina** |
| **RF03** | Recomendar cursos utilizando RAG, recuperando informações de documentos institucionais e gerando recomendações contextualizadas. | `ia-service/app/rag.py`, `backend/.../recomendacao/`, `GET /api/alunos/{id}/recomendacoes-rag` | **Fernanda** |
| **RF04** | Disponibilizar um agente de IA para acompanhar o colaborador, mediante autorização explícita e controle de acesso. | `backend/.../agentes/`, `ia-service/app/agente.py` | **Fernanda** |
| **RF05** | Permitir solicitar e acompanhar o treinamento dos modelos de Machine Learning. | `backend/.../treinamento/`, `ia-service/app/worker.py`, `POST/GET /api/ml/treinamentos` | **Eduarda** |
| **RNF01** | Garantir desempenho da classificação de IA com p95 ≤ 2 segundos para 300 usuários simultâneos. | `carga/af-300-usuarios.js` (k6) | **Carolina** |
| **RNF02** | Garantir que solicitações de treinamento sejam aceitas mesmo quando o serviço de ML estiver indisponível. | `backend/.../treinamento/internal/RabbitTreinamentoPublisher.java` | **Eduarda** |
| **RNF03** | Garantir proteção de dados, autorização e auditoria das operações realizadas pelo agente. | `backend/.../agentes/application/AgenteAppService.java` | **Fernanda** |
| **RNF04** | Permitir evolução independente dos componentes de IA, sem acoplamento direto às regras de negócio do Core. | Portas `*Port.java` e containers separados | Arquitetura geral |
| **RNF05** | Manter baixo custo computacional utilizando modelos leves e recursos externos somente quando necessários. | `ia-service/app/ml.py`, `ia-service/app/rag.py` | Arquitetura geral |
| **Caso 2** | Garantir p95 transacional ≤ 300 ms, escalabilidade independente e preservação dos contratos existentes. | `docker-compose.yml`, `ranking/application/RankingAppService.java` | Arquitetura geral |
| **Extra: Spring AI** | Gerar feedback personalizado utilizando um LLM integrado ao Core. | `backend/.../feedback/`, `GET /api/alunos/{id}/feedback-ia?nota=` | **Eduarda** |
| **Extra: Gateway** | Disponibilizar um ponto único de entrada para os microsserviços. | `gateway/` (Spring Cloud Gateway) | **Carolina** |
| **Extra: Front** | Disponibilizar as telas das funcionalidades da AF integradas ao back-end. | `frontend/src/views/`, `frontend/Dockerfile` | **Fernanda** |

### 2.1 Divisão do desenvolvimento

**Eduarda — RF05 e RNF02**

- Implementação do treinamento assíncrono utilizando RabbitMQ.
- Publicação e consumo de mensagens persistentes.
- Acompanhamento do status do treinamento.
- Integração do Spring AI no Core para geração de feedback personalizado.

**Carolina — RF02 e RNF01**

- Implementação da classificação de competência utilizando Machine Learning.
- Integração do modelo com o Core.
- Estratégias de fallback para indisponibilidade do serviço de IA.
- Testes de desempenho com k6.
- Implementação e configuração do API Gateway.

**Fernanda — RF03 e RF04**

- Implementação de recomendações contextualizadas utilizando RAG.
- Integração com documentos institucionais e Google Gemini.
- Desenvolvimento do agente inteligente com autorização explícita.
- Implementação de controle de acesso e auditoria.
- Desenvolvimento das telas do Front-end para as funcionalidades da AF.

Detalhamento dos requisitos, ASRs, ADR-AF1 a ADR-AF6 e roteiro de evidências: [docs/af/README.md](docs/af/README.md).

## 3. Arquitetura (C4)

Os diagramas seguem a arquitetura definida no `docker-compose.yml`, apresentando a aplicação em três níveis: Contexto, Containers e Componentes.

### Nível 1 — Contexto

O diagrama apresenta a visão geral do GameEducator e suas interações com os usuários e sistemas externos.

```mermaid
C4Context
    title GameEducator - Contexto

    Person(colab, "Colaborador", "Faz cursos, acumula moedas, pede classificação, recomendação, orientação e feedback")
    Person(ops, "Equipe de operação / RH", "Acompanha métricas e dispara o treino do modelo")

    System(ge, "GameEducator", "Plataforma de educação continuada gamificada com IA")

    System_Ext(gemini, "Google Gemini", "LLM utilizado para RAG, agente e feedback")
    System_Ext(disp, "Dispositivos do laboratório", "Enviam eventos de presença e utilização por MQTT")

    Rel(colab, ge, "Usa pelo navegador", "HTTP")
    Rel(ops, ge, "Opera e observa", "HTTP / Grafana")
    Rel(ge, gemini, "Gera textos e respostas", "HTTPS")
    Rel(disp, ge, "Envia eventos", "MQTT")
```

### Nível 2 — Containers

O nível de containers apresenta os principais serviços que compõem a aplicação e suas comunicações.

```mermaid
C4Container
    title GameEducator - Containers

    Person(colab, "Colaborador")
    Person(ops, "Equipe de operação")

    System_Boundary(s, "GameEducator (Docker Compose)") {

        Container(fe, "frontend", "Vue 3 + Vite + Nginx", "Interface do B1 e da AF")

        Container(gw, "gateway", "Spring Cloud Gateway", "Ponto único de entrada, rotas, CORS, timeout e correlation-id")

        Container(core, "app (Core)", "Java 21 + Spring Boot + Spring AI", "Regras de negócio organizadas em módulos hexagonais")

        ContainerDb(db, "db", "PostgreSQL 16", "Persistência dos dados transacionais")

        Container(ia, "ia-service", "Python + FastAPI", "Classificação, RAG e agente inteligente")

        Container(worker, "ml-worker", "Python + scikit-learn", "Treinamento dos modelos de Machine Learning")

        ContainerQueue(mq, "rabbitmq", "RabbitMQ 3.13", "Fila durável para solicitações de treinamento")

        Container(iotgw, "iot-gateway", "Python", "Integração MQTT com o Core")

        ContainerQueue(mqtt, "mosquitto", "MQTT", "Broker dos dispositivos")

        Container(obs, "prometheus + grafana", "Observabilidade", "Métricas e dashboards")
    }

    System_Ext(gemini, "Google Gemini", "LLM externo")

    Rel(colab, gw, "Utiliza a aplicação", "HTTP :8088")
    Rel(gw, fe, "Entrega a interface", "HTTP")
    Rel(gw, core, "/api/**", "HTTP")
    Rel(gw, ia, "/ia/**", "HTTP")
    Rel(core, db, "Lê e grava", "JDBC")
    Rel(core, ia, "Classificação, RAG e agente", "HTTP/JSON")
    Rel(ia, core, "Ferramentas do agente", "HTTP + X-Agente-Token")
    Rel(core, mq, "Publica solicitações de treino", "AMQP")
    Rel(mq, worker, "Entrega solicitações", "AMQP")
    Rel(worker, mq, "Publica resultado do treino", "AMQP")
    Rel(core, gemini, "Feedback com Spring AI", "HTTPS")
    Rel(ia, gemini, "RAG e agente", "HTTPS")
    Rel(mqtt, iotgw, "Eventos QoS 1", "MQTT")
    Rel(iotgw, core, "Eventos do laboratório", "HTTP")
    Rel(obs, core, "Coleta métricas", "Prometheus")
    Rel(ops, obs, "Consulta dashboards", "HTTP")
```

### Nível 3 — Componentes do Core

O Core é desenvolvido em Spring Boot e utiliza arquitetura hexagonal.

Cada módulo possui quatro camadas:

- `api`: controllers e contratos públicos.
- `application`: casos de uso e portas.
- `domain`: entidades e regras de negócio.
- `internal`: adapters e integrações externas.

```mermaid
C4Component
    title GameEducator - Componentes do Core

    Container_Boundary(core, "Core - Spring Boot") {

        Component(aluno, "aluno", "Módulo", "Cadastro e estado do colaborador")

        Component(cursos, "cursos", "Módulo", "Conclusão de cursos e desbloqueio de bônus")

        Component(moedas, "moedas", "Módulo", "Crédito e conversão de moedas")

        Component(ranking, "ranking", "Módulo", "Ranking e leitura otimizada")

        Component(conq, "conquistas", "Módulo", "Conquistas do colaborador")

        Component(notif, "notificacoes", "Módulo", "Notificações assíncronas")

        Component(iot, "iot", "Módulo", "Eventos dos dispositivos")

        Component(rec, "recomendacao", "Módulo", "Recomendação convencional e RAG")

        Component(cls, "classificacao", "Módulo", "Classificação de competência")

        Component(trn, "treinamento", "Módulo", "Solicitação e acompanhamento de treinamento")

        Component(age, "agentes", "Módulo", "Autorização, token, auditoria e ferramentas")

        Component(fb, "feedback", "Módulo", "Feedback personalizado com Spring AI")
    }

    ContainerDb(db, "PostgreSQL")
    Container(ia, "ia-service")
    ContainerQueue(mq, "RabbitMQ")
    System_Ext(gemini, "Google Gemini")

    Rel(cursos, aluno, "API")
    Rel(moedas, aluno, "API")
    Rel(ranking, aluno, "API")
    Rel(conq, aluno, "API")
    Rel(cursos, notif, "Evento de curso concluído")
    Rel(rec, aluno, "API")
    Rel(cls, aluno, "API")
    Rel(age, cls, "API")
    Rel(age, rec, "API")
    Rel(fb, cls, "API")
    Rel(fb, aluno, "API")
    Rel(aluno, db, "JPA")
    Rel(cls, ia, "HTTP")
    Rel(rec, ia, "HTTP")
    Rel(age, ia, "HTTP")
    Rel(trn, mq, "AMQP")
    Rel(fb, gemini, "Spring AI")
```

### Nível 3 — Componentes do ia-service

```mermaid
C4Component
    title ia-service / ml-worker - Componentes

    Container_Boundary(ia, "ia-service - FastAPI") {

        Component(main, "main.py", "FastAPI", "Endpoints de classificação, RAG, agente e saúde")

        Component(ml, "ml.py", "scikit-learn", "Modelo de regressão logística carregado em memória")

        Component(rag, "rag.py", "TF-IDF + Google Gemini", "Recuperação de documentos e geração de recomendações")

        Component(agente, "agente.py", "Python", "Agente inteligente e ferramentas do Core")

        Component(worker, "worker.py", "Python + pika", "Consumo da fila e treinamento dos modelos")
    }

    ContainerDb(vol, "Volume de modelos", "Joblib")
    ContainerQueue(mq, "RabbitMQ")
    Container(core, "Core")
    System_Ext(gemini, "Google Gemini")

    Rel(main, ml, "Classificação")
    Rel(main, rag, "Recomendação")
    Rel(main, agente, "Orientação")
    Rel(agente, core, "Ferramentas HTTP")
    Rel(agente, gemini, "Geração do plano")
    Rel(rag, gemini, "Geração de texto")
    Rel(ml, vol, "Lê modelo")
    Rel(worker, vol, "Grava modelo")
    Rel(worker, mq, "Consome e publica", "AMQP")
```

## 4. Serviços e módulos

### 4.1 Serviços (containers)

| Serviço | Tecnologia | Responsabilidade | Porta |
|---|---|---|---|
| `gateway` | Spring Cloud Gateway | Entrada única, roteamento, CORS, timeout e correlation-id | 8088 |
| `frontend` | Vue 3 + Vite + Nginx | Interface do usuário | 8088 pelo Gateway |
| `app` (Core) | Spring Boot + Spring AI | Regras de negócio e integração | 8080 |
| `ia-service` | Python + FastAPI | Machine Learning, RAG e agente | 8000 |
| `ml-worker` | Python + scikit-learn | Treinamento assíncrono | — |
| `rabbitmq` | RabbitMQ | Mensageria e filas de treinamento | 5672 / 15672 |
| `db` | PostgreSQL 16 | Persistência | 5432 |
| `mosquitto` | MQTT | Comunicação com dispositivos | 1883 |
| `iot-gateway` | Python | Integração MQTT com Core | Interna |
| `prometheus` | Prometheus | Coleta de métricas | 9090 |
| `grafana` | Grafana | Visualização de métricas | 3000 |

### 4.2 Módulos do Core

| Módulo | Entrega | Responsabilidade |
|---|---|---|
| `aluno` | AC1/B1 | Cadastro e estado do aluno |
| `cursos` | AC1/B1 | Conclusão de cursos e desbloqueio de bônus |
| `moedas` | AC1/B1 | Crédito e conversão de moedas |
| `ranking` | B1/AF | Ranking e leitura otimizada |
| `conquistas` | B1 | Conquistas do aluno |
| `notificacoes` | B1 | Notificações assíncronas |
| `iot` | B1 | Eventos dos dispositivos |
| `recomendacao` | B1/AF | Recomendações convencionais e RAG |
| `classificacao` | AF | Classificação de competência com ML |
| `treinamento` | AF | Solicitação e acompanhamento do treinamento |
| `agentes` | AF | Agente inteligente com autorização e auditoria |
| `feedback` | AF | Feedback personalizado com Spring AI |

### 4.3 Funcionalidades implementadas na AF

#### Classificação de competência — RF02

A classificação utiliza um modelo de Machine Learning baseado em regressão logística.

O modelo considera três informações do colaborador:

- Quantidade de cursos realizados.
- Quantidade de moedas acumuladas.
- Nota obtida.

Com essas informações, o modelo identifica o nível de competência como iniciante, intermediário ou avançado.

Para melhorar o desempenho, o modelo permanece carregado em memória, evitando a leitura repetida do arquivo a cada requisição.

O Core consome o serviço por meio de uma porta de classificação. Caso o serviço de IA esteja indisponível, uma regra alternativa realiza a classificação e identifica a resposta como degradada.

Também são realizadas validações das entradas. Por exemplo, uma nota superior a 10 retorna HTTP 400.

#### Treinamento assíncrono — RF05 e RNF02

O treinamento dos modelos é realizado fora do Core, por meio de um Worker Python.

O fluxo é:

1. O usuário solicita um novo treinamento.
2. O Core registra a solicitação com status `PENDENTE`.
3. O Core publica a mensagem no RabbitMQ.
4. O sistema retorna HTTP 202 (Accepted).
5. O Worker consome a mensagem e executa o treinamento.
6. O modelo atualizado é salvo.
7. O Worker publica o resultado, incluindo a acurácia.
8. O Core atualiza o status para `CONCLUIDO`.

A fila é durável e as mensagens são persistentes, permitindo que solicitações aguardem processamento mesmo quando o Worker está indisponível.

**Demonstração:** durante os testes, o Worker foi desligado e uma solicitação de treinamento foi realizada. O pedido foi aceito, permaneceu pendente na fila e, após a reativação do Worker, foi processado com sucesso, apresentando acurácia de 0,92.

#### Spring AI — Feedback personalizado

O Core também utiliza Spring AI para gerar feedback personalizado.

A funcionalidade considera o nível do colaborador e solicita ao Google Gemini um retorno com pontos fortes e próximos passos para desenvolvimento.

A integração utiliza `ChatClient`.

O caso de uso depende da interface `GeradorTextoPort`, enquanto a implementação `SpringAiGeradorTexto` realiza a comunicação com o modelo externo.

Caso o Gemini esteja indisponível ou não exista uma chave de API configurada, o sistema utiliza uma geração alternativa baseada em regras, identificada pela origem `FALLBACK_REGRA`.

#### Recomendação com RAG — RF03

A recomendação utiliza a técnica Retrieval-Augmented Generation (RAG).

O processo acontece em duas etapas:

1. **Retrieval:** o serviço recupera trechos relevantes dos documentos institucionais relacionados à necessidade do colaborador.
2. **Augmented Generation:** os trechos recuperados são enviados ao Gemini, que gera uma recomendação contextualizada.

As respostas apresentam as fontes utilizadas.

Caso o Gemini esteja indisponível, o sistema retorna os trechos recuperados, mantendo a disponibilização das informações sem a etapa de geração de texto.

#### Agente inteligente — RF04 e RNF03

O agente inteligente orienta o colaborador e pode gerar planos de estudo personalizados.

Sua utilização depende de autorização explícita do colaborador, sendo desabilitada por padrão.

O agente não possui acesso direto ao banco de dados. Ele utiliza ferramentas disponibilizadas pelo Core.

O método `autorizarFerramenta` realiza:

- Validação do token do agente.
- Verificação do consentimento do colaborador.
- Controle das operações permitidas.
- Registro das operações realizadas.
- Registro das tentativas negadas.

As requisições sem token válido retornam HTTP 401. As operações sem autorização retornam HTTP 403.

#### Front-end da AF

O front-end foi desenvolvido em Vue 3 e possui cinco telas principais:

| Tela | Funcionalidade |
|---|---|
| Competência | Apresenta a classificação do colaborador. |
| Treinamento | Permite solicitar e acompanhar treinamentos. |
| Recomendação | Apresenta recomendações utilizando RAG. |
| Agente | Permite autorizar e interagir com o agente inteligente. |
| Feedback | Apresenta o feedback personalizado. |

Todas as requisições são realizadas pelo API Gateway, utilizando a variável `VITE_API_URL`.

A tela de treinamento atualiza automaticamente as informações enquanto existem solicitações pendentes. Quando uma funcionalidade utiliza um mecanismo alternativo de resposta, a interface apresenta um indicador de resposta degradada.

O front possui Dockerfile próprio, utilizando Nginx para disponibilizar a aplicação.

## 5. Microservices e Gateway

A aplicação utiliza uma arquitetura baseada em **microsserviços**, dividindo suas responsabilidades em serviços independentes.

Os principais serviços são:

- Frontend.
- API Gateway.
- Core.
- IA Service.
- ML Worker.

O Core concentra as regras de negócio em um monólito modular, enquanto as funcionalidades de Inteligência Artificial são executadas em serviços separados.

Essa organização permite que cada serviço tenha seu próprio ciclo de vida, recursos computacionais e escalabilidade.

Por exemplo, é possível aumentar a quantidade de Workers para acelerar o processamento de treinamentos, sem precisar escalar o Core.

Os containers também possuem limites de CPU e memória, evitando que um serviço consuma todos os recursos disponíveis e prejudique os demais.

### 5.1 API Gateway

Foi utilizado o **Spring Cloud Gateway**, disponibilizado na porta `8088`.

O Gateway funciona como ponto único de entrada da aplicação. O front-end e os demais clientes não precisam conhecer os endereços internos dos microsserviços.

| Rota | Destino |
|---|---|
| `/api/**`, `/swagger-ui/**`, `/v3/api-docs/**` | Core (`app:8080`) |
| `/ia/**` | IA Service (`ia-service:8000`), sem o prefixo `/ia` |
| `/actuator/health` | Gateway |
| `/` e demais rotas | Frontend |

### 5.2 Responsabilidades do Gateway

- **Roteamento:** encaminha cada requisição ao serviço correspondente.
- **CORS:** centraliza a configuração de acesso entre origens.
- **Timeout:** define limites de espera para cada rota.
- **Circuit Breaker:** trata a indisponibilidade de serviços e evita falhas em cascata.
- **Correlation ID:** gera e propaga um identificador para rastrear requisições nos logs.

O Gateway também permite modificar os serviços internos sem exigir alterações na interface ou nos clientes.

### 5.3 Escalabilidade

A separação permite escalar os serviços independentemente.

Por exemplo:

```bash
docker compose up --scale ml-worker=3
```

Esse comando representa a possibilidade de executar múltiplas instâncias do Worker, aumentando a capacidade de processamento de treinamentos.

A execução exigida para a entrega, entretanto, permanece:

```bash
docker compose up --build
```

### 5.4 Versões dos serviços

O Gateway utiliza Spring Boot 4.2 e Spring Cloud 2026.0, enquanto o Core utiliza Spring Boot 4.1.

A separação permite manter versões independentes para cada microsserviço, conforme a compatibilidade de suas dependências.

Detalhamento: [ADR-AF6](docs/af/README.md).

## 6. Arquitetura hexagonal (Ports & Adapters)

O Core utiliza arquitetura hexagonal, também conhecida como Ports & Adapters.

O objetivo é separar as regras de negócio das tecnologias e integrações externas.

A arquitetura é dividida em quatro camadas:

| Camada | Responsabilidade |
|---|---|
| `domain` | Regras de negócio e entidades, sem dependência direta do Spring. |
| `application` | Casos de uso e portas (interfaces). |
| `internal` | Adapters que implementam integrações com banco, HTTP, RabbitMQ e IA. |
| `api` | Controllers e contratos públicos. |

### Exemplo: classificação de competência

```text
ClassificacaoController (api)
   |
   v
ClassificacaoAppService (application)
   |
   v
ClassificadorPort (porta)
   |
   v
IaServiceClassificador (adapter HTTP)
   |
   v
ia-service /classificar
```

Caso o serviço de IA esteja indisponível:

```text
ClassificadorIndisponivelException
   |
   v
RegraNivelFallback (domain)
   |
   v
Resposta alternativa com degradado = true
```

### Outros exemplos de portas e adapters

| Porta | Adapter |
|---|---|
| `AlunoRepositorio` | `JpaAlunoRepositorio` |
| `FilaTreinamentoPort` | `RabbitTreinamentoPublisher` |
| `RecomendadorRagPort` | `IaServiceRecomendadorRag` |
| `AgenteIaPort` | `IaServiceAgente` |
| `GeradorTextoPort` | `SpringAiGeradorTexto` |
| `NotificadorPort` | `LogNotificador` |

### Benefícios

- Redução do acoplamento entre regras de negócio e tecnologias.
- Facilidade para substituir serviços externos.
- Melhor organização e manutenção do código.
- Facilidade para executar testes unitários.
- Separação clara de responsabilidades.

Por exemplo, se a equipe decidir substituir o Google Gemini por outro modelo, a alteração pode ser realizada no adapter, sem modificar o caso de uso.

### Testes de fronteiras

As regras de dependência são verificadas pelo teste `FronteirasModulosTest`, utilizando ArchUnit.

O build é interrompido caso as regras arquiteturais sejam violadas.

Entre as restrições verificadas:

- `domain` não depende de Spring, Jakarta, `application`, `api` ou `internal`.
- `application` não depende de `internal` ou JPA.
- O `internal` de cada módulo é privado.
- Os módulos só podem depender dos módulos permitidos.
- Não são permitidos ciclos entre módulos.
- O módulo de agentes não pode acessar diretamente a persistência dos alunos.
- Apenas os adapters conhecem as integrações externas de Spring AI e Gemini.

## 7. Comunicação síncrona x assíncrona

A escolha entre comunicação síncrona e assíncrona considera principalmente a necessidade de resposta imediata do usuário.

| Chamada | Protocolo | Tipo | Justificativa | Proteção |
|---|---|---|---|---|
| Navegador → Gateway → Core / IA | HTTP/JSON | Síncrona | O usuário aguarda o resultado na tela. | Timeout e tratamento de indisponibilidade. |
| Core → IA `/classificar` | HTTP/JSON | Síncrona | A classificação precisa ser apresentada imediatamente. | Timeout de 1,5 s e fallback por regra. |
| Core → IA `/rag/recomendar` | HTTP/JSON | Síncrona | A recomendação é apresentada durante a interação. | Timeout de 15 s e retorno dos trechos recuperados. |
| Core → IA `/agente/orientar` | HTTP/JSON | Síncrona | O colaborador aguarda a orientação do agente. | Timeout, consentimento e auditoria. |
| IA → Core `/api/agente/**` | HTTP/JSON | Síncrona | O agente precisa consultar as ferramentas autorizadas. | Token e validação de consentimento. |
| Core → Gemini (Spring AI) | HTTPS | Síncrona | O feedback é apresentado na tela. | Timeout e fallback por regra. |
| Core → RabbitMQ → Worker → RabbitMQ → Core | AMQP | **Assíncrona** | O treinamento pode levar segundos ou minutos. | Fila durável, mensagem persistente e ACK manual. |
| Cursos → Notificações | Evento em processo (`@Async`) | Assíncrona | A notificação não deve atrasar a conclusão do curso. | Falha isolada e reenvio. |
| Dispositivos → Mosquitto → IoT Gateway → Core | MQTT QoS 1 → HTTP | Assíncrona até o Gateway | O dispositivo não deve depender da disponibilidade imediata do Core. | Sessão persistente e idempotência. |

### 7.1 Comunicação síncrona

É utilizada quando o usuário precisa receber uma resposta durante sua interação com a plataforma.

Exemplos:

- Classificação de competência.
- Recomendação utilizando RAG.
- Interação com o agente inteligente.
- Geração de feedback personalizado.

As requisições utilizam HTTP/JSON.

O usuário envia a solicitação e aguarda o processamento. Para evitar bloqueios prolongados, são utilizados timeouts e mecanismos alternativos de resposta.

### 7.2 Comunicação assíncrona

É utilizada no treinamento dos modelos de Machine Learning.

Como o treinamento exige maior processamento, não seria adequado manter o usuário aguardando até sua conclusão.

O Core publica a solicitação no RabbitMQ e retorna imediatamente HTTP 202 (Accepted).

O Worker processa a solicitação posteriormente e disponibiliza o resultado para atualização do status.

A fila durável e as mensagens persistentes permitem que os pedidos aguardem processamento mesmo quando o Worker está indisponível.

### 7.3 Justificativa da escolha

A regra utilizada foi:

- **Síncrono:** quando o usuário precisa da resposta imediatamente.
- **Assíncrono:** quando o processamento é demorado, pode ocorrer em segundo plano ou precisa sobreviver à indisponibilidade temporária de um serviço.

Essa separação reduz o acoplamento e evita que operações pesadas prejudiquem as funcionalidades principais.

## 8. Qualidade

A aplicação possui testes automatizados e mecanismos de monitoramento para verificar a qualidade, a arquitetura e o desempenho dos serviços.

### 8.1 Testes automatizados

| Item | Resultado informado | Evidência |
|---|---|---|
| Core: JUnit + ArchUnit | 232 testes, 0 falhas | [build-100.png](docs/af/evidencias/build-100.png) |
| Core: cobertura JaCoCo | 100% de linha e branch | [jacoco-100.png](docs/af/evidencias/jacoco-100.png) |
| Gateway: testes de integração | 14 testes e cobertura de 100% | `cd gateway && mvn verify` |
| ia-service: pytest | 32 testes | [pytest.png](docs/af/evidencias/pytest.png) |
| Front: Vitest | 7 testes do cliente da API | `cd frontend && npm test` |
| Jenkins | Execução paralela dos testes | [Jenkinsfile](Jenkinsfile) |

### 8.2 Monitoramento

Foram utilizadas as ferramentas Prometheus e Grafana para acompanhar o comportamento da aplicação.

- **Prometheus:** coleta métricas dos serviços.
- **Grafana:** apresenta dashboards e indicadores de desempenho.

### 8.3 Testes de carga — k6

O k6 foi utilizado para simular 300 usuários simultâneos.

O objetivo foi validar os requisitos de desempenho:

- Classificação de IA com p95 inferior a 2 segundos.
- Operações transacionais com p95 inferior a 300 milissegundos.

| Indicador | Resultado |
|---|---|
| Usuários simultâneos | 300 |
| p95 da IA | [X] ms |
| p95 do Core | [Y] ms |
| Limite da IA | 2.000 ms |
| Limite transacional | 300 ms |

Os valores definitivos devem ser preenchidos com os resultados da execução final do k6.

### 8.4 Evidências funcionais

As evidências da implementação estão armazenadas em `docs/af/evidencias/`.

- `rf02-classificacao.png` — classificação de competência.
- `rf03-rag.png` — recomendação com RAG.
- `rf05-treino-status.png` — acompanhamento do treinamento.
- `rnf02-fila.png` — solicitação pendente na fila.
- `rnf02-concluido.png` — treinamento concluído.

O roteiro completo das evidências está disponível em [docs/af/README.md](docs/af/README.md).

## 9. Como rodar

A aplicação foi preparada para execução integrada utilizando Docker Compose.

Todos os serviços necessários são inicializados por meio de um único comando.

### 9.1 Execução obrigatória

Na raiz do repositório, executar:

```bash
docker compose up --build
```

Esse comando constrói as imagens e inicializa os containers do front-end, Gateway, Core, serviços de IA, banco de dados, mensageria e observabilidade.

### 9.2 Acessos

| Serviço | URL |
|---|---|
| **Frontend (entrada principal)** | http://localhost:8088 |
| API pelo Gateway | http://localhost:8088/api/alunos |
| IA pelo Gateway | http://localhost:8088/ia/health |
| Swagger | http://localhost:8088/swagger-ui/index.html |
| Saúde do Gateway | http://localhost:8088/actuator/health |
| RabbitMQ | http://localhost:15672 (`guest` / `guest`) |
| Grafana | http://localhost:3000 (`admin` / `admin`) |
| Prometheus | http://localhost:9090 |

### 9.3 Configuração do Gemini

A chave do Google Gemini é opcional para iniciar a aplicação.

Sem a chave, o sistema continua funcionando com os mecanismos alternativos de resposta.

Para utilizar a geração de texto:

```bash
cp .env.example .env
```

Preencher a variável:

```env
GEMINI_API_KEY=sua_chave_aqui
```

Depois, executar novamente:

```bash
docker compose up --build
```

O arquivo `.env` não deve ser enviado ao GitHub.

### 9.4 Teste de carga

Para executar o teste com k6:

```bash
docker compose --profile carga run --rm k6
```

### 9.5 Execução dos testes automatizados

Dentro da pasta `backend/`:

```bash
# Linux / macOS
./mvnw test

# Windows
mvnw.cmd test
```

Com Maven instalado globalmente:

```bash
cd backend && mvn verify
cd gateway && mvn verify
cd ia-service && python -m pytest -q
cd frontend && npm test
```

### 9.6 Pipeline — Jenkins

O `Jenkinsfile` da raiz executa os testes em paralelo:

- Core: JUnit, ArchUnit e JaCoCo.
- Gateway: testes de integração.
- IA Service: pytest.
- IoT Gateway: pytest.

Detalhamento no [docs/arquitetura/README.md](docs/arquitetura/README.md), Desafio 6.

## 10. Limitações

Como se trata de uma prova de conceito acadêmica, algumas funcionalidades possuem limitações que podem ser evoluídas em versões futuras.

| Limitação | Descrição | Possível evolução |
|---|---|---|
| Estado em memória | Status dos treinamentos, consentimento e auditoria do agente ficam em memória. | Persistência no PostgreSQL. |
| Token do agente | O token utilizado é fixo. | OAuth2, escopos e rotação de tokens. |
| Consentimento | A autorização é associada ao ID do aluno, sem autenticação completa do colaborador. | Implementar login e autenticação individual. |
| RAG simples | A recuperação utiliza TF-IDF e não compreende adequadamente sinônimos. | Utilizar embeddings e banco vetorial. |
| Provedor de LLM | A geração de texto depende da disponibilidade do Google Gemini. | Suporte a diferentes provedores de modelos. |
| Gateway | Não possui rate limit nem autenticação centralizada. | Implementar limitação de requisições e autenticação. |
| Versões do Spring Boot | Core e Gateway utilizam versões diferentes. | Atualização coordenada conforme compatibilidade das dependências. |

Durante os testes, ocorreram indisponibilidades do provedor Gemini, incluindo erros 404 relacionados à descontinuação de modelo e erros 503 relacionados à sobrecarga.

Nesses casos, o sistema continuou funcionando em modo degradado, sem interromper as funcionalidades principais.

## 11. Considerações finais

A Avaliação Final ampliou o GameEducator com funcionalidades de Inteligência Artificial, mantendo as funcionalidades de educação gamificada já existentes.

Foram implementados:

- Classificação de competência utilizando Machine Learning.
- Recomendação de cursos com RAG.
- Agente inteligente com autorização e auditoria.
- Treinamento assíncrono utilizando RabbitMQ.
- Feedback personalizado utilizando Spring AI.
- Front-end com cinco telas específicas para as funcionalidades da AF.

A arquitetura de microsserviços permitiu separar o processamento de IA das operações transacionais, enquanto o API Gateway centralizou a entrada e a comunicação entre os serviços.

A arquitetura hexagonal contribuiu para a separação das regras de negócio das tecnologias externas, permitindo evoluir as integrações sem modificar os casos de uso.

A utilização de comunicação assíncrona garantiu que solicitações de treinamento fossem aceitas mesmo durante a indisponibilidade temporária do Worker.

Além disso, os mecanismos de timeout, fallback, testes automatizados e monitoramento contribuíram para a disponibilidade e a qualidade da aplicação.

A solução foi preparada para execução integrada por meio de Docker Compose, utilizando o comando:

```bash
docker compose up --build
```

**Próximos passos:** persistir os estados e registros atualmente mantidos em memória, implementar autenticação OAuth2 para o agente, evoluir a busca RAG com embeddings e aprimorar os mecanismos de segurança do Gateway.

---

## Anexo — Entregas anteriores (mantidas como estavam)

Conteúdo das entregas AC1 (ATDD) e B1, preservado para referência. A documentação completa do B1 (Desafios 1 a 6, ADR-001 a ADR-006) está em [docs/arquitetura/README.md](docs/arquitetura/README.md).

### Estudo de caso original (ATDD)

**IMPORTANTE:** manter aqui, sem alterações, todo o conteúdo original do README a partir desta seção, incluindo:

- Descrição do estudo de caso.
- Equipe e User Stories.
- US escolhida para desenvolvimento.
- BDDs e TDDs por integrante.
- Tecnologias.
- Estrutura do repositório.
- Execução local para desenvolvimento.
- Observabilidade.
- Pipeline Jenkins.
- Execução dos testes.
- Evidências da AC1.

Essas seções foram preservadas como documentação histórica das entregas anteriores.
