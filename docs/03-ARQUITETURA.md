# 03 — Arquitetura

## 1. Visão arquitetural

O Portal do Colaborador adotará uma arquitetura de microsserviços, com aplicações independentes, persistência isolada, comunicação síncrona via HTTP REST e comunicação assíncrona via Apache Kafka.

A arquitetura deverá garantir:

- Independência de desenvolvimento, implantação e escalabilidade das aplicações.
- Separação das responsabilidades de negócio.
- Consistência dos dados distribuídos.
- Resiliência a falhas.
- Segurança em múltiplas camadas.
- Observabilidade centralizada.
- Automação de testes e implantações.

## 2. Stack tecnológica

| Categoria | Tecnologia |
|---|---|
| Linguagem | Java 21 LTS |
| Framework | Spring Boot 4.x |
| APIs REST | Spring MVC |
| Segurança | Spring Security, OAuth2 Resource Server, OAuth2 Client e Authorization Server |
| Cache | Redis, Spring Cache e Spring Data Redis |
| Frontend | Angular, TypeScript, Angular Material e RxJS |
| E-mail | Spring Boot Mail, SMTP, Mailpit e Amazon SES |
| Cloud | AWS |
| Infraestrutura como código | Terraform |
| Persistência | Spring Data JPA e Hibernate |
| Mapeamento entidade/DTO | MapStruct; versão inicial 1.6.3 |
| Banco de dados | PostgreSQL |
| Migrações | Flyway |
| Mensageria | Apache Kafka e Spring Kafka |
| API Gateway | Spring Cloud Gateway |
| Cliente HTTP | HTTP Service Clients com RestClient |
| Resiliência | Resilience4j |
| Gerenciamento de dependências | Maven |
| Documentação de APIs | OpenAPI e Swagger |
| Containers | Docker |
| Ambiente local | Docker Compose |
| Orquestração | Kubernetes |
| Gerenciamento de deployments | Helm |
| CI/CD | GitHub Actions |
| Registro de imagens | Amazon ECR |
| Qualidade de código | SonarQube Cloud |
| Análise de vulnerabilidades | Trivy |

As versões exatas das dependências deverão ser definidas antes da implementação, considerando estabilidade e compatibilidade com Java 21, Spring Boot 4.x e Spring Cloud.

## 3. Aplicações e responsabilidades

### 3.1. api-gateway

Responsável pelo gerenciamento do tráfego externo.

- Roteamento de requisições.
- Validação inicial dos tokens de acesso.
- Configuração centralizada de CORS.
- Rate limiting.
- Propagação de identificadores de rastreamento.

Não deverá possuir regras de negócio nem acessar diretamente os bancos de dados dos microsserviços.

### 3.2. colaborador-service

Responsável pelo domínio cadastral e organizacional.

- Gerenciamento de colaboradores.
- Gerenciamento de gerentes.
- Gerenciamento de setores.
- Validação das regras de negócio cadastrais e organizacionais.
- Gerenciamento do estado cadastral das pessoas.
- Publicação dos eventos relacionados ao seu domínio.

Será a fonte de verdade dos dados cadastrais e organizacionais.

### 3.3. identidade-service

Responsável pelo domínio de identidade e acesso.

- Gerenciamento de contas de acesso.
- Autenticação.
- Credenciais.
- Emissão e validação de tokens.
- Gerenciamento e revogação de sessões.
- Convites para definição inicial de senha.
- Recuperação e alteração de senha.
- Bloqueio e desbloqueio de acesso.
- Consumo dos eventos relacionados à sincronização de identidade.

Será a fonte de verdade das credenciais, sessões e estados de segurança das contas.

### 3.4. frontend

SPA Angular organizada por funcionalidades, com componentes standalone, Reactive Forms, Angular Router, Angular Material e RxJS. Consumir exclusivamente a API pública do Gateway. Interceptors, guards e tratamento de erros centralizados; controles de interface não substituem autorização no backend. Implementar autenticação, cookies, CSRF e renovação conforme `04-SEGURANCA.md`. Publicar build estático em contêiner Nginx, com roteamento SPA e mesma origem da API em produção.

## 4. Organização do monorepo

O projeto será mantido em um único repositório Git.

```text
portal-colaborador/
├── api-gateway/
├── colaborador-service/
├── identidade-service/
├── frontend/
├── infrastructure/
│   ├── docker/
│   ├── helm/
│   └── terraform/
├── .github/
│   └── workflows/
├── docs/
│   └── adr/
├── compose.yml
├── AGENTS.md
└── README.md
```

Cada aplicação backend deverá possuir:

- Projeto Spring Boot independente.
- Arquivo `pom.xml` próprio.
- Código-fonte e testes independentes.
- Dockerfile próprio.
- Configurações específicas.
- Ciclo de build e implantação independente.

O frontend possuirá `package.json`, lockfile, testes, Dockerfile e pipeline próprios. Utilizar npm e `npm ci` no CI.

Inicialmente, não foram criados módulos Maven compartilhados entre as aplicações. A exceção técnica aprovada em12C.1 é `portal-security-common`, conforme ADR-027 revisado.

A infraestrutura deverá ser versionada no próprio repositório.

## 5. Arquitetura interna

Os microsserviços de negócio deverão utilizar arquitetura em camadas organizada por funcionalidade (*Package by Feature*).

Exemplo de organização:

```text
colaborador/
├── controller/
├── service/
├── repository/
├── entity/
├── dto/
└── mapper/

setor/
├── controller/
├── service/
├── repository/
├── entity/
├── dto/
└── mapper/
```

### 5.1. Responsabilidades das camadas

| Camada | Responsabilidade |
|---|---|
| Controller | Recebimento de requisições HTTP e definição das respostas. |
| Service | Regras de negócio, casos de uso e gerenciamento transacional. |
| Repository | Acesso à persistência. |
| Entity | Representação das entidades persistidas. |
| DTO | Representação dos dados de entrada e saída. |
| Mapper | Conversão entre entidades e DTOs. |

#### Padrão de mapeamento — decisão da M02.02

MapStruct é o padrão oficial de mapeamento entidade/DTO dos microsserviços Java,
por decisão do mentor registrada antes do código, em 10/12/2026. A versão inicial
é 1.6.3. Geração em compilação oferece segurança de tipos, produtividade e
integração com Spring, sem reflexão em runtime; ver [ADR-015](adr/ADR-015-mapstruct-e-dtos.md).
DTOs utilizam Java Records; requests são normalizados em seus construtores
compactos, antes da validação Bean Validation da instância. Setor compartilha
somente suas três funções puras de normalização com a entidade, preservando
trim, Locale.ROOT e descrição vazia para null.

Mappers usam componentModel spring e unmappedTargetPolicy ERROR. Atualização
cadastral de Setor usa MappingTarget e allowlist nome/sigla/descricao, com
SET_TO_NULL para descrição ausente no PUT; não altera ID, versão, situação ou
criação. Criação utiliza o construtor público existente da entidade. Consultas,
regras de negócio e transações permanecem fora dos mappers. Sem BaseMapper,
configurações genéricas ou bibliotecas alternativas de mapeamento.

Maven centraliza mapstruct.version para annotations e processor, este somente
em annotationProcessorPaths do Compiler Plugin gerenciado pelo Spring Boot.
Java gerado permanece em target, ignorado pelo Git. A compatibilidade de
configuração foi revisada com Java 21/Boot 4.1.3/Compiler 3.15.0 herdado; geração,
compilação, testes e análise da dependência aguardam CI neste incremento.

Componentes transversais, como configurações, segurança, tratamento de exceções e infraestrutura de mensageria, deverão possuir organização própria.

### 5.2. Diretrizes

- Utilizar injeção de dependências por construtor.
- Manter regras de negócio fora dos controllers.
- Não expor entidades JPA diretamente nos contratos REST.
- Definir limites transacionais na camada de serviço.
- Evitar dependências circulares.
- Não compartilhar entidades ou repositories entre microsserviços.

## 6. Persistência e migrações

### 6.1. Isolamento dos bancos de dados

Cada microsserviço de negócio possuirá seu próprio banco PostgreSQL.

| Microsserviço | Banco de dados |
|---|---|
| colaborador-service | `colaborador_db` |
| identidade-service | `identidade_db` |

Cada microsserviço será responsável exclusivamente pelo gerenciamento de seu banco.

Não será permitido:

- Acesso direto ao banco de outro microsserviço.
- Relacionamentos JPA entre entidades de microsserviços diferentes.
- Foreign keys entre bancos de microsserviços diferentes.
- Consultas ou alterações diretas em tabelas pertencentes a outro domínio.

Referências entre domínios deverão utilizar identificadores e mecanismos de comunicação entre serviços.

### 6.2. Migrações

O Flyway será responsável pelo gerenciamento das alterações estruturais dos bancos de dados.

- As migrações deverão ser versionadas por scripts SQL.
- Cada microsserviço possuirá suas próprias migrações.
- Migrações já aplicadas não deverão ser modificadas.
- Alterações posteriores deverão utilizar novas migrações.
- O Hibernate deverá validar o esquema existente utilizando `ddl-auto=validate`.
- O Hibernate não deverá criar ou alterar automaticamente a estrutura dos bancos.

### 6.3. Identificadores UUID

- Utilizar `java.util.UUID` para identificadores internos e o tipo nativo `UUID` no PostgreSQL, sem conversão para colunas textuais ou configuração adicional de tipo sem necessidade.
- Adotar UUID versão 4 (aleatório) como estratégia inicial para novos identificadores gerados pelo serviço.
- Nas entidades que geram seus próprios identificadores, utilizar `@Id` e `@GeneratedValue(strategy = GenerationType.UUID)` sobre atributo `UUID`. O Hibernate 7.4.15.Final adotado, gerenciado pelo Spring Boot, usa geração aleatória v4 por padrão; não adicionar geradores personalizados ou anotações redundantes. A estratégia JPA UUID não fixa por si só a versão do algoritmo para qualquer provedor: reavaliar esse comportamento em atualização do Hibernate.
- Utilizar `UUID.randomUUID()` para identificadores independentes de eventos e operações criados pela aplicação. Gerar uma vez por evento/operação e conservar o valor em retentativas e reprocessamentos, conforme os contratos; não reutilizar o ID da entidade como ID de cada evento independente.
- Preservar os identificadores recebidos de outros serviços como referências à mesma identidade, sem gerar novos valores para a mesma referência. Um registro local que possua identidade própria pode ter seu próprio ID, mantendo separada a referência externa.
- Representar UUIDs nos contratos JSON como strings canônicas, com letras hexadecimais minúsculas, hífens e grupos `8-4-4-4-12`, conforme `UUID.toString()`. A normalização textual não altera o valor da identidade.
- Manter os identificadores imutáveis após atribuição. Garantir integridade no banco com chave primária/NOT NULL, constraints UNIQUE de negócio e FKs aplicáveis dentro do domínio; não criar FKs entre bancos de serviços. A chave primária garante identidade única, mas a proibição de alterar o ID também deve ser respeitada pela aplicação.
- UUID não substitui autenticação, autorização por papel/titularidade ou validação de referência. Também não substitui as regras e constraints de unicidade cadastral de CPF, matrícula e e-mail.

Na M01 a estratégia foi padronizada documentalmente. A M02.01 inicia o mapeamento e os testes de persistência com Setor e sua migration real; a validação de execução deste incremento ocorrerá no CI. Não criar entidades demonstrativas, classes-base, utilitários ou geradores antecipadamente.

Referências técnicas: [Hibernate — geração UUID](https://docs.hibernate.org/orm/7.4/userguide/html_single/#identifiers-generators-uuid), [Java 21 — UUID](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/UUID.html) e [PostgreSQL 18 — tipo UUID](https://www.postgresql.org/docs/18/datatype-uuid.html).

### 6.4. Modelagem cadastral — Setor e Pessoa

Decisão do mentor registrada antes da implementação da M02.01 em 10/12/2026,
formalizada no [ADR-014](adr/ADR-014-modelagem-cadastral.md): duas entidades
principais, **Setor** e **Pessoa**. Gerentes e colaboradores serão linhas da
mesma tabela de pessoas, diferenciadas pelo papel GERENTE ou COLABORADOR.
Constraints únicas nessa tabela garantirão a unicidade global de CPF, matrícula
e e-mail normalizados, inclusive entre papéis. Não utilizar herança JPA,
tabelas separadas por papel ou classes-base genéricas. Setor foi aprovado em
`0b478b1`; o incremento seguinte implementa Pessoa, seu vínculo e constraints,
com validação de execução ainda pendente no CI.

Setor inicia a persistência em `setor.entity`, tabela `setores`, com UUID
gerado pelo provedor JPA, nome/sigla/descrição conforme normalização e limites
do contrato §4, situação ATIVO/INATIVO em STRING, `criadoEm` como Instant em
`timestamptz` e `versao` Long com `@Version`. A criação atribui o instante via
`@PrePersist`; não há setter para ID, data ou versão, e a coluna de criação
não participa de updates JPA. Essa imutabilidade é garantida pelo mapeamento
e API da entidade, sem antecipar triggers ou auditoria genérica.

Flyway cria a tabela na primeira migration versionada real. PostgreSQL garante
PK, NOT NULL, UNIQUE da sigla já normalizada e CHECKs de forma, situação e
versão não negativa. Os índices da PK/UNIQUE são suficientes neste incremento;
não adicionar índices duplicados nem índices para consultas ainda inexistentes.
Hibernate continua exclusivamente com `ddl-auto=validate`. A versão de Setor
é cadastral, sem antecipar versão de integração ou Outbox.

Pessoa fica em `pessoa.entity`, tabela `pessoas`, com UUID, nome (150), CPF
canônico com 11 dígitos, e-mail corporativo normalizado (254), matrícula
ASCII normalizada (40), cargo (100), LocalDate/DATE de admissão, telefone
E.164 ou null (até 16 caracteres incluindo `+`), situação ATIVO/INATIVO e
papel GERENTE/COLABORADOR em STRING. Nome/cargo usam trim; CPF perde a máscara;
e-mail usa trim/lowercase Locale.ROOT e matrícula trim/uppercase Locale.ROOT.
Instant/timestamptz de criação é atribuído por PrePersist. ID, criação e papel
não têm setters e não participam de updates JPA; não há trigger de imutabilidade
contra SQL administrativo. Nenhuma credencial ou estado de segurança é armazenado.

`Pessoa.setor` usa ManyToOne LAZY unidirecional, sem cascade. GERENTE pode
ter setor nulo; COLABORADOR deve possuir referência não nula, garantida por
CHECK e FK. A V2 cria NOT NULL, UNIQUE globais de CPF/matrícula/e-mail e CHECKs
de forma canônica, enums e versões. O único índice adicional é `setor_id`,
pois PostgreSQL não cria automaticamente índice na coluna que referencia a FK;
PK/UNIQUE já possuem índices próprios. A V1 permanece integralmente preservada.

`versao` Long com @Version controla concorrência cadastral. `versaoIntegracao`
Long é independente, inicia em 1 na aplicação e por default no SQL, sem
@Version e sem setter/fluxo de incremento nesta etapa. Alterações cadastrais
não a incrementam automaticamente. Outbox e Saga permanecem pendentes.

A entidade mantém invariantes de forma e persistência. Na M02.03 a entrada do
Service acrescenta dígitos verificadores de CPF, formato/domínio corporativo e
telefone semântico normalizado E.164; essas validações não são impostas às
fixtures históricas que exercitam exclusivamente armazenamento. Setor ativo é
verificado sob lock na criação/transferência, conforme ADR-016/017. A M02.01
validou unicidade no armazenamento; os testes M02.03 exercitam Services reais,
com execução integrada ainda pendente no CI.

### 6.5. Mutações de Setor e concorrência

Conforme [ADR-016](adr/ADR-016-concorrencia-setores.md), atualizar cadastro
adquire bloqueio de linha PESSIMISTIC_WRITE somente por findByIdForUpdate,
compara a versão esperada e mantém @Version. A entidade gerenciada usa
MapStruct.update e Dirty Checking; flush precede a resposta, sem save redundante.
Operações sem mudança validam a versão e não forçam incremento. Sigla UNIQUE
continua arbitrando disputas entre setores; erros desconhecidos não são traduzidos.
Consultas comuns permanecem sem bloqueio. Endpoints e associação HTTP 412 ainda
não estão implementados; a execução dos novos testes depende do CI.

### Protocolo de situação e futura associação de pessoas

SetorService.alterarSituacao usa a mesma consulta bloqueante e pré-condição de
versão da atualização, alterando somente situação. Inativação é permitida com
pessoas vinculadas e não remove vínculos. Reativação é permitida. Estado igual
retorna sem flush explícito ou incremento forçado, mas exige versão válida.

Na M02.03, criação ou transferência de pessoa deverá adquirir o mesmo bloqueio
de escrita da linha do **setor de destino**, verificar ATIVO sob o bloqueio e
mantê-lo até o commit da associação. Vínculo confirmado antes da inativação é
preservado; tentativa posterior encontra INATIVO e deve ser rejeitada. Uma leitura
sem bloqueio seguida de insert não cumpre o protocolo. PessoaService e seu fluxo
funcional ainda não existem; este registro é uma obrigação da etapa futura.

## 7. Comunicação síncrona

A comunicação síncrona entre microsserviços utilizará HTTP REST.

Os clientes HTTP serão implementados utilizando HTTP Service Clients, com interfaces declarativas baseadas em `@HttpExchange` e `RestClient` como implementação subjacente.

A comunicação deverá contemplar:

- Autenticação entre microsserviços.
- Timeouts de conexão e resposta.
- Tratamento padronizado de erros.
- Propagação do contexto de rastreamento.
- Mecanismos de resiliência.

A comunicação interna ocorrerá diretamente entre os microsserviços, sem passar pelo API Gateway.

Operações que exigem confirmação imediata deverão utilizar comunicação síncrona.

Operações críticas de segurança somente poderão retornar sucesso após a confirmação das condições de segurança exigidas pelos requisitos funcionais.

Falhas de comunicação não deverão ser interpretadas como sucesso.

## 8. Comunicação assíncrona

O Apache Kafka será utilizado para publicação e consumo de eventos de negócio.

A comunicação assíncrona será utilizada principalmente para:

- Provisionamento de contas de acesso.
- Sincronização dos dados relevantes à identidade.
- Propagação de alterações cadastrais entre domínios.

A integração com Kafka deverá utilizar Spring Kafka.

### 8.1. Transactional Outbox

A publicação confiável de eventos deverá utilizar o padrão Transactional Outbox.

O microsserviço produtor deverá persistir a alteração de negócio e o respectivo evento Outbox na mesma transação do banco de dados.

A publicação no Kafka ocorrerá posteriormente, por meio de um publicador independente da transação de negócio.

Não deverá existir dependência de uma transação distribuída entre PostgreSQL e Kafka.

### 8.2. Polling Publisher

Os eventos Outbox serão publicados utilizando Polling Publisher, implementado com o mecanismo de agendamento do Spring.

O intervalo inicial será de 1 segundo, configurável externamente.

O publicador deverá:

- Consultar eventos pendentes utilizando consultas indexadas.
- Processar eventos em lotes.
- Continuar o processamento de lotes enquanto houver eventos pendentes elegíveis.
- Controlar a concorrência entre réplicas.
- Preservar a ordem de publicação por agregado.
- Realizar retentativas em caso de falha.
- Marcar eventos como publicados somente após confirmação do Kafka.
- Permitir recuperação de eventos cujo processamento tenha sido interrompido.
- Realizar limpeza periódica dos eventos publicados, conforme política de retenção.

O processamento concorrente não deverá permitir que versões posteriores de um mesmo agregado sejam publicadas antes de versões anteriores pendentes.

O intervalo, tamanho dos lotes e parâmetros de retentativa deverão ser configuráveis.

Inicialmente, não serão utilizados Debezium, Kafka Connect ou CDC.

### 8.3. Estrutura dos eventos

Os eventos deverão possuir, no mínimo:

| Campo | Responsabilidade |
|---|---|
| `eventId` | Identificador único do evento. |
| `eventType` | Identificação do tipo de evento. |
| `pessoaId` | Identificação da pessoa associada ao evento. |
| `aggregateVersion` | Versão do estado do agregado. |
| `data` | Dados necessários ao processamento. |

A estrutura definitiva dos eventos será estabelecida em `05-CONTRATOS.md`.

### 8.4. Particionamento e ordenação

O identificador `pessoaId` deverá ser utilizado como chave de particionamento dos eventos relacionados à pessoa.

Eventos cuja ordenação relativa seja necessária deverão ser publicados no mesmo tópico e direcionados à mesma partição.

A versão do agregado deverá:

- Ser persistida no banco de dados do produtor.
- Ser incrementada de maneira consistente a cada alteração relevante.
- Ser incluída nos eventos publicados.
- Permitir a identificação de eventos desatualizados.

Alterações na quantidade de partições deverão considerar seus impactos sobre a ordenação dos eventos.

### 8.5. Conteúdo dos eventos

Os eventos de sincronização de identidade deverão transportar snapshots dos dados relevantes ao serviço consumidor.

O snapshot deverá representar o estado necessário à sincronização, independentemente dos campos modificados na operação que originou o evento.

Não deverão ser compartilhados dados pessoais desnecessários, credenciais ou informações que não pertençam ao escopo da integração.

Os snapshots cadastrais não poderão sobrescrever estados de segurança gerenciados exclusivamente pelo `identidade-service`.

### 8.6. Idempotência

A arquitetura deverá considerar a possibilidade de entrega duplicada de eventos (*at-least-once*).

Os consumidores deverão:

- Identificar eventos pelo `eventId`.
- Registrar os eventos processados de forma persistente.
- Registrar o processamento e aplicar as alterações de negócio na mesma transação.
- Comparar a versão recebida com a última versão aplicada.
- Impedir efeitos duplicados.
- Impedir que eventos desatualizados sobrescrevam estados mais recentes.

A confirmação do processamento ao Kafka deverá ocorrer somente após a conclusão bem-sucedida da transação local.

Saltos de versão poderão ser aceitos quando o snapshot for suficiente para reconstruir o estado necessário e todas as regras de negócio forem preservadas.

### 8.7. Tratamento de falhas

Os consumidores deverão utilizar os mecanismos de Retry e Dead Letter Topic disponibilizados pelo Spring Kafka.

- Falhas transitórias deverão ser submetidas a retentativas.
- Falhas não recuperáveis deverão ser encaminhadas ao DLT.
- Eventos que esgotarem as retentativas deverão ser encaminhados ao DLT.
- Falhas deverão ser registradas e monitoradas.
- O reprocessamento deverá preservar a idempotência e as regras de versionamento.

O tratamento de falhas não deverá permitir que eventos posteriores comprometam a consistência do agregado.

A estratégia de retentativas, isolamento de agregados afetados e reprocessamento deverá ser detalhada antes da implementação dos consumidores.

## 9. Resiliência

A comunicação síncrona deverá utilizar Resilience4j.

### 9.1. Circuit Breaker

Deverá interromper temporariamente chamadas a serviços que apresentem falhas recorrentes, evitando falhas em cascata.

### 9.2. Retry

Deverá realizar retentativas limitadas em operações que possam ser repetidas com segurança.

Operações não idempotentes não deverão ser repetidas automaticamente sem mecanismos que garantam a segurança da repetição.

### 9.3. Bulkhead

Deverá limitar a utilização concorrente de recursos destinados à comunicação entre microsserviços.

### 9.4. Configuração

Os parâmetros de resiliência deverão ser configuráveis externamente e ajustados com base em testes.

Não deverão existir mecanismos de fallback que retornem sucesso indevido ou comprometam regras de segurança e consistência.

## 10. API Gateway e Service Discovery

### 10.1. API Gateway

O Spring Cloud Gateway será o ponto único de entrada das requisições externas.

Os microsserviços de negócio não deverão ser expostos diretamente ao tráfego externo.

A validação de tokens realizada pelo Gateway não substituirá os mecanismos de autenticação e autorização dos microsserviços.

### 10.2. Service Discovery

A descoberta de serviços utilizará os mecanismos nativos do Kubernetes.

A comunicação deverá utilizar os nomes DNS dos Kubernetes Services, sem dependência de endereços IP fixos dos Pods.

O balanceamento de carga interno será realizado pela infraestrutura do Kubernetes.

Não será utilizado Netflix Eureka.

## 11. Configurações e ambientes

### 11.1. Gerenciamento de configurações

| Recurso | Responsabilidade |
|---|---|
| `application.yml` | Configurações padrão. |
| Spring Profiles | Configurações específicas por ambiente. |
| Kubernetes ConfigMap | Configurações externas não sensíveis. |
| Kubernetes Secret | Credenciais e informações sensíveis. |

Disponibilizar configurações não sensíveis por variáveis de ambiente; segredos de produção por mecanismo externo autorizado, preferencialmente volumes CSI, conforme `04-SEGURANCA.md`.

Informações sensíveis não deverão ser versionadas no Git nem incorporadas às imagens Docker.

Em produção, os Secrets deverão possuir criptografia em repouso e controle de acesso por RBAC.

Não será utilizado Spring Cloud Config.

### 11.2. Ambientes

| Ambiente | Profile | Infraestrutura |
|---|---|---|
| Desenvolvimento | `dev` | Docker Compose |
| Homologação | `staging` | Kubernetes |
| Produção | `prod` | Kubernetes |

Os ambientes deverão possuir isolamento de bancos de dados, credenciais, recursos Kafka e configurações.

Dados reais de produção não deverão ser utilizados nos ambientes de desenvolvimento e homologação.

A mesma imagem Docker validada em homologação deverá ser promovida para produção, sem nova compilação.

## 12. Observabilidade

A observabilidade deverá contemplar métricas, logs e rastreamento distribuído.

| Tecnologia | Responsabilidade |
|---|---|
| Spring Boot Actuator | Health checks e informações operacionais. |
| Micrometer | Instrumentação de métricas. |
| Prometheus | Coleta e armazenamento de métricas. |
| Grafana | Visualização e dashboards. |
| Loki | Centralização de logs. |
| OpenTelemetry | Instrumentação e propagação de rastreamento. |
| Tempo | Armazenamento de traces distribuídos. |

### 12.1. Métricas

Deverão ser monitorados:

- Latência das requisições.
- Taxa de erros.
- Consumo de CPU e memória.
- Pool de conexões dos bancos de dados.
- Quantidade de eventos pendentes no Outbox.
- Tempo de permanência dos eventos no Outbox.
- Falhas de publicação e consumo.
- Consumer lag do Kafka.
- Eventos encaminhados ao DLT.
- Estado dos Circuit Breakers.

### 12.2. Logs e rastreamento

Os logs deverão permitir correlação com os traces distribuídos.

O contexto de rastreamento deverá ser propagado nas comunicações HTTP e Kafka.

Senhas, tokens, credenciais e dados pessoais sensíveis não deverão ser registrados nos logs.

As aplicações deverão disponibilizar health checks adequados à execução em Kubernetes.

## 13. Estratégia de testes

A implementação deverá contemplar testes unitários, de integração, de contratos e End-to-End.

| Tecnologia | Responsabilidade |
|---|---|
| JUnit Jupiter (versão gerenciada pelo Spring Boot) | Testes automatizados. |
| Mockito | Isolamento de dependências. |
| Testcontainers | Testes com PostgreSQL, Kafka e Redis reais. |
| MockMvc | Testes dos endpoints Spring MVC. |
| WireMock | Simulação de integrações HTTP. |
| JaCoCo | Análise de cobertura de código. |

O H2 não deverá ser utilizado como substituto do PostgreSQL nos testes de integração.

Os cenários obrigatórios, critérios de cobertura e ferramentas complementares serão definidos em `06-TESTES.md`.

A compatibilidade das versões das ferramentas de testes com o Spring Boot adotado deverá ser validada antes da implementação.

## 14. Infraestrutura e CI/CD

### 14.1. Docker

Cada aplicação deverá possuir sua própria imagem Docker.

O Docker Compose será utilizado para disponibilizar a infraestrutura necessária ao desenvolvimento local.

### 14.2. Kubernetes

Os ambientes de homologação e produção utilizarão Kubernetes.

A infraestrutura deverá permitir:

- Implantação independente das aplicações.
- Escalabilidade horizontal.
- Balanceamento de carga.
- Health checks.
- Gerenciamento externo de configurações.
- Isolamento dos serviços internos.

Os recursos de implantação deverão ser gerenciados utilizando Helm.

### 14.3. Continuous Integration

O GitHub Actions deverá automatizar:

- Compilação.
- Execução de testes.
- Análise de qualidade de código.
- Verificação de vulnerabilidades.

O SonarQube Cloud será utilizado para análise estática e qualidade de código.

O Trivy será utilizado para análise de vulnerabilidades em dependências e imagens Docker.

### 14.4. Continuous Delivery

O pipeline deverá:

- Construir as imagens Docker das aplicações afetadas.
- Publicar as imagens no Amazon ECR, autenticando o GitHub Actions via OIDC.
- Implantar automaticamente as versões aprovadas em homologação.
- Exigir aprovação manual para implantação em produção.
- Promover para produção a mesma imagem validada em homologação.

Os pipelines deverão identificar as aplicações afetadas pelas alterações, incluindo impactos decorrentes de mudanças na infraestrutura.

Os detalhes operacionais serão definidos em `09-OPERACAO.md`.

### 14.5. AWS e Terraform

Produção-alvo: EKS, ECR, RDS PostgreSQL, MSK, ElastiCache compatível com Redis OSS, SES, VPC, IAM, Secrets Manager, KMS, ALB e ACM. Utilizar Terraform para recursos AWS e Helm para workloads Kubernetes. State Terraform remoto em S3 com criptografia, versionamento, locking e acesso restrito. Isolar ambientes, redes e credenciais. Expor somente entrada HTTPS autorizada: ALB encaminha /api para Gateway e demais rotas para frontend; endpoints internos não são públicos. Manter TLS interno e controles de rede conforme segurança. Bancos separados com usuários exclusivos; não compartilhar tabelas. Homologação e produção promovem o mesmo digest de imagem. Validar custos, região, quotas, disponibilidade e dimensionamento antes de provisionar; configurar AWS Budgets e alertas. Não provisionar recursos pagos sem autorização. Detalhar operação em 09-OPERACAO.md.

### 14.6. Ambiente local

Docker Compose disponibiliza PostgreSQL, Kafka, Redis e Mailpit. Aplicações podem executar localmente durante desenvolvimento; oferecer execução integrada em contêineres. Utilizar versões fixadas e health checks, sem credenciais reais.

## 15. Cache e segurança distribuída

Utilizar Spring Cache com Redis no colaborador-service, padrão Cache Aside, inicialmente consulta de setor por ID, TTL de 60 segundos. Autorizar antes da leitura. Invalidar após commit de alteração; tratar falhas de invalidação com observabilidade e TTL, reconhecendo consistência eventual e possíveis corridas de preenchimento. Fallback de leitura ao PostgreSQL quando Redis indisponível. Chaves isoladas por ambiente e domínio. Não armazenar dados pessoais inicialmente. Validações de integridade, situação ativa e segurança sempre consultam fonte autoritativa. Redis também suporta rate limiting distribuído conforme 04-SEGURANCA.md; falha do limitador crítico não libera operações sensíveis.

Adotar Saga Orquestrada persistente para alterações cadastrais críticas, comandos idempotentes, versões e reconciliação conforme 04-SEGURANCA.md. Validação síncrona de sessões no identidade-service com PostgreSQL primário e Fail Closed. OAuth2 Client Credentials para chamadas internas; identidade-service hospeda Authorization Server. Não utilizar cache positivo de sessões.

## 16. Restrições arquiteturais

- Cada microsserviço deverá possuir autonomia sobre seu domínio e sua persistência.
- Não deverá existir compartilhamento direto de bancos de dados entre microsserviços.
- A comunicação assíncrona não deverá substituir confirmações síncronas exigidas por operações críticas de segurança.
- A arquitetura deverá tolerar duplicidade de eventos sem produzir efeitos duplicados.
- As aplicações não deverão depender exclusivamente do API Gateway para garantir segurança.
- Configurações sensíveis não deverão ser versionadas no repositório.
- Alterações arquiteturais relevantes deverão ser documentadas antes da implementação.
- Decisões arquiteturais relevantes deverão ser registradas em `docs/adr/`.

## 17. Documentos complementares

| Documento | Responsabilidade |
|---|---|
| `01-VISAO-GERAL.md` | Contexto e objetivos do projeto. |
| `02-REQUISITOS.md` | Requisitos funcionais e regras de negócio. |
| `04-SEGURANCA.md` | Arquitetura e mecanismos de segurança. |
| `05-CONTRATOS.md` | Contratos REST e eventos Kafka. |
| `06-TESTES.md` | Estratégia detalhada de testes. |
| `07-ROADMAP.md` | Planejamento incremental da implementação. |
| `08-PROGRESSO.md` | Acompanhamento da evolução do projeto. |
| `09-OPERACAO.md` | Infraestrutura, implantação e procedimentos operacionais. |

As decisões específicas desses documentos deverão respeitar as diretrizes arquiteturais estabelecidas neste documento.

### M02.03 — validações de entrada e armazenamento

NormalizacaoPessoa compartilha regras puras entre DTOs e entidade; validações
semânticas de CPF (@CPF), e-mail (@Email/domínio explícito) e telefone
(libphonenumber 9.0.45) pertencem à entrada do Service. A entidade conserva as
constraints de forma, sem impor CPF semântico às fixtures históricas de persistência.
A máscara CPF só é removida quando corresponde exatamente ao contrato. Telefone
na entidade permanece canônico E.164 ou null, sem alterar fixtures existentes.
DominiosCorporativos usa ConfigurationProperties, lista vazia rejeita cadastros.

### M02.03 — atualização interna não sensível

Conforme ADR-017, lock Pessoa por ID/papel precede a comparação de versão e
qualquer lock do único Setor de destino. Não bloquear origem, não verificar
atividade do vínculo inalterado. Nenhuma operação Setor→Pessoa adquire locks
inversos. No-op continua verificando versão sob lock e não força incremento.
Requests internos não incluem CPF/matrícula/e-mail; HTTP completo, prova de
reautenticação, saga/idempotência e autorização continuam pendentes.

### M02.04 — composição local de comandos

ADR-018 implementa reserva idempotente → domínio → Outbox no cadastro de pessoa
→ resultado numa única transação READ_COMMITTED. MANDATORY no registro Outbox e
na idempotência; JPA/JdbcTemplate usam o mesmo DataSource. Lock da chave precede
Pessoa/Setor (ADRs 016/017), sem ordem inversa. Payload original é JSONB imutável;
estados e campos de publisher serão introduzidos aditivamente na M03.01.
Não compartilhar entidades/classes Java com a identidade; schema JSON é o contrato.

### M02.05 — camada HTTP preparada

ADR-019: controllers em br.com.portalcolaborador.http fora do scan principal,
sem importação produtiva. Cadastros usam ComandosCadastrais e UUID do Principal;
M04 deverá autorizar e validar JWT/sessão antes da ativação. Contratos OpenAPI
3.1 e geração Springdoc só nos testes, sem UI ou api-docs em runtime. DTOs, versão,
locks e atomicidade permanecem no núcleo/orquestração, não no transporte.

### Encerramento M02 — evidência integrada

M02.05 e M02 CONCLUÍDAS no estado 057733d, run 48928116944 aprovado na primeira tentativa conforme mentor: 319 testes (201 unitários/MVC e 118 integração), sem falhas/erros/ignorados, Maven/Docker/Trivy/JaCoCo/Quality Gate aprovados. A aprovação integrada supera a pendência de CI do Bloco 04; não comprova execução separada de cada commit. Controllers continuam fora do component scan. Autenticação, autorização, alterações sensíveis e proteção dos logs PostgreSQL seguem pendentes. Próxima implementação: M03.01 Kafka Producer e Polling Publisher, ainda em andamento.

### M03.01 — Publicação do snapshot Outbox

PublicadorOutbox usa KafkaTemplate, chave pessoaId UUID e JSON original persistido, validado antes do envio. Propagation.NEVER impede envio com transação PostgreSQL aberta. Claim, envio e confirmação são separados; ACK real precede update condicionado ao token/lease. Falha depois do ACK admite repetição com o mesmo eventId, sem reconstruir dados atuais. Sem XA/exactly-once. Observação nativa propaga W3C do contexto real da publicação; não inventa contexto histórico, nem persiste/encaminha Bearer, cookies ou baggage arbitrário. Ver ADR-020 para ordenação e fencing.

### Identidade M03.02

Conta, ativação, snapshot e restrições são independentes; âncora por pessoa serializa também pré-provisionamento em READ_COMMITTED. Sem FK para cadastro, sem credenciais/sessões/saga. Ver [ADR-021](adr/ADR-021-identidade-inbox-e-provisionamento.md).

### Implementação M03.03 — falhas e recuperação Kafka

[ADR-022](adr/ADR-022-kafka-quarentena-e-recuperacao.md) substitui a parada intermediária
do ADR-021. Flow usa TransactionTemplate READ_COMMITTED/10s por entrega; o núcleo
ProvisionamentoContas participa via REQUIRED. Captura apenas classificação segura
antes do rollback, inclusive quando este também falha; listener retorna após commit.
Retry nativo bloqueante, quarentena/ocorrências/pendências e incidentes duráveis;
âncora pessoa → quarentena/ocorrências → Inbox/Conta. Recuperação acrescenta operação/
auditoria após a âncora, com lotes100/30s. Sem lock/transação PostgreSQL durante envio
DLT: persistência, ACK e confirmação são fronteiras separadas e idempotentes.

TPO identifica transporte; eventId/versão/hash conhecido identificam equivalência de
evento. Material original não é reconstruído do cadastro atual. Guardas persistentes,
pause/seek nativos e nova atribuição preservam isolamento. Quando infraestrutura não
permite isolamento, comportamento fail-closed exige recuperação operacional. CLI
sem web sob autorização externa, auditoria durável e revalidação; origem insegura,
identidade/versão/papel divergentes não são corrigidos editando evento. Não há Saga,
provisionamento de credencial ou ativação por simples status ATIVO. Implementado e
validado localmente; aprovação integrada M03.03 permanece pendente.

### M03.04 — Credenciais e notificações da identidade

Implementados no identidade-service, sem módulo compartilhado: V6 credenciais/tokens/auditoria; V7 notificações; V8 integridade de material/lease; V9 rejeições sanitizadas. JDBC participa do mesmo DataSource/JpaTransactionManager usado por Conta/Inbox. Credencial é única porConta, estadoATIVA exige uma credencial e pendente nenhuma, por constraint diferida. BCrypt calculado fora da transação; consumo/estado/credencial/auditoria atômicos.

Locks: âncora pessoa → quarentena/restrições → Conta/Inbox → credencial/token → notificação → auditoria. Claim só bloqueia fila numa transação curta já encerrada antes de adquirir âncora/preparar; envioSMTP sem transação, confirmação por lease/token. Nenhum lock PostgreSQL durante rede. QuarentenaRECUPERANDO continua inelegível; emissão após reconciliação completa e sem retirar bloqueios independentes.

Falha de integridade interna ao convite é operacional, não evento inválido: rollback e partição suspensa sem offset até recuperação. Falhas transitórias preservam retry existente. DLT/quarentenaM03.03 não viram meio de confirmar provisionamento incompleto. Sem exactly-once SMTP/PostgreSQL e sem login, sessões ou endpoints públicos. [ADR-023](adr/ADR-023-credenciais-convites-e-notificacoes.md).

### M03.05 — bootstrap e continuidade

ADR-024 define controle persistente por organização em cada banco, sem FK entre serviços. Bootstrap cadastral usa profile exclusivo/sem web, arquivo protegido e HMAC externo/versionado para replay permanente; Pessoa/Outbox/controle/auditoria na mesma transação. CadastrosGERENTE serializam na mesma linha sem exigir bootstrap em componentes internos legítimos. Identidade conta aptidão real no primário e aplica restrições administrativas sob lock organização→pessoa. Ativação (após BCrypt) e recuperação que remove quarentena seguem essa ordem. Contenções técnicas mantêm fail-closed e podem excepcionalmente deixar zero aptos; isso não autoriza novo bootstrap. Autorização pública/sagas/Kubernetes permanecem futuros.

### M04.01 — andamento do Bloco10

10A/10B forneceram persistência e prova de credenciais. JOSE7.1.3/Nimbus10.9.1, configuração externaRSA/JWKS, emissãoRS256 e refresh opaco foram acrescentados com testes unitários reais. Criação, rotação/reuse, revogação, consulta autoritativa e auditoria estão implementadas e verificadas com PostgreSQL; a suíte integrada final e o harness foram aprovados localmente. O bloqueio anterior de swap foi resolvido pelo usuário. ADR-025 registra fronteiras e ordem de locks; não há endpoints/segurança HTTP produtiva. A validação completa continua obrigatória antes de liberação local para push.


### M04.02 — fundação persistente (Bloco11A)

Authorization Server7.1.3 oficial gerenciado pelo BOM, sem starter/configuração HTTP. ClientesServico compõe JdbcRegisteredClientRepository e o RowMapper Jackson3 oficial; V14 mantém estrutura oficial e acrescenta habilitado=false. Leitura de metadados e estado em uma consulta PostgreSQL, sem cache ou tabela duplicada. Aplicações não são Conta/Pessoa nem possuem sessão de usuário. Nenhum endpoint de token/JWKS ou Resource Server foi configurado; bibliotecas Web/Resource Server transitivas não constituem implementação dessas camadas. [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md), em implementação.

### M04.02 — Authorization Server, Resource Server interno e cliente cadastral

Componentes nativos RegisteredClientRepository/JDBC, ClientSecretAuthenticationProvider, OAuth2ClientCredentialsAuthenticationProvider, JwtGenerator/OAuth2TokenCustomizer e JWKSource integram a infraestrutura RSA já existente. Autenticação BCrypt ocorre antes do lock PostgreSQL do cliente; emissão revalida revisão/habilitação em READ_COMMITTED, assina localmente e retorna após commit. Nenhuma transação distribuída ou sessão de usuário é criada. OAuth2AuthorizationService especializado não armazena Bearer; introspecção/revogação OAuth2 e fluxos interativos não são publicados.

V15 acrescenta revisão monotônica por sequência/trigger; mudança relevante gera novo epoch. O Resource Server interno verifica criptografia/perfil e consulta revisão atual no primário em cada chamada. Uma cadeia cobre somente POST token/GET JWKS; outra, somente POST validação de sessão. Não há cadeia genérica de APIs cadastrais. Cadeias servlet não são criadas nos processos operacionais não web.

No cadastro, Client Credentials usa os gerenciadores oficiais e cache apenas de token de aplicação; @PostExchange/RestClient possuem destino fixo. A entrada pública interna para uso futuro é ValidadorSessaoInterna: distingue false de IdentidadeIndisponivelException e proíbe transação de banco em torno do HTTP. Resilience4j direto limita tentativas e concorrência; executor/fila limitados impõem orçamento ao chamador e propagam contexto de observabilidade. Nenhuma resposta positiva de sessão é armazenada. Ver [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md).

### M04.03 — Fundação12A de Resource Server

Decoders de usuário específicos usam chaves públicas locais na identidade e JWKS fixo na origem autorizada no cadastro. Perfil e authorities preservam o emissorM04.01; código Java permanece independente por serviço. Beans qualificados isolam usuário/serviço, e o conversor de scopes da cadeia interna é explícito para evitar autoseleção do conversor de roles. Somente bibliotecas Resource Server/JOSE gerenciadas foram adicionadas ao cadastro; nenhum starter ou cadeia geral foi ativado. Contextos focados reais verificaram ausência de login/rotas novas e preservação da M04.02.

Cache JWKS é material público, não autorização. Consulta autoritativa por requisição, RBAC e titularidade continuam para os próximos incrementos; nenhum serviço pode liberar API apenas com o novo decoder. [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md) em implementação. Harness recebeu somente configuração pública necessária e foi compilado; sua jornada completa não foi executada no12A.

### Fronteiras HTTP de usuário —12C

Resource Server oficial utiliza exclusivamente o manager composto JWT/sessão de12B; contexto stateless, sem cache positivo. Identidade consulta o primário local; cadastro mantém ClienteIdentidade/OAuth2 e resiliência existentes. Cadeias ordenadas isolam OAuth2 e serviço, bloqueiam descoberta implícita, preservam health técnico e fecham demais rotas com deny-all. A infraestrutura HTTP está conectada; RBAC/titularidade e liberação dos controllers ainda não. Ver [ADR-027](adr/ADR-027-resource-server-e-autorizacao-de-usuario.md) e classificação em [contratos](05-CONTRATOS.md).


### 12C.1 — infraestrutura técnica comum

Decisão revisada em 16/12/2026 (12C.1): a biblioteca Maven `portal-security-common` reúne perfil JWT, composição do provider, cadeias HTTP de usuário e representação técnica de erros. Não é aplicação, não contém segredos, bancos, regras de negócio, consulta de sessão, emissão de token nem acesso HTTP a identidade. A configuração local injeta explicitamente a política de erros e os adaptadores autoritativos existentes; `permissoesUsuario` permanece deny-all. A biblioteca é JAR comum instalado antes dos builds dos serviços; imagens continuam separadas, com contexto Docker na raiz e allowlist de arquivos. Cobertura JaCoCo da biblioteca usa dados de execução das duas suítes; módulo incluído no Sonar sem exclusões. A decisão de duplicar os mecanismos técnicos em 12A–12C fica superada; não se compartilham entidades/domínio/estado. Risco: acoplamento de versão do JAR, mitigado por versão explícita e testes/CI de ambos os consumidores. Sem mudança de contrato ou gates. Validação remota pendente.


### 12D — fronteira de aplicação autorizada

12D implementa `@EnableMethodSecurity` e `@PreAuthorize` na fronteira `AdministracaoCadastral`, única entrada usada pelos três controllers administrativos preparados. A fachada exige GERENTE autenticado; os comandos de cadastro conferem ator do contexto idempotente com a identidade do SecurityContext. Serviços transacionais internos, bootstrap e Outbox continuam sem dependência de usuário HTTP. A política candidata `PoliticaAdministrativa` usa matchers de método/path e autorização nativa por role, limitando-se aos onze handlers existentes (cinco de setor, três de colaborador e três de gerente). Não liberar mutações de pessoa, consulta própria ou saga. Em conformidade com M05.01/M05.02, controllers permanecem fora do scan produtivo e a política produtiva continua deny-all. A política candidata e os handlers são exercitados por importação explícita/TestBean exclusivamente em testes, com autenticação real e PostgreSQL; a ativação será controlada na M05. Não há flag produtiva de bypass. AccessDeniedException na fronteira MVC mapeia403 sanitizado. Sem alteração de contrato, dependências, migrations ou gates.


### 12E — titularidade e consulta própria

A consulta própria preparada no12E exige GERENTE ou COLABORADOR, JWT autenticado e sessão vigente; o titular deriva exclusivamente do sub validado. ConsultaPropria não recebe ID e reaproveita busca por UUID/papel. Rejeita cadastro inativo e divergência de papel; não permite selecionar terceiro por URL, query ou headers. Retorna DTO funcional MeusDadosResponse, ETag forte e no-store. GET /api/v1/pessoas/me entra na política candidata, sem registro produtivo até M05.02; alterações de pessoa e operações de saga continuam negadas.
