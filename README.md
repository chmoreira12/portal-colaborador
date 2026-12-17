# Portal do Colaborador

Plataforma corporativa educacional e de portfólio. A documentação normativa está
em [docs/](docs/01-VISAO-GERAL.md) e o estado verificável em
[08-PROGRESSO.md](docs/08-PROGRESSO.md).

**M03 e M03.05 CONCLUÍDAS (c67d1b5/run49295505656, conforme mentor). M04.01 CONCLUÍDA; M04.02 CONCLUÍDA (57538b2/workflow49672820889, conforme mentor); M04.03 CONCLUÍDA e integrada (6b36d19/run49938452533); M04.04 EM ANDAMENTO.**
549 testes aprovados:368 cadastrais,179 identidade,2 distribuídos; zero falhas/erros/ignorados. e8feff8/run49433447509/job152164173100, SUCCESS confirmado pelo mentor; Docker dos dois serviços, Trivy e Quality Gate aprovados.
M04.01 implementada internamente: autenticação nativa, RSA/RS256/JWKS público interno, sessões persistentes, rotação de refresh, reuse detection, revogação e validação autoritativa. Validação local aprovada:549 testes (368 cadastro,179 identidade,2 distribuídos), zero falhas/erros/ignorados; CI integrado aprovado em e8feff8. Sem endpoints de autenticação ou autorização HTTP produtiva.
Controllers administrativos do colaborador-service permanecem fora do scan.

**M01 — Fundação técnica e CI inicial e M01.05 CONCLUÍDAS.**
Fechamento documental versionado em `7a1ef2f`, com run `48601196280` aprovado
na primeira tentativa: 32 testes, caches e todos os gates, conforme mentor.
As evidências anteriores de `f92b864` e limitações estão consolidadas ao final
deste README e em [08-PROGRESSO.md](docs/08-PROGRESSO.md).

Existe a fundação do colaborador-service, com infraestrutura local, testes,
Dockerfile e CI/gates aprovados. A **M02.01 — Modelagem cadastral e persistência
está CONCLUÍDA**, com Setor/Pessoa, relacionamento JPA, V1/V2, integridade
concorrente e evolução do schema aprovados pelo mentor no commit `26740ba`,
[run 48619483091](https://github.com/chmoreira12/portal-colaborador/actions/runs/48619483091),
na primeira tentativa: **55 testes (18 unitários e 37 de integração), zero
falhas, erros ou ignorados**, Trivy e SonarQube Quality Gate aprovados.
O serviço mantém build e parent independentes. O `pom-sonar.xml` na raiz é
exclusivo para análise Sonar, sem ser parent do serviço.
Não há endpoints de negócio. **M02.02 CONCLUÍDA**: aprovação integrada em
`f26581f`, run `48847502838`, conforme mentor, com 171 testes (91 unitários,
80 de integração), zero falhas/erros/ignorados e todos os gates aprovados.
Os oito testes concorrentes de setores passaram. Isso valida o estado integrado,
sem atribuir execução isolada aos commits intermediários ou aceite de endpoints.
**M02.03 CONCLUÍDA**: o Bloco 02 implementou o domínio interno de pessoas,
aplicando efetivamente o protocolo de bloqueio de setor, aprovado no CI de 30685ef. Novos incrementos aguardam CI.

### M02.01 — Entidade Setor e persistência

A decisão do mentor estabelece **Setor e Pessoa** como entidades principais.
Pessoa representa os dois papéis na mesma tabela, com unicidade global de CPF,
matrícula e e-mail. Não há herança JPA ou classes-base. Ver
[arquitetura §6.4](docs/03-ARQUITETURA.md#64-modelagem-cadastral--setor-e-pessoa)
e [ADR-014](docs/adr/ADR-014-modelagem-cadastral.md).

[Setor](colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/entity/Setor.java)
fica no pacote funcional `setor.entity`: UUID gerado por `GenerationType.UUID`,
nome (1–150), sigla ASCII normalizada com trim/uppercase Locale.ROOT (1–20),
descrição opcional com trim (até 500, vazia vira null), situação textual ATIVO/
INATIVO, Instant de criação e versão otimista Long. ID, criação e versão não
possuem setters; `@PrePersist` atribui o instante e `updatable=false` preserva
a criação nas atualizações JPA. Isso não equivale a bloquear SQL administrativo
direto por trigger.

A [V1__criar_setores.sql](colaborador-service/src/main/resources/db/migration/V1__criar_setores.sql)
cria `setores`, com UUID e timestamptz nativos, NOT NULL, PK, UNIQUE da sigla
normalizada e CHECKs de forma/situação/versão. A comparação ASCII da sigla usa
collation C. Não há índices redundantes: PK e UNIQUE já criam seus índices.
Flyway mantém a responsabilidade pelo DDL e Hibernate continua em validate.

Oito cenários de Setor aninhados em
[ColaboradorServiceApplicationIT](colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java)
reutilizam contexto, profile test e PostgreSQL 18.7 via `@ServiceConnection`:
migration aplicada, UUID/atributos normalizados, limites/descrição nula,
unicidade, NOT NULL, CHECKs/limites SQL, preservação da criação e versão,
conflito otimista entre transações independentes. Os testes usam commits de
transação, leitura em novos persistence contexts e limpeza dos registros; SQL inválido usa
rollback. A execução de Setor foi aprovada pelo mentor no run acima, com
40 testes totais. Nenhuma execução pesada foi repetida localmente.

### M02.01 — Entidade Pessoa e relacionamento com Setor

[Pessoa](colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/pessoa/entity/Pessoa.java)
e os enums PapelPessoa/SituacaoPessoa ficam em `pessoa.entity`. CPF é persistido
com 11 dígitos, matrícula em uppercase e e-mail em lowercase Locale.ROOT,
preservando zeros da matrícula. Nome/cargo usam trim, admissão usa LocalDate,
criação usa Instant UTC e enums usam STRING. Telefone deve ser E.164 ou null;
não há conversão de formatos locais nesta camada. ID, criação e papel não têm
setters e são `updatable=false` no JPA; isso não bloqueia SQL administrativo direto.

A [V2__criar_pessoas.sql](colaborador-service/src/main/resources/db/migration/V2__criar_pessoas.sql)
cria a tabela única para GERENTE/COLABORADOR e UNIQUE globais de CPF, matrícula
e e-mail. A FK para Setor é unidirecional, LAZY e sem cascade no JPA. Um CHECK
exige setor para colaborador, enquanto gerente pode não ter setor. Há índice
em setor_id, sem duplicar os índices de PK/UNIQUE. V1 e ddl-auto=validate preservados.

`versao` usa @Version; `versaoIntegracao` inicia em 1, sem @Version e sem
incremento automático ou API de alteração neste incremento. Nove novos testes
na suíte PessoaPersistence reutilizam contexto/Testcontainers: V1/V2 aplicadas,
atributos e lazy loading, gerente com/sem setor, colaborador com/sem setor,
FK, unicidade entre papéis, versões independentes, imutabilidade e constraints SQL.
Os 40 testes anteriores foram preservados; somente o helper transacional foi
movido ao escopo externo para reutilização. Pessoa/V2 foram aprovados em
`1313dd6`, run `48615291205`, com 49 testes; o run final de `26740ba` confirma
55 testes e a regressão completa, conforme mentor. Nada foi reexecutado localmente
neste fechamento documental.

Validação semântica de CPF/e-mail e de setor ativo e normalização completa de
telefone permanecem para os incrementos de domínio correspondentes. A M02.01
não criou services, repositories, DTOs ou endpoints; SetorRepository e DTOs/Mapper
de Setor são incrementos da M02.02, que já contém SetorService interno.
Controllers, endpoints, Kafka, Outbox e Saga continuam pendentes.

### M02.01 — Integridade concorrente e encerramento

A suíte CadastroIntegrity do teste existente comprova quatro disputas concorrentes
de unicidade (sigla de setor e CPF/matrícula/e-mail entre gerente e colaborador),
com um único commit e uma rejeição pela constraint esperada/SQLSTATE 23505.
Também comprova conflito otimista de Pessoa e evolução Flyway V1→V2 em schema
isolado, preservando os dados de um setor previamente confirmado. Usa conexões,
EntityManagers e transações independentes, barreira, timeouts finitos e cleanup,
sem Thread.sleep. Os seis cenários e os testes anteriores foram aprovados no run
final, conforme evidência reportada pelo mentor; não houve nova execução local.

Critérios da M02.01 conferidos no [roadmap](docs/07-ROADMAP.md#5-m02--núcleo-cadastral-setores-pessoas-e-outbox):
modelagem sem herança artificial, UUID, versões independentes, unicidade global,
constraints/índice/FK, migrations e concorrência PostgreSQL. Produção e V1/V2
foram preservadas no incremento de testes e neste fechamento. A conclusão não
representa aceite funcional dos cadastros: services, DTOs, endpoints, regras de
setor ativo, Outbox/Saga e fluxo de incremento da versão de integração continuam
nos incrementos previstos. Ver evidências e continuidade em
[08-PROGRESSO.md](docs/08-PROGRESSO.md).

### M02.02 — MapStruct, DTOs e normalização

[MapStruct 1.6.3](https://mapstruct.org/documentation/stable/reference/html/)
é o padrão oficial entidade/DTO nos microsserviços Java, registrado antes do
código em AGENTS, arquitetura e [ADR-015](docs/adr/ADR-015-mapstruct-e-dtos.md).
Mapeamentos são gerados em compilação, com chamadas Java tipadas; sem Lombok,
ModelMapper ou BaseMapper. `mapstruct.version` centraliza annotations e processor,
este somente em annotationProcessorPaths do Compiler Plugin. Boot 4.1.3 mantém
seu gerenciamento: Compiler Plugin 3.15.0, release 21 e parameters=true herdados,
conferidos nos POMs parent/BOM disponíveis localmente, sem executar Maven.
A configuração utiliza mecanismos documentados de annotation processing e Spring;
a compatibilidade executável será comprovada no CI, sem alegar compilação local.

Em `setor.dto`, os Records SetorCreateRequest, SetorUpdateRequest e SituacaoRequest
validam campos do contrato. Os construtores compactos normalizam antes da validação
da instância: nome trim (1–150), sigla trim/uppercase Locale.ROOT (ASCII, 1–20),
descrição trim (até 500, vazia vira null) e situação obrigatória. A classe
`setor.normalizacao.NormalizacaoSetor` compartilha exatamente as três regras
existentes com Setor; não acrescenta validação ou regra de negócio. Respostas
SetorResponse/SetorResumoResponse mantêm os campos do contrato, UUID/Instant/Long
e enum tipados; não expõem a entidade como resposta HTTP.

[SetorMapper](colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/setor/mapper/SetorMapper.java)
usa componentModel spring e unmappedTargetPolicy ERROR. Cria Setor pelo construtor
público existente e converte para os dois Records de resposta. A atualização
MappingTarget permite apenas nome/sigla/descricao, com ignoreByDefault e
SET_TO_NULL explícitos: PUT com descrição null remove o valor anterior. ID,
versão, situação e criação são preservados. O mapper não valida, consulta ou
controla transações; a validação dos requests é acionada pelo proxy Spring do
Service, depois de construídos/normalizados. A fronteira HTTP permanece futura.

SetorRequestTest usa Validator real; SetorMapperTest usa a fábrica oficial
Mappers.getMapper para carregar a implementação gerada, sem mock, contexto
Spring ou PostgreSQL. Metadata persistida da entidade é somente fixture de teste.
Os 58 testes anteriores foram preservados. Nenhum build/teste/scan foi executado
localmente neste incremento; geração, compilação, testes e análise da nova
dependência foram aprovadas em bb330bd pelo mentor; a validação dos incrementos
mais recentes do Service permanece pendente no GitHub Actions. Fontes em `target/generated-sources/annotations`
ficam ignoradas pelo Git; não criar ou versionar SetorMapperImpl.
Próximo passo é revisão/versionamento e CI, sem antecipar services ou endpoints.

### M02.02 — Atualização, situação e concorrência de Setor

SetorService.atualizar recebe UUID, versão esperada não negativa e request
normalizado. A consulta específica findByIdForUpdate usa JPQL parametrizado e
PESSIMISTIC_WRITE; consultas comuns não adquirem esse bloqueio. A versão é
comparada antes de alterar a entidade gerenciada, preservando @Version. MapStruct
edita apenas nome/sigla/descrição; null remove a descrição. Dirty Checking e flush
retornam a versão efetiva, sem save redundante ou incremento forçado em no-op.
ID, criação e situação são preservados pela atualização cadastral.

alterarSituacao reutiliza o mesmo bloqueio/pré-condição e altera somente situação.
Inativar não exclui nem remove vínculos; reativação é permitida. No-op também
valida a versão. SiglaDuplicadaException traduz somente uk_setores_sigla/23505;
VersaoDesatualizadaException terá HTTP 412/VERSAO_DESATUALIZADA. Endpoints e
tratamento HTTP de domínio ainda não foram implementados.

Os testes novos reutilizam o contexto PostgreSQL/Testcontainers existente. Nas
disputas, transações e conexões são independentes, o primeiro flush permanece
não confirmado e pg_blocking_pids comprova a espera antes de liberar o commit.
Há timeouts finitos, executores encerrados e limpeza dos dados, sem Thread.sleep.
Também simulam exclusivamente em teste o protocolo futuro da M02.03: bloquear
o setor de destino, verificar ATIVO e manter o lock até commit da associação.
As duas ordens com inativação são cobertas; não há PessoaService implementado.
Execução desses novos testes e aprovação dos gates permanecem pendentes no CI.
Detalhes da decisão e contenção: [ADR-016](docs/adr/ADR-016-concorrencia-setores.md).

## Pré-requisitos e validação

- JDK 21 LTS.
- Acesso à internet para o primeiro download do Maven e das dependências.
- Docker em execução e acessível ao usuário para os testes de integração.
- Acesso ao Docker Hub para a imagem `postgres:18.7` e imagens auxiliares do
  Testcontainers. Os testes independem de Compose ou banco instalado no host.

No ambiente de desenvolvimento indicado:

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"
cd colaborador-service
./mvnw -version
./mvnw -B clean verify
./mvnw -B dependency:tree
```

O Wrapper usa Maven 3.9.12, com scripts oficiais do Maven Wrapper 3.3.4
(`only-script`, sem JAR do wrapper). No Windows, usar `mvnw.cmd`.
O parent Spring Boot 4.1.3 gerencia dependências e plugins; a aplicação é um JAR
`br.com.portalcolaborador:colaborador-service:0.0.1-SNAPSHOT` para Java 21.

Surefire executa `*Test` na fase `test`; Failsafe executa `*IT` em
`integration-test` e verifica o resultado em `verify`. A persistência é testada
em `ColaboradorServiceApplicationIT`; há também `CorrelatedLoggingIT` para logs.
O primeiro inicia o contexto Spring com
`@SpringBootTest`, conecta ao PostgreSQL 18.7 via `@ServiceConnection`, confirma
JPA/Flyway disponíveis e executa SQL real. Consulte
`target/failsafe-reports/` para os resultados. `./mvnw test` isoladamente não
executa essa integração. Falta de Docker deve causar falha, sem pular o teste.

## Execução local

Com o PostgreSQL local já disponível, o profile `dev` configura por padrão:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://127.0.0.1:${POSTGRES_PORT:5432}/colaborador_db
    username: colaborador_user
    password: ${SPRING_DATASOURCE_PASSWORD}
```

A senha é obrigatória e não possui valor padrão. Use a senha local do usuário
`colaborador_user`, nunca a administrativa. Se `POSTGRES_PORT` não for definido,
a porta é 5432. O Spring Boot auto-configura o DataSource e identifica o driver
PostgreSQL presente nas dependências, sem beans personalizados ou driver
explicitamente declarado.

`SPRING_DATASOURCE_URL` e `SPRING_DATASOURCE_USERNAME` podem sobrescrever os
valores locais; `SPRING_DATASOURCE_PASSWORD` fornece a senha. O Boot não carrega
`.env` automaticamente. Para execução interativa no Bash, dentro do serviço,
sem registrar a senha no histórico ou em argumentos:

```bash
read -r -s -p 'Senha local de colaborador_user: ' SPRING_DATASOURCE_PASSWORD
printf '\n'
export SPRING_DATASOURCE_PASSWORD
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
# Após encerrar a aplicação:
unset SPRING_DATASOURCE_PASSWORD
```

Não versione nem imprima senhas. Para porta local diferente, exporte também
`POSTGRES_PORT` com a porta efetivamente publicada pelo Compose.

A aplicação escuta em `127.0.0.1:8080` por padrão. O Actuator expõe por HTTP
somente `GET /actuator/health`, sem componentes ou detalhes internos, e não
expõe endpoints por JMX. `SERVER_ADDRESS` permite configurar outro endereço
explicitamente quando o ambiente exigir.

Hibernate usa `ddl-auto=validate` e `open-in-view=false`; Flyway fica
habilitado no desenvolvimento e nos testes, e desabilitado no runtime de
staging/prod, conforme os profiles descritos abaixo. Ainda não existem entidades ou migrações de negócio: não há script
artificial de schema e o Flyway pode informar ausência de migrações. O teste
utiliza banco descartável gerenciado pelo Testcontainers, sem depender das
variáveis de conexão local. O Testcontainers não utiliza o volume persistente
do Compose.

## PostgreSQL local — M01.03

Na raiz, `compose.yml` define o projeto `portal-colaborador` e o serviço
`postgres`, com imagem `postgres:18.7`. A configuração contém:

- Volume nomeado `postgres_data`, montado em `/var/lib/postgresql` (nome físico
  normalmente `portal-colaborador_postgres_data`).
- Porta `127.0.0.1:${POSTGRES_PORT:-5432}:5432`, acessível ao host por loopback.
- Credenciais externas por `.env`, ignorado pelo Git; `.env.example` é o modelo
  versionável. Variáveis obrigatórias: `POSTGRES_ADMIN_PASSWORD`,
  `POSTGRES_COLABORADOR_PASSWORD` e `POSTGRES_IDENTIDADE_PASSWORD`.
  `POSTGRES_PORT` permite ajustar a porta local, com padrão 5432.
- Diretório `infrastructure/docker/postgres/init/` montado somente para leitura
  em `/docker-entrypoint-initdb.d`.
- Healthcheck com `pg_isready -h 127.0.0.1 -U postgres -d postgres`, intervalo
  de 10s, timeout de 5s, cinco tentativas e período inicial de 30s.
  Ele verifica disponibilidade do servidor; não comprova isolamento nem
  autenticação dos usuários de aplicação.

O script `infrastructure/docker/postgres/init/01-create-databases.sh` cria
`colaborador_db` com proprietário `colaborador_user` e `identidade_db` com
proprietário `identidade_user`. Ambos têm LOGIN, sem SUPERUSER, CREATEDB ou
CREATEROLE. O script revoga todos os privilégios de PUBLIC nos dois bancos;
assim, a configuração prevê acesso exclusivo de cada usuário ao próprio banco,
preservando a administração pelo superusuário `postgres`.

O entrypoint executa esse script na primeira inicialização de um diretório de
dados vazio. Com volume já inicializado, alterar `.env` ou o script não reaplica
senhas ou permissões aos dados existentes. Não remover volumes para reaplicar
configurações. As saídas de validação do isolamento e da persistência ainda não
foram apresentadas; os comandos abaixo são procedimentos, não resultados.

### Inicialização

Na raiz do repositório, caso `.env` ainda não exista, copie `.env.example` para
`.env` e preencha localmente as três senhas distintas. Preserve um `.env`
existente e não compartilhe seu conteúdo. O Compose carrega esse arquivo;
o Spring Boot continua exigindo sua própria configuração externa descrita acima.

```bash
docker compose -f compose.yml config --quiet
docker compose -f compose.yml up -d --wait postgres
docker compose -f compose.yml ps postgres
docker compose -f compose.yml exec postgres pg_isready -h 127.0.0.1 -U postgres -d postgres
```

O resultado esperado é o serviço saudável e o servidor aceitando conexões.
Use `config --quiet` para validar sem imprimir a configuração com segredos.

### Validação de acesso e isolamento — confirmada pelo usuário

Os comandos pedem a senha interativamente (`-W`), sem colocá-la na linha de
comando. O host explícito força conexão TCP. Execute os quatro individualmente:

```bash
docker compose -f compose.yml exec postgres psql -X -h 127.0.0.1 -U colaborador_user -d colaborador_db -W -v ON_ERROR_STOP=1 -c 'SELECT current_user, current_database();'
docker compose -f compose.yml exec postgres psql -X -h 127.0.0.1 -U identidade_user -d identidade_db -W -v ON_ERROR_STOP=1 -c 'SELECT current_user, current_database();'
docker compose -f compose.yml exec postgres psql -X -h 127.0.0.1 -U colaborador_user -d identidade_db -W -v ON_ERROR_STOP=1 -c 'SELECT current_user, current_database();'
docker compose -f compose.yml exec postgres psql -X -h 127.0.0.1 -U identidade_user -d colaborador_db -W -v ON_ERROR_STOP=1 -c 'SELECT current_user, current_database();'
```

Espera-se sucesso nos dois primeiros, identificando o usuário e banco corretos,
e recusa por falta de permissão de conexão nos dois últimos. Erro de senha ou
servidor indisponível não comprova isolamento. Registrar as saídas sanitizadas.

### Validação de persistência — confirmada pelo usuário

No banco local de laboratório, o procedimento abaixo grava somente um marcador
sintético de verificação, sem criar migração ou entidade da aplicação:

```bash
docker compose -f compose.yml exec postgres psql -X -h 127.0.0.1 -U colaborador_user -d colaborador_db -W -v ON_ERROR_STOP=1 -c "CREATE TABLE IF NOT EXISTS public.m0103_persistencia (id integer PRIMARY KEY, marcador text NOT NULL); INSERT INTO public.m0103_persistencia VALUES (1, 'M01.03') ON CONFLICT (id) DO NOTHING; SELECT * FROM public.m0103_persistencia WHERE id = 1;"
docker compose -f compose.yml restart postgres
docker compose -f compose.yml up -d --wait postgres
docker compose -f compose.yml exec postgres psql -X -h 127.0.0.1 -U colaborador_user -d colaborador_db -W -v ON_ERROR_STOP=1 -c 'SELECT * FROM public.m0103_persistencia WHERE id = 1;'
```

Compare o marcador antes e depois do reinício. Este roteiro verifica retenção
após reiniciar o mesmo contêiner; não demonstra recuperação após sua recriação
ou restauração de backup. Não há comandos de remoção de contêineres ou volumes.
O usuário confirmou também a persistência após remoção e recriação do contêiner
e a remoção da tabela de teste. Essa evidência, registrada com a conclusão do
PostgreSQL em `956caa6`, supera o alcance do procedimento de reinício acima;
não houve repetição dessas operações neste fechamento.

O usuário confirmou inicialização, criação dos bancos/usuários, acesso ao próprio
banco e recusa do acesso cruzado. Testcontainers valida separadamente a aplicação,
sem substituir essa evidência do Compose. Mailpit, profiles, Dockerfile e CI
também foram concluídos na M01. Commits e pushes são realizados pelo usuário após revisão.

## Tópicos Kafka locais — M01.03

O broker KRaft foi versionado em `92947e7`, usando `apache/kafka:4.2.2`.
A metodologia incremental está registrada em `98a8766`. O serviço auxiliar
`kafka-init` usa a mesma imagem, aguarda o healthcheck do broker por
`depends_on: condition: service_healthy` e executa
`infrastructure/docker/kafka/init/01-create-topics.sh` com Bash. O script fica
montado somente para leitura; o auxiliar encerra após concluir, sem reinício
automático e sem iniciar outro broker.

Conforme [o contrato Kafka](docs/05-CONTRATOS.md#10-contrato-kafka-v1):

| Tópico | Partições | Replicação local | Retenção (`retention.ms`) |
|---|---|---|---|
| `portal.pessoas.cadastro.v1` | 3 | 1 | 7 dias (`604800000`) |
| `portal.pessoas.cadastro.v1.dlt` | 3 | 1 | 30 dias (`2592000000`) |

Na raiz do repositório, com o `.env` local já configurado para o Compose:

```bash
bash -n infrastructure/docker/kafka/init/01-create-topics.sh
docker compose -f compose.yml up -d kafka-init
docker compose -f compose.yml logs --follow kafka-init
docker compose -f compose.yml ps -a kafka-init
```

O estado esperado do auxiliar é `Exited (0)`. Os logs mostram a criação e a
descrição de cada tópico. Para descrever novamente, quando necessário:

```bash
docker compose -f compose.yml exec -T kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --describe --topic portal.pessoas.cadastro.v1
docker compose -f compose.yml exec -T kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:29092 --describe --topic portal.pessoas.cadastro.v1.dlt
```

O script conecta ao listener interno `kafka:29092` usando `kafka-topics.sh`.
`--create --if-not-exists` evita recriação; a descrição subsequente verifica
três partições, uma réplica por partição e retenção explícita compatível.
Se algum valor divergir ou a retenção explícita estiver ausente, encerra com
código não zero e diagnóstico. Não altera configurações existentes nem exclui
tópicos ou mensagens; correções exigem análise própria antes de nova execução.
A retenção configurada continua sendo aplicada normalmente pelo broker.

Para reexecutar o auxiliar já encerrado, use
`docker compose -f compose.yml up -d kafka-init`. A repetição com os tópicos
compatíveis mantém o mesmo estado. Não existem producers, consumers ou lógica
de tratamento da DLT nesta etapa; somente sua criação declarativa.

## Redis local — M01.03

Conforme [ADR-008](docs/adr/ADR-008-redis-cache-e-rate-limiting.md), o Compose
isola cache e contadores em duas instâncias da imagem oficial `redis:8.6.8`:

| Serviço | Endereço no host | maxmemory | Política | Persistência |
|---|---|---|---|---|
| `redis-cache` | `127.0.0.1:6379` | `64mb` (67108864 bytes) | `allkeys-lru` | RDB e AOF desabilitados; `/data` em tmpfs |
| `redis-rate-limit` | `127.0.0.1:6380` | `64mb` (67108864 bytes) | `noeviction` | AOF, fsync a cada segundo; volume `redis_rate_limit_data` em `/data` |

Na rede Compose, os endereços são `redis-cache:6379` e
`redis-rate-limit:6379`. O cache pode descartar chaves sob pressão de memória;
a instância dos contadores rejeita escritas que excedam seu limite, evitando
eviction dos contadores. `maxmemory` limita o uso gerenciado pelo Redis, não a
memória total do contêiner. AOF `everysec` pode perder aproximadamente um segundo
de escritas em falha abrupta; não garante ausência de perda nem implementa
fail closed na aplicação. Não há integração Java, cache ou rate limiting
aplicacional nesta etapa.

As senhas locais são distintas e externas: configure `REDIS_CACHE_PASSWORD` e
`REDIS_RATE_LIMIT_PASSWORD` no `.env`, usando os placeholders do `.env.example`
apenas como modelo. O Compose exige valores não vazios. Preserve as demais
entradas do `.env`, não versione o arquivo e não exponha senhas em comandos ou
saídas compartilhadas. Nesta implementação foram preparadas senhas aleatórias
locais no `.env`, sem exibição de valores.

Cada serviço recebe somente sua própria senha em `REDIS_PASSWORD`, utilizada
por `requirepass`. Os healthchecks autenticam com `REDISCLI_AUTH` e exigem
resposta exata `PONG`; executam a cada 10s, com timeout 5s, cinco tentativas e
período inicial 10s. A execução ocorre com o usuário `redis` da imagem.

Para validar a configuração e iniciar somente os dois serviços:

```bash
docker compose -f compose.yml config --quiet
docker compose -f compose.yml up -d --wait redis-cache redis-rate-limit
docker compose -f compose.yml ps redis-cache redis-rate-limit
```

`--wait` aguarda ambos ficarem saudáveis, incluindo o PING autenticado. Não
imprima `docker compose config` sem `--quiet`, pois a saída pode conter senhas.
PostgreSQL e Kafka não são reiniciados por esses comandos. A M01.03 foi
concluída com o Mailpit em `bbd18d5`; a M01.04 está concluída tecnicamente, conforme o registro de Actuator.

## Mailpit local — M01.03

Redis foi concluído e versionado em `fe36cc9`. O serviço `mailpit` usa a imagem
oficial `axllent/mailpit:v1.34.1` para capturar e-mails fictícios no laboratório:

- SMTP no host: `127.0.0.1:1025`, sem autenticação ou TLS.
- Interface web e API: http://127.0.0.1:8025 .
- Na rede Compose: SMTP em `mailpit:1025`.
- Volume nomeado `mailpit_data` montado em `/data`, com
  `MP_DATABASE=/data/mailpit.db` e `MP_MAX_MESSAGES=500`. O Mailpit remove
  periodicamente as mensagens mais antigas quando o limite é excedido.
- Healthcheck: `wget` da imagem consulta `http://127.0.0.1:8025/readyz`, a cada
  10s, timeout 5s, cinco tentativas e período inicial de 10s.

Não há arquivos de autenticação ou certificados SMTP configurados, nem relay
ou forwarding para servidores externos; `MP_SMTP_RELAY_ALL=false`. Os e-mails
ficam capturados localmente, sem entrega aos destinatários externos. Essa
configuração é exclusiva do laboratório e não configura Amazon SES.

Para validar e iniciar somente o novo serviço, na raiz:

```bash
docker compose -f compose.yml config --quiet
docker compose -f compose.yml up -d --wait mailpit
docker compose -f compose.yml ps mailpit
```

Teste essencial de recebimento (Python 3, biblioteca padrão; uma mensagem
fictícia sem login ou STARTTLS, conferida automaticamente pela API):

```bash
python3 - <<'PY'
import json
import smtplib
from email.message import EmailMessage
from urllib.parse import urlencode
from urllib.request import urlopen
from uuid import uuid4

marker = f"M01.03 Mailpit {uuid4()}"
message = EmailMessage()
message["From"] = "portal@example.test"
message["To"] = "colaborador@example.test"
message["Subject"] = marker
message.set_content("Mensagem ficticia de validacao local: " + marker)
with smtplib.SMTP("127.0.0.1", 1025, timeout=10) as smtp:
    assert not smtp.send_message(message), "Destinatario recusado"

query = urlencode({"query": f'subject:"{marker}"'})
with urlopen("http://127.0.0.1:8025/api/v1/search?" + query, timeout=10) as response:
    messages = json.load(response)["messages"]
matching = [item for item in messages if item["Subject"] == marker]
assert len(matching) == 1, "Mensagem nao encontrada de forma unica no Mailpit"
with urlopen("http://127.0.0.1:8025/api/v1/message/" + matching[0]["ID"], timeout=10) as response:
    received = json.load(response)
assert marker in received["Text"], "Conteudo recebido divergente"
assert any(item["Address"] == "colaborador@example.test" for item in received["To"])
print("SMTP sem login/TLS aceito; mensagem e conteudo confirmados pela API local.")
print("Assunto ficticio:", marker)
PY
```

O teste confirma destinatário, assunto único e conteúdo recebido e deixa a
mensagem fictícia disponível na interface web e no volume local. Não valida
recuperação do volume após recriação, integração Java ou envio externo. Não há
alterações de aplicação ou tarefas da M01.04 neste incremento.

## Spring Profiles — M01.04

Mailpit foi versionado em `bbd18d5`, encerrando a M01.03. A primeira etapa da
M01.04 organiza somente os profiles do `colaborador-service`:

| Arquivo | Responsabilidade |
|---|---|
| `src/main/resources/application.yml` | Comum a todos os ambientes: nome, pool HikariCP, JPA/Hibernate, Actuator restrito, loopback e Flyway habilitado |
| `src/main/resources/application-dev.yml` | DataSource PostgreSQL local com usuário exclusivo, senha externa obrigatória e Flyway habilitado |
| `src/main/resources/application-staging.yml` | Flyway desabilitado no runtime de homologação |
| `src/main/resources/application-prod.yml` | Flyway desabilitado no runtime de produção |
| `src/test/resources/application-test.yml` | Flyway habilitado no classpath exclusivo dos testes |

Os arquivos específicos complementam `application.yml`; não duplicam as
configurações comuns de JPA/Hibernate ou Actuator. `dev` e `test` registram a
política de migração desses ambientes mesmo coincidindo com a configuração
comum. O profile dev acrescenta a conexão local descrita acima; test continua
recebendo sua conexão exclusivamente por `@ServiceConnection`.

Não há profile ativo padrão definido pelo projeto. Selecione o ambiente
explicitamente com `SPRING_PROFILES_ACTIVE=dev`, `staging` ou `prod`, ou com
`-Dspring-boot.run.profiles=dev` no comando Maven mostrado acima. Sem seleção,
a configuração comum e o comportamento anterior permanecem em vigor.

`ColaboradorServiceApplicationIT` usa `@ActiveProfiles("test")`, mantendo
`@ServiceConnection` e Testcontainers com PostgreSQL 18.7. A conexão desse teste
continua sendo fornecida pelo contêiner descartável, independente do Compose;
o arquivo `application-test.yml` não é empacotado no JAR de produção.

Em staging/prod, as migrações deverão ocorrer por Job antes do rollout, conforme
[operação](docs/09-OPERACAO.md#6-dados-mensageria-e-cache). O runtime mantém
`ddl-auto=validate`. O Job não foi implementado nesta etapa. Apenas o DataSource dev foi definido;
o pool HikariCP usa os parâmetros comuns descritos abaixo. Convenções UUID e
tratamento de erros estão definidos; migrações reais e persistência dos
identificadores serão implementadas com o domínio na M02.
Não há credenciais ou URLs fictícias de staging/prod nos arquivos. A compilação
e o teste integrado continuam sendo executados por `./mvnw -B clean verify`.

### DataSource em staging e produção

Os Spring Profiles foram versionados em `cb0fef4`. Os arquivos de staging/prod
continuam sem URL, usuário ou senha de banco. É obrigatório fornecer externamente
`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e
`SPRING_DATASOURCE_PASSWORD` para cada ambiente, sem fallback para o banco local.
Essa conexão permanece sob auto-configuração do Spring Boot; Flyway continua
desabilitado no runtime, com Hibernate validando o schema existente.

A futura integração AWS seguirá [operação](docs/09-OPERACAO.md): RDS PostgreSQL
privado com TLS e verificação do certificado/hostname, usuário exclusivo por
serviço e credenciais de runtime/migração separadas; Secrets Manager com IAM
mínimo e montagem protegida por Secrets Store CSI/ASCP ou mecanismo aprovado.
Nenhum endpoint AWS, segredo, Job ou recurso de infraestrutura foi criado nesta
etapa. Configuração de acesso e rotação deverá preceder o deploy correspondente.

O teste com profile `test`, Testcontainers e `@ServiceConnection` permanece
independente do Compose e das credenciais locais. A validação dev usa o
PostgreSQL persistente do laboratório; a integração automatizada usa outro
PostgreSQL descartável.

### Pool de conexões HikariCP — M01.04

DataSource dev foi versionado em `0445c30`. O pool continua auto-configurado
pelo Spring Boot, com a dependência e a versão gerenciadas pelo parent existente.
`application.yml` define os seguintes valores comuns; todos os tempos são em
milissegundos:

| Propriedade em `spring.datasource.hikari` | Valor | Finalidade |
|---|---:|---|
| `pool-name` | `colaborador-pool` | Identificar o pool nos logs existentes |
| `maximum-pool-size` | `5` | Limitar o total de conexões ociosas e em uso por instância |
| `minimum-idle` | `2` | Alvo mínimo de conexões ociosas, repostas conforme disponibilidade |
| `connection-timeout` | `3000` | Limitar a espera para obter conexão; não é timeout de consulta SQL |
| `validation-timeout` | `1000` | Limitar a validação de conexão; inferior ao connection-timeout |
| `idle-timeout` | `600000` | Permitir retirar conexões ociosas excedentes ao minimum-idle após cerca de 10 minutos |
| `max-lifetime` | `1800000` | Limitar a vida das conexões a cerca de 30 minutos; conexão em uso é retirada após devolução |

Os valores são uma base inicial por réplica, não capacidade produtiva
comprovada. Com N réplicas, o teto desse serviço é N × 5 conexões, considerando
também réplicas adicionais durante rollout. O orçamento do PostgreSQL deve
incluir outros serviços, Jobs de migração, operação e reserva administrativa.
Ajustar limites e tempos conforme testes de carga, concorrência, latência e
capacidade do banco e da infraestrutura de staging/prod; alinhar max-lifetime
aos limites impostos pelo banco/rede, com margem, e os timeouts ao orçamento
das requisições.

Configuração externa continua podendo sobrescrever cada propriedade. Exemplos
de nomes de variáveis de ambiente Spring Boot, sem alterar o YAML:
`SPRING_DATASOURCE_HIKARI_MAXIMUMPOOLSIZE`,
`SPRING_DATASOURCE_HIKARI_MINIMUMIDLE` e
`SPRING_DATASOURCE_HIKARI_CONNECTIONTIMEOUT`. Também podem ser usados YAML
externo ou propriedades de linha de comando. Não há configuração adicional de
pool nos profiles nem beans personalizados.

`ColaboradorServiceApplicationIT` verifica os sete valores no
`HikariDataSource` real e confirma uma consulta PostgreSQL após fechar/devolver
uma conexão e obter outra. Não exige a mesma conexão física, não usa mocks ou
esperas fixas, nem aguarda idle-timeout/max-lifetime. Preserva ainda o teste de
contexto/JPA/Flyway e a conexão via `@ServiceConnection`/Testcontainers. Execute
`./mvnw -B clean verify` com JDK 21 para validar o conjunto.

### Flyway e Hibernate — M01.04

HikariCP foi concluído e versionado em `0e10e5f`. A configuração comum agora
explicita as responsabilidades da persistência:

- **Flyway:** aplicar a evolução estrutural versionada e conferir a coerência
  das migrações com seu histórico. Dev/test executam no startup; staging/prod
  mantêm Flyway desabilitado no runtime, com migração por Job prevista para a
  etapa correspondente. Nenhum Job foi criado aqui.
- **Hibernate:** mapear o domínio e validar a estrutura existente com
  `ddl-auto=validate`, sem criar ou atualizar o schema automaticamente.
  `open-in-view=false` mantém o contexto de persistência fora da renderização
  web; o acesso aos dados deve ocorrer nos limites apropriados da aplicação.

| Propriedade em `spring.flyway` | Valor | Finalidade |
|---|---|---|
| `locations` | `classpath:db/migration` | Localizar scripts em `src/main/resources/db/migration` |
| `validate-on-migrate` | `true` | Validar coerência das migrações e checksums antes de migrar |
| `clean-disabled` | `true` | Impedir `clean` por esta configuração; não usar exclusão de schema para corrigir falhas |
| `baseline-on-migrate` | `false` | Não adotar automaticamente um schema existente sem histórico durante migrate |

Os scripts SQL reais seguem `V<versao>__<descricao>.sql`: prefixo `V`, versão
única e crescente, dois underscores, descrição e extensão `.sql`. Scripts
aplicados são imutáveis; mudanças posteriores exigem nova migração. O diretório
foi criado na M02.01 com `V1__criar_setores.sql`, aplicada e aprovada em
`0b478b1`. V2 foi aprovada em `1313dd6`; evolução V1→V2 com dados existentes
foi aprovada em `26740ba`, sem alterar as migrations.

O Flyway gerencia automaticamente `flyway_schema_history`, com informações de
versão, descrição, checksum e execução. Esse histórico não deve ser editado
manualmente nem reparado para esconder divergências. `baseline-on-migrate=false`
não proíbe um comando baseline explícito: qualquer adoção excepcional de schema
preexistente exige análise e procedimento autorizado, não um atalho para fazer
o startup passar. As opções da aplicação não controlam ferramentas externas
executadas com outra configuração ou credencial.

O teste integrado verifica as opções efetivas do bean Flyway,
`hibernate.hbm2ddl.auto` no EntityManagerFactory e `open-in-view` nas propriedades
JPA aplicadas, no mesmo contexto com PostgreSQL Testcontainers. O sucesso da
fundação na M01 não comprovava evolução do schema de negócio. A M02.01 acrescenta
testes reais de Setor/Pessoa, V1/V2, concorrência e evolução de schema aprovados
no encerramento em `26740ba`, conforme mentor. Os testes anteriores foram preservados.

### Convenções temporais em UTC — M01.04

Flyway/Hibernate foram consolidados e versionados em `052d04a`. A configuração
comum acrescenta:

```yaml
spring:
  datasource:
    hikari:
      connection-init-sql: "SET TIME ZONE 'UTC'"
  jpa:
    properties:
      hibernate.jdbc.time_zone: UTC
```

O HikariCP executa o SQL ao criar cada conexão física, inicializando a sessão
PostgreSQL em UTC; não é um comando executado a cada empréstimo de conexão.
Hibernate utiliza UTC nas conversões temporais JDBC. Isso não altera globalmente
o fuso da JVM nem a configuração do servidor PostgreSQL; não se usa
`TimeZone.setDefault`.

| Significado | Java | PostgreSQL | APIs e eventos |
|---|---|---|---|
| Instante na linha do tempo | `Instant` | `TIMESTAMP WITH TIME ZONE` (`timestamptz`) | UTC, RFC 3339, por exemplo `2026-12-07T00:30:45.123456Z` |
| Data civil, sem hora/fuso | `LocalDate` | `DATE` | ISO 8601 `YYYY-MM-DD`, sem conversão de fuso |

`timestamptz` representa o instante; não preserva o nome do fuso ou o offset
original de entrada. Sua apresentação textual depende do fuso da sessão.
Conversões para o fuso do usuário ficam na camada de apresentação, sem mudar
o instante transportado nas APIs/eventos. Não converter uma data civil em
instante à meia-noite apenas para armazenamento ou transporte.

Os três novos testes do contexto PostgreSQL real verificam o fuso JDBC efetivo
do SessionFactory Hibernate, o `connection-init-sql` aplicado e `SHOW TIME ZONE`,
e a recuperação do mesmo `Instant` por `SELECT CAST(? AS TIMESTAMP WITH TIME
ZONE)`. O parâmetro usa `OffsetDateTime` com offset -03:00 como adaptação ao
pgJDBC e o resultado volta a `Instant`, sem tabela. O exemplo usa seis casas
fracionárias compatíveis com a precisão de microssegundos do PostgreSQL; não
foi criada política global de arredondamento/truncamento.

Os quatro testes anteriores permanecem. Essa evidência não substitui os testes
de mapeamento de entidades e migrações reais na M02, nem implementa serialização
de endpoints/eventos ainda inexistentes. Execute `./mvnw -B clean verify` com
JDK 21 para validar os sete testes integrados.

### Estratégia de UUID — M01.04

Conforme [arquitetura §6.3](docs/03-ARQUITETURA.md#63-identificadores-uuid),
identificadores internos usam `java.util.UUID` e tipo nativo UUID no PostgreSQL.
A estratégia inicial é v4: entidades com ID próprio usarão `@Id` e
`@GeneratedValue(strategy = GenerationType.UUID)`, com o padrão aleatório do
Hibernate adotado; eventos/operações independentes usarão `UUID.randomUUID()`,
sem regeneração em retentativas. IDs recebidos de outros serviços são preservados.

IDs são imutáveis, com integridade garantida também por constraints no banco;
JSON usa strings canônicas minúsculas com hífens (`8-4-4-4-12`). UUID não substitui
autorização nem unicidade de CPF, matrícula e e-mail. Esta entrega é documental:
mapeamento JPA, geração e persistência serão implementados e testados na M02
com entidades reais, sem geradores ou abstrações antecipados.

### Tratamento global de exceções — M01.04

Implementação inicial em `54b33c2`; simplificação versionada e revisada em `7216f02`. O
[GlobalExceptionHandler](colaborador-service/src/main/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandler.java)
usa `@RestControllerAdvice`, `ResponseEntityExceptionHandler`, `@ExceptionHandler`
e `ProblemDetail` nativo. A classe apenas converte exceções MVC em respostas
seguras, preservando status e headers como Allow, Accept e Retry-After.

O handler explicita type (`about:blank`) para garantir sua serialização.
O Spring Framework 7.0.11 preenche title (descrição HTTP
padrão, por exemplo `Bad Request`), status e instance (caminho sem query string).
O handler acrescenta `codigo` conforme o [contrato §2](docs/05-CONTRATOS.md#2-erros-e-códigos-http)
e detail público fixo: “Revise os campos informados.” para 400 e
“Não foi possível processar a requisição.” para os demais erros.
Não copia mensagens internas, SQL, valores rejeitados ou mensagens de constraints.

Validação de corpo/parâmetros, JSON malformado, tipos incompatíveis e parâmetros
ausentes continuam em 400; rotas desconhecidas em 404, método em 405, negociação
em 406 e mídia em 415. Exceções inesperadas usam 500 ERRO_INTERNO; outros erros
HTTP do framework preservam seu status, inclusive validação de retorno como 500.
O detalhamento individual `erros` foi adiado até existirem DTOs reais; não há
classificação antecipada de constraints nem FieldErrorResponse.

A negociação e a construção HTTP ficam inteiramente com o Spring MVC. Seu
fallback nativo para ProblemDetail pode retornar `application/problem+json`
mesmo com Accept text/plain ou exclusão explícita por q=0 acompanhada de wildcard;
a antiga supressão manual do corpo foi removida. Respostas já comprometidas
são preservadas pelo advice, sem acionar o WARN herdado que copiava a exceção. URNs e títulos personalizados
anteriores foram substituídos pelos valores nativos; consumidores devem usar
`codigo` e status, sem depender do texto de title.

Os [testes MVC](colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/GlobalExceptionHandlerTest.java)
continuam cobrindo os 18 cenários com fixtures somente em teste, inclusive
sanitização, headers e negociação nativa. Os sete testes integrados existentes
permanecem preservados. Executar `./mvnw -B clean verify` com JDK 21.

Erros individuais de DTOs, Security/OAuth2, exceções de domínio e conflitos
de persistência dependem de etapas próprias.
Não há endpoints demonstrativos em produção ou correlação inventada.

### Logs correlacionáveis — M01.04

O starter oficial `spring-boot-starter-opentelemetry`, gerenciado pelo Boot 4.1.3,
ativa Micrometer Tracing/OpenTelemetry e a instrumentação HTTP nativa. SLF4J e
Logback existentes continuam responsáveis pelos logs, sem filtros de correlação,
geradores de IDs, XML ou wrappers próprios.

Em [application.yml](colaborador-service/src/main/resources/application.yml):

- `logging.structured.format.console: ecs`: JSON ECS nativo, com `@timestamp`
  em UTC (`Z`), serviço, nível e logger. O MDC acrescenta `traceId` e `spanId`
  automaticamente enquanto há contexto; logs de startup podem não ter esses IDs.
- `management.tracing.propagation.type: w3c`: consumo e propagação W3C Trace Context.
- `management.tracing.export.otlp.enabled: false`,
  `management.otlp.metrics.export.enabled: false` e
  `management.logging.export.otlp.enabled: false`: sem exportação externa dos
  três sinais. Não desabilitar o SDK, tracing ou `management.tracing.export.enabled`,
  pois essa última opção também controla a propagação nesta versão.

Não foi alterado o sampling padrão (10%): amostragem não impede geração de IDs
para correlação. As propriedades podem ser sobrescritas externamente; exportação
futura exige configuração e autorização próprias, sem endpoints fictícios agora.

O handler inclui `traceId` no ProblemDetail apenas quando `Tracer.currentSpan()`
existe. Erros 5xx geram ERROR com mensagem fixa e `codigo`; respostas já
comprometidas geram WARN com código exclusivamente de log `RESPOSTA_COMPROMETIDA`,
sem alterar status, headers ou corpo. Não são registrados Throwable, mensagem
bruta, query string, headers, corpo ou dados pessoais. Não há stack trace nesse
log: diagnóstico usa código e correlação, com aprofundamento seguro futuro.
O código de log não acrescenta um código HTTP de negócio ao contrato.

[CorrelatedLoggingIT](colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/exception/CorrelatedLoggingIT.java)
usa HTTP real em porta aleatória, tracer real, PostgreSQL Testcontainers e ECS
capturado do console. Verifica geração/correlação dos IDs, continuidade W3C,
isolamento em uma mesma thread reutilizada, timestamps UTC e ausência de dados
fictícios sensíveis, inclusive após resposta comprometida. Fixtures são somente
de teste. `@AutoConfigureTracing` habilita o suporte oficial de teste mantendo
as três opções OTLP desabilitadas. Os 18 testes MVC continuam verificando também
a ausência de traceId quando não há contexto; os sete testes anteriores foram preservados.

Versões: Micrometer Tracing/bridge OTel 1.7.3, OpenTelemetry SDK inicialmente
1.62.0 e atualizado para 1.67.0 na remediação descrita adiante,
SLF4J 2.0.20 e Logback 1.5.38. A única dependência adicional de teste é o módulo
oficial `spring-boot-micrometer-tracing-test` 4.1.3.
Referências oficiais: [tracing](https://docs.spring.io/spring-boot/4.1/reference/actuator/tracing.html),
[logging ECS](https://docs.spring.io/spring-boot/4.1/reference/features/logging.html#features.logging.structured.ecs)
e [propriedades](https://docs.spring.io/spring-boot/4.1/appendix/application-properties/index.html).
Collector, armazenamento/visualização, exportação OTLP e integração Kafka permanecem futuros.
A garantia de sanitização cobre os fluxos testados e os logs deste advice, não
uma filtragem universal das mensagens de todas as bibliotecas ou configurações DEBUG/TRACE.

### Restrição dos endpoints Actuator — M01.04

Logs correlacionáveis versionados em `eb98075`, com revisão confirmada pelo usuário.
A última etapa acrescenta somente `management.endpoints.web.discovery.enabled: false`
ao [application.yml](colaborador-service/src/main/resources/application.yml),
desabilitando a descoberta `/actuator`. Permanecem exposição HTTP limitada a
`health`, exclusão JMX `*` e `show-details`/`show-components` em `never`.

Por decisão confirmada pelo usuário, preserva-se o comportamento nativo do
Boot 4.1.3: probes habilitadas por padrão. O health saudável contém somente
`status: UP` e `groups` com `liveness` e `readiness`, sem depender da ordem.
As rotas `/actuator/health/liveness` e `/actuator/health/readiness` retornam
200 com exclusivamente `{"status":"UP"}` quando a aplicação está saudável.
Não foram adicionadas propriedades ou personalizações de probes; sua evolução
operacional permanece para a M09.

O [ColaboradorServiceApplicationIT](colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/ColaboradorServiceApplicationIT.java)
usa `@AutoConfigureMockMvc` no contexto existente com PostgreSQL Testcontainers.
O teste principal combina comparação JSON sem ordem dos grupos com exigência
de exatamente duas propriedades, impedindo details, components ou outros campos
internos. As probes usam comparação JSON estrita. Também verifica 404 nas rotas
`/actuator`, `/actuator/env`, `/actuator/beans`, `/actuator/loggers`,
`/actuator/metrics`, `/actuator/mappings` e `/actuator/info`, e a exclusão JMX
efetiva. Todos os testes anteriores foram preservados.

A M01.04 reúne profiles, DataSource/pool, salvaguardas Flyway/Hibernate, UTC,
estratégia documental UUID, tratamento MVC, logs correlacionáveis e Actuator
restrito. Migrações SQL reais e mapeamento UUID com entidades reais serão
implementados e testados na M02; não há migrações artificiais.
Validação final aprovada com JDK 21: 18 testes MVC e 14 integrados, sem falhas,
erros ou ignorados. M01.04 concluída e revisada em `a7d4414`.

A restrição de exposição não implementa autenticação ou isolamento de rede.
Spring Security, Prometheus, personalização de probes e Kubernetes não foram
iniciados. A M01.05 começa somente com o Dockerfile descrito abaixo.
Commit e push dependem de revisão e execução pelo usuário.

### Dockerfile multi-stage — início da M01.05

O [Dockerfile](colaborador-service/Dockerfile) possui dois stages: `build` usa
JDK 21 e o Maven Wrapper 3.9.12 existente; `runtime` contém a base JRE 21 e
somente o JAR executável da aplicação. Ambas as bases são oficiais Eclipse
Temurin, Ubuntu Noble (24.04), fixadas por tag e digest de índice OCI:

| Stage | Tag Eclipse Temurin | Digest multi-arquitetura |
|---|---|---|
| build | `21.0.13.1_2-jdk-noble` | `sha256:43151467884a80872f6b3683c08969a8d07188ce3d0c357da52bb7e931c350c1` |
| runtime | `21.0.13.1_2-jre-noble` | `sha256:d8c4be3c3bfbb003cf84ce7ad32dd73533cee8f21bd8a0a1f9a38eaddcdfd443` |

Tags e manifestos foram verificados em 08/12/2026 no registry e na
[documentação oficial](https://github.com/docker-library/docs/blob/master/eclipse-temurin/README.md).
Os índices incluem linux/amd64 e linux/arm64/v8; somente AMD64 é alvo da validação
local. Não há `--platform` fixo no Dockerfile. Atualizações de segurança exigem
revisar tags/digests e repetir as validações; não se usa latest.

Wrapper/POM são copiados antes dos fontes; `dependency:go-offline` prepara a
camada reutilizável de dependências. Alterar somente os fontes preserva essa
camada. `package -DskipTests` empacota, sem executar os testes: o gate separado
é `./mvnw -B clean verify` com JDK 21 e Docker/Testcontainers. Não é necessário
instalar Maven no host para construir a imagem, nem copiar target local.

O runtime usa usuário/grupo `app` (UID/GID 10001), JAR pertencente a root, porta
8080 e ENTRYPOINT exec `java -jar /app/app.jar`, permitindo entrega de SIGTERM
ao processo Java. Não inclui workspace, Wrapper, cache Maven ou JDK do stage de
build. Não há profile, banco, credencial, bind ou parâmetros JVM fixados na imagem.
O [.dockerignore](colaborador-service/.dockerignore) exclui artefatos locais,
IDE, temporários, .env, settings/credenciais e chaves; preserva fontes, POM e Wrapper.
O contexto correto é `colaborador-service/`, não a raiz do monorepo.

Na raiz do repositório, com PostgreSQL existente e saudável:

```bash
docker build --progress=plain -t portal-colaborador/colaborador-service:m0105-local ./colaborador-service
read -rsp 'Senha local de colaborador_user: ' SPRING_DATASOURCE_PASSWORD
export SPRING_DATASOURCE_PASSWORD
docker run -d --name colaborador-service-local \
  --network portal-colaborador_default \
  -p 127.0.0.1:18080:8080 \
  -e SERVER_ADDRESS=0.0.0.0 \
  -e SPRING_PROFILES_ACTIVE=dev \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/colaborador_db \
  -e SPRING_DATASOURCE_USERNAME=colaborador_user \
  -e SPRING_DATASOURCE_PASSWORD \
  portal-colaborador/colaborador-service:m0105-local
unset SPRING_DATASOURCE_PASSWORD
curl --fail http://127.0.0.1:18080/actuator/health
docker exec colaborador-service-local id
docker stop --time 30 colaborador-service-local
docker rm colaborador-service-local
```

Aguardar o startup antes do curl. A senha é fornecida externamente pelo ambiente,
sem valor nos argumentos; fica nos metadados do contêiner e é acessível a quem
administra Docker, portanto não imprimir `docker inspect` completo do contêiner.
Não usar credenciais de produção neste laboratório. Não é necessário recriar
PostgreSQL, alterar Compose, remover volumes ou criar banco para este teste.

`SERVER_ADDRESS=0.0.0.0` é informado externamente para alcançar o processo pela
rede do contêiner; a publicação do host continua apenas em loopback. Execução
local fora de Docker mantém o default 127.0.0.1. EXPOSE documenta a porta, não
publica acesso. SIGTERM utiliza o encerramento gracioso nativo do Spring Boot;
a confirmação deve combinar logs de conclusão e ausência de término forçado.

Validação de 08/12/2026 aprovada: Maven verify com 32 testes; build Docker real
(também repetido com o .dockerignore final e camadas em cache); execução
linux/amd64, Java 21.0.13.1, UID/GID 10001 e PID 1 não root. Imagem final:
159812714 bytes informados por docker image inspect (aproximadamente 152,41 MiB).
Health retornou 200/UP em `127.0.0.1:32768` (porta aleatória da validação).
Encerramento gracioso confirmado em logs, exit 143 após SIGTERM e sem OOM;
o contêiner de validação foi removido e o PostgreSQL preservado.

Inspeções de metadados/histórico, filesystem final e conteúdo do JAR não
identificaram a senha local utilizada; ausência de javac, Maven, Gradle, gcc,
make, workspace e cache Maven confirmada. Isso não representa análise de
vulnerabilidades ou garantia sobre segredos futuros: manter .dockerignore e
nunca fornecer credenciais ao build. ARM64 não foi construído nem executado;
a portabilidade das bases foi verificada apenas nos manifestos.
Evidências detalhadas em [08-PROGRESSO.md](docs/08-PROGRESSO.md).
Dockerfile versionado em `e9bf1d1` e validado novamente no CI final. JaCoCo, CI
e scanners foram incorporados nos incrementos seguintes da M01.05, concluída.
Kubernetes, registry remoto e deploy permanecem fora desta entrega.

### JaCoCo — cobertura combinada na M01.05

O [pom.xml](colaborador-service/pom.xml) adiciona `jacoco-maven-plugin` 0.8.16,
release estável verificada nas [fontes oficiais](https://github.com/jacoco/jacoco/releases/tag/v0.8.16).
O parent/BOM do Spring Boot 4.1.3 e o POM efetivo não gerenciam sua versão;
ela foi fixada explicitamente, sem substituir versões gerenciadas de outros plugins.
Compatibilidade com Java 21 e Maven Wrapper 3.9.12 confirmada pelo build real.

`prepare-agent` executa em initialize e prepara `argLine`; Surefire e Failsafe
já consomem essa propriedade e mantêm seus forks padrão (forkCount=1,
reuseForks=true). Não foi necessário sobrescrever configurações desses plugins.
Ambos acrescentam dados ao arquivo padrão `target/jacoco.exec` com append=true.
`report` roda em verify, após os testes integrados, e gera somente HTML e XML.
Não há merge separado, instrumentação offline, exclusões ou percentuais mínimos.
Se forem introduzidos argumentos JVM diretamente nos plugins, preservar a
expansão tardia `@{argLine}` para não perder o agente. Mudanças futuras no modelo
de forks/paralelismo exigem revisar a estratégia de coleta.

Em `colaborador-service/`, executar `./mvnw -B clean verify` com JDK 21 e Docker.
`clean` elimina dados antigos para que o append combine somente a execução atual.
O empacotamento Docker com skipTests continua sem representar execução de testes.

| Artefato | Caminho dentro de colaborador-service/ |
|---|---|
| Dados combinados | `target/jacoco.exec` |
| Relatório navegável | `target/site/jacoco/index.html` |
| Relatório XML | `target/site/jacoco/jacoco.xml` |
| Sessões/classes instrumentadas | `target/site/jacoco/jacoco-sessions.html` |

Resultado de 08/12/2026: **32 testes aprovados** (18 Surefire e 14 Failsafe),
sem falhas, erros ou ignorados. Cobertura combinada das duas classes de produção:

| Métrica | Cobertos / total | Percentual |
|---|---|---|
| Linhas | 32 / 35 | 91,43% |
| Branches | 21 / 24 | 87,50% |

As duas sessões de JVM e as classes de teste de ambas as suítes constam nos
dados de execução/relatório. No handler, seis probes cobertas são exclusivas
do Surefire e três do Failsafe, confirmando contribuição real de ambos ao mesmo
arquivo, sem nova execução de testes. Probes não equivalem a linhas ou testes.

Os percentuais são baseline do código inicial, não cobertura de regras de negócio,
aceite funcional ou gate Sonar. Não há código de negócio ainda: os mínimos locais
serão aplicados no incremento pertinente, conforme [06-TESTES.md §12.1](docs/06-TESTES.md#121-cobertura).
Classes não foram excluídas nem foram criados testes para elevar percentuais.
Relatórios em target são locais/ignorados pelo Git; um verify interrompido por
falha não garante geração de relatório atualizado. GitHub Actions, Trivy e
SonarQube foram incorporados posteriormente e aprovados no CI final da M01.05.

### CI inicial — GitHub Actions na M01.05

O [workflow](.github/workflows/colaborador-ci.yml) **Colaborador Service CI**
executa em push à main, pull_request com destino main e workflow_dispatch.
Há um único job estável, `build-and-test` (**Build and Test**), no runner hospedado
`ubuntu-24.04`, com timeout de 40 minutos. A permissão global é `contents: read`;
o job também possui `id-token: write` para OIDC, com as restrições descritas adiante.
Checkout não persiste credenciais. As Actions oficiais foram conferidas e
fixadas por SHA completo, com comentários das versões:

| Action | Versão | SHA |
|---|---|---|
| actions/checkout | 7.0.1 | `3d3c42e5aac5ba805825da76410c181273ba90b1` |
| actions/setup-java | 6.3.0 | `d1374f8ac74474200d16ef8ecee22c7ae7a51880` |
| actions/upload-artifact | 7.0.2 | `cf430e030ddbb5b0abf93d22962f4752f3646cd9` |

Setup Java configura Temurin 21; o cache Maven é gerenciado explicitamente por
`actions/cache`, conforme a seção de cache abaixo. O job usa o Wrapper existente e executa
`./mvnw -B clean verify` dentro do serviço. Surefire/Failsafe continuam reais;
Testcontainers usa Docker disponível no runner, sem Compose ou services.
Não há matrizes, filtros de caminhos, secrets de cloud ou configurações remotas
alteradas pelo workflow.

Após build bem-sucedido, uma etapa exige a presença de XMLs Surefire/Failsafe
e arquivos HTML/XML JaCoCo não vazios. O artifact `colaborador-service-reports`, retido por 14 dias, contém
somente target/surefire-reports, target/failsafe-reports e target/site/jacoco.
Upload executa com always(), inclusive em falha; preserva os relatórios disponíveis
sem alterar a falha do Maven. Se o build interromper verify, JaCoCo pode não ser
gerado; ausência de todos os arquivos gera aviso no upload, mas a etapa de
checagem impede aprovação de build bem-sucedido sem relatórios obrigatórios.
Não são enviados .env, fontes, workspace completo ou cache Maven. Arquivos
ocultos são ignorados pelo comportamento padrão da Action; manter dados sensíveis
fora dos testes/relatórios e não introduzir secrets neste CI de PR.

Validação local: actionlint 1.7.12 oficial, com SHA-256 do asset conferido,
aprovou sintaxe/semântica; shell bash da checagem validado com os relatórios locais
existentes e com XML JaCoCo ausente em fixture temporária. ShellCheck não estava
instalado e sua análise adicional não foi executada. Ferramenta ficou em /tmp,
sem dependência permanente. Não houve nova execução de testes Maven: aproveitadas
as evidências dos 32 testes aprovados e cobertura combinada em `7f63a78`, cuja
revisão remota foi confirmada pelo usuário.

**CI inicial aprovado**, conforme confirmação do usuário, no [run 48180917490](https://github.com/chmoreira12/portal-colaborador/actions/runs/48180917490),
commit `bd6ad3c`: 32 testes aprovados, relatórios verificados e artifact
`16227640428` publicado com retenção de 14 dias. A integração Trivy foi posteriormente aprovada no run 48204479031, conforme
confirmação do mentor registrada abaixo. Para cada nova execução,
conferir na aba Actions o job, os 32 testes, os relatórios obrigatórios e o
artifact baixável. Não foi alterada proteção de branch nem configurado check
obrigatório remotamente neste incremento inicial. M01.05 foi posteriormente concluída em f92b864. As integrações Trivy e SonarQube são descritas
abaixo; CD, publicação de imagens e deploy não integram esta entrega.

### Trivy — gates de segurança na M01.05

O mesmo job **Build and Test** passa a instalar o binário oficial Trivy **0.77.0**,
com versão e SHA-256 fixos antes da extração. Não usa latest, Action adicional
ou script remoto executado. [Release oficial](https://github.com/aquasecurity/trivy/releases/tag/v0.77.0);
asset Linux-64bit com SHA-256
`c9504e6ff8184b91e8e7266c84ad8538f76347f1e5488e07cb083855883cd9a6`.

O workflow constrói localmente `colaborador-service:ci` pelo Dockerfile existente
e aplica quatro gates, todos com HIGH/CRITICAL e exit-code=1:

- Filesystem versionado do monorepo: dependências com vuln; configurações e
  arquivos suportados com misconfig/secret, incluindo POM e Dockerfile.
- Imagem: vuln para pacotes OS e bibliotecas Java empacotadas; secret separado.

`git archive HEAD` prepara o alvo filesystem em diretório temporário, evitando
.git, target, .env reais e caches não versionados. As bases de vulnerabilidades
e de análise Java são baixadas antes dos scans em cache temporário novo; não
há skip de atualização, ignore-unfixed, supressões ou exclusões de vulnerabilidades.
Na etapa Trivy, o timeout do job foi mantido em 30 minutos após revisão dos downloads/build
iniciais (a base Java baixada anteriormente tinha cerca de 966 MiB). Trivy
usa timeout de 15 minutos, scans sequenciais com --parallel 1 e TMPDIR/cache
em diretórios de disco do runner, fora do alvo analisado.
Cada scan registra falha; o passo só retorna sucesso se todos aprovarem, sem
continue-on-error. Erros de download ou execução também reprovam o gate.

O artifact adicional `colaborador-service-security`, retido por 14 dias, contém
apenas relatórios de vulnerabilidades em tabela e saídas de misconfig/secret
com identificador/severidade, sem Match, Code, trechos de fonte ou valores de
credenciais. O upload anterior dos relatórios de testes/cobertura foi preservado;
ambos usam always() para guardar saídas disponíveis mesmo em falha. Bases,
JSONs brutos de segredos, .env e caches não são artifacts.

**Histórico da validação local do Trivy (antes da aprovação remota).**

**Validação pesada exclusivamente no GitHub.** Por decisão do usuário após
travamentos/OOM, não baixar bases, reconstruir imagens, executar Maven ou novos
scans Trivy neste notebook. Localmente validar apenas a configuração de forma
estática. O runner executará os gates completos após revisão, commit e push
realizados pelo usuário; não há aprovação dos scans pendentes.

Na sessão anterior houve OOM global com encerramento do IntelliJ, OOM nos
processos de hash durante a tentativa de realocação e posterior reinicialização
forçada. O cache de aproximadamente 3,4 GiB estava em /tmp (tmpfs): a transferência
para disco não foi concluída e o reboot perdeu as bases, a cópia temporária e os
relatórios brutos. Binário, arquivo de instalação e auditoria parcial em target
não constituem um cache íntegro. A causa exata do último travamento não foi
confirmada pelo log do kernel.

Evidência reportada da sessão anterior: scan da imagem retornou zero
vulnerabilidades HIGH/CRITICAL para OS e Java. O JSON bruto foi perdido; não
se trata de resultado reproduzido agora nem de aprovação geral. Filesystem
permaneceu inconclusivo por HTTP 429 do Maven Central; scans de segredo/configuração
também não têm aprovação válida. O template foi corrigido de .Results para o
range da lista raiz, compatível com a estrutura observada no Trivy 0.77.0;
a execução efetiva dessa correção ficará para o runner.

Resolução de dependências permanece online. O verify anterior aos scans preenche
o cache Maven do runner; se ainda ocorrer 429, respeitar Retry-After e considerar
a execução falha, sem loops de retry agressivos ou aprovação por modo offline.
Falhas de resolução/download não são suprimidas. A sanitização limita o template
a ID/RuleID e severidade, sem Match/Code, valores ou trechos sensíveis.

Validação estática desta revisão: actionlint 1.7.12 oficial com checksum conferido,
sintaxe bash dos passos e git diff --check aprovados. Nenhum teste ou build
repetido. As evidências dos 32 testes e do CI inicial em bd6ad3c permanecem;
resultados completos da integração Trivy dependem da nova execução no GitHub.
Correções de dependências, Dockerfile ou infraestrutura continuam exigindo
uma decisão própria do mentor. Detalhes em [08-PROGRESSO.md](docs/08-PROGRESSO.md).

### SonarQube Cloud — análise estática e Quality Gate na M01.05

**Trivy aprovado remotamente, conforme confirmação do mentor:** commit
`4838bf1` (`ci: integrate Trivy security scanning`),
[run 48204479031](https://github.com/chmoreira12/portal-colaborador/actions/runs/48204479031),
na segunda tentativa, sem alterações no código e sem bloqueios HIGH/CRITICAL.
Essa confirmação supera as pendências históricas locais acima; não representa
nova execução de scans no notebook.

O mesmo job **Build and Test** autentica e analisa no SonarQube Cloud depois
dos gates Trivy e antes dos uploads com `always()`. O checkout mantém
`persist-credentials: false` e usa `fetch-depth: 0` para o histórico SCM.
O projeto foi importado, com análise automática desativada e plano Free,
conforme o mentor. A [autenticação OIDC está disponível no Free](https://www.sonarsource.com/products/sonarqube/cloud/whats-new/),
sem contratação ou token permanente. É necessário habilitar **Secretless analysis
for GitHub Actions** na organização e manter o projeto vinculado ao repositório;
a configuração remota não foi alterada nesta entrega.

A [SonarQube Auth Action v1.2](https://github.com/SonarSource/sonarqube-auth-action/tree/v1.2),
SHA `b372e2c2930aadfcc4f4399446da1e12772709ad`, usa Node 24, compatível com o runner
existente. `id-token: write` fica no job, menor escopo suportado pelo GitHub,
preservando `contents: read`. `export-env: false` limita o token temporário
(mascarado, por projeto, válido por 30 minutos) ao ambiente da análise seguinte;
`organization` e `project-key` vêm dos outputs, sem chaves fixadas no workflow.
PRs de forks não autenticam nem analisam: o GitHub não concede a permissão OIDC
de escrita nesses eventos, e código não confiável não recebe a credencial Sonar.
Os demais gates continuam ativos. Para respeitar o plano Free, a análise é
executada na main e em PRs internos destinados à main; dispatch em outras
branches executa os demais gates, sem Sonar. Não há `pull_request_target`.

O [SonarScanner for Maven](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/scanners/sonarscanner-for-maven)
é fixado em **5.8.0.7211**: seu descritor oficial exige Maven 3.6.3/Java 11 como
mínimos e é compatível com Wrapper 3.9.12/Temurin 21. A versão estável 5.9.0.7382
exige Maven 3.10.0 em seu descritor publicado, portanto não foi adotada.
Executa-se somente `org.sonarsource.scanner.maven:sonar-maven-plugin:5.8.0.7211:sonar`,
reutilizando compilação, testes e `target/site/jacoco/jacoco.xml` combinados do
`clean verify`, sem mudanças no POM. `sonar.qualitygate.wait=true` e timeout de
600 segundos fazem reprovação/erro falhar o pipeline. O job permite 40 minutos,
acrescentando margem à etapa Trivy anterior e à espera do gate; o run final
foi aprovado dentro desse limite, sem medição adicional local de duração.

Mantém-se **Sonar way**, sem exclusões, supressões ou relaxamento de critérios.
Aplicabilidade de cobertura/código novo segue [06-TESTES §12.1/12.2](docs/06-TESTES.md);
o baseline JaCoCo anterior (91,43% linhas, 87,50% branches) não comprova aprovação
do gate nem cobertura de regras de negócio ainda não implementadas.

**Achado público com correção local, aguardando reanálise remota:** a API pública do Sonar
informa a vulnerabilidade aberta `githubactions:S6506`, severidade **MAJOR**,
no workflow `.github/workflows/colaborador-ci.yml`, linha 49 da análise inicial:
“HTTPS should be enforced on HTTP clients following redirects”. Refere-se ao
cliente HTTP da instalação Trivy. [Consultar achado](https://sonarcloud.io/project/issues?id=chmoreira12_portal-colaborador&issues=AaJaz72xMqMWYcCKvrO9&open=AaJaz72xMqMWYcCKvrO9).
A causa foi confirmada no commit `4838bf1`: `curl --location` seguia
redirecionamentos sem restringir protocolos. Conforme a [descrição oficial
S6506 sobre downgrade para texto claro](https://community.sonarsource.com/t/7-additional-new-rules-to-clean-your-dockerfiles/88412)
e o [manual do curl](https://curl.se/docs/manpage.html#--proto-redir), o comando
agora usa `--proto '=https' --proto-redir '=https'`, permitindo exclusivamente
HTTPS na transferência e nos redirecionamentos. URL, Trivy 0.77.0, SHA-256 e
demais opções permanecem iguais. Não há supressão nem classificação como falso
positivo; a resolução definitiva ainda depende da próxima análise remota.

Revisão OIDC: a permissão no job é compartilhada pelos seus passos, não apenas
pela Auth Action. Esse é o menor escopo disponível mantendo o job único;
`id-token: write` permite solicitar identidade OIDC, sem conceder escrita no
repositório. A condição exclui PRs de forks, além da restrição nativa documentada
pela [Auth Action](https://github.com/SonarSource/sonarqube-auth-action/tree/v1.2#security).
O token Sonar permanece restrito ao ambiente da análise (`export-env: false`);
os outros gates e uploads continuam preservados. A configuração pressupõe que
PRs internos sejam de contribuidores confiáveis; não foi ampliado o modelo de
confiança nem introduzido `pull_request_target`.

Validação local exclusivamente estática: actionlint 1.7.12, `bash -n` dos passos
e `git diff --check`. Não executados Maven, Docker, Trivy ou análise Sonar local.
Autenticação real, análise, importação JaCoCo e Quality Gate foram posteriormente
aprovados; o fechamento final em f92b864 está consolidado abaixo. As limitações
de escopo desta implementação inicial foram resolvidas pelo agregador de análise.

### Histórico da remediação — glibc da imagem Noble (09/12/2026)

No commit `8dea57a`, o [run 48354197574](https://github.com/chmoreira12/portal-colaborador/actions/runs/48354197574)
reprovou no Trivy por **CVE-2026-136270 (HIGH)** em `libc-bin`, `libc6` e
`locales`: instalada `2.39-0ubuntu8.12`, corrigida `2.39-0ubuntu8.13`.
O [aviso Ubuntu USN-9730-1](https://ubuntu.com/security/notices/USN-9730-1)
confirma a correção para Noble e o risco de elevação local de privilégios.
Conforme diagnóstico confirmado pelo mentor: 32 testes e build Docker aprovados,
bases atualizadas, POM/JAR sem vulnerabilidades bloqueantes, scans de segredos
e configurações sem achados. OIDC, Sonar e Quality Gate não executaram devido
ao bloqueio Trivy; isso não comprova falha nem aprovação dessas etapas.

Consulta estática ao Docker Hub em 09/12: as tags versionadas JDK/JRE acima e
os aliases `21-jdk-noble`/`21-jre-noble` ainda resolvem para os mesmos digests.
Os índices incluem AMD64 e ARM64, cujas imagens foram publicadas em 02/12,
antes do aviso de 08/12. Não foi identificada base corrigida nas referências
oficiais consultadas; nenhum digest foi substituído sem evidência de correção.
Java 21, Noble, digests, usuário não root e demais configurações estão preservados.
A consulta de metadados não equivale a execução em ARM64 nem a scan.

**Remediação pontual implementada e aprovada remotamente nos dois stages:** cada stage identifica os pacotes efetivamente instalados provenientes
do pacote-fonte `glibc`, abrangendo `libc-bin`, `libc6` e `locales` quando presentes,
além de dependências relacionadas já instaladas, como `libc6-dev`/`libc-dev-bin`.
O APT atualiza essa família com `--only-upgrade --no-install-recommends --no-remove`,
sem upgrade geral, repositórios adicionais ou instalação explícita de pacotes
ausentes. A resolução normal das dependências e a verificação de integridade do
APT permanecem ativas; conflitos ou remoções necessárias fazem o build falhar.

`apt-get update --error-on=any`, atualização e remoção de `/var/lib/apt/lists/*`
ficam na mesma instrução RUN por stage. `set -eu` e a comparação nativa
`dpkg --compare-versions` exigem versão **igual ou superior a 2.39-0ubuntu8.13**
para todos os pacotes selecionados; seleção vazia, erro de índice/instalação ou
versão inferior reprovam a construção. Não foi executado APT localmente.

Essa atualização complementar é uma medida de remediação removível quando
bases oficiais corrigidas estiverem disponíveis e seus novos digests forem
adotados e validados. Embora as bases continuem fixadas por digest, os pacotes
APT vêm dos repositórios oficiais correntes: reconstruções sem cache em datas
diferentes podem resolver versões posteriores e produzir imagens distintas.
O cache Docker pode reutilizar a camada APT já construída; não se presume nova
consulta de segurança em todo build. A versão mínima é imposta, sem alegar
reprodutibilidade bit a bit nem aprovação de futuros achados. Revisar os digests
e executar os gates no runner continua necessário.

Validação local somente estática: sintaxe dos RUNs com `sh -n`, revisão da
preservação das instruções anteriores e `git diff --check`. Nenhum build, teste
Maven ou scan local nessa revisão. A execução remota confirmou a remediação
e os gates; M01.05 concluída conforme fechamento final abaixo.

### PostgreSQL JDBC — remediação pontual (M01.05)

**Revisão remota confirmada pelo mentor:** commit `8fe34e0`,
[run 48372513981](https://github.com/chmoreira12/portal-colaborador/actions/runs/48372513981):
32 testes aprovados, remediação glibc aprovada nos dois stages, Trivy aprovado,
autenticação OIDC aprovada, importação JaCoCo confirmada e Quality Gate **PASSED**.
Dashboard reportado: segurança, confiabilidade e manutenibilidade **A**,
cobertura **89,8%**, duplicação **0%**, **13 riscos de dependências**, classificação
**C**. Essa evidência reportada supera as pendências históricas de execução
acima para aquele commit; não constitui aprovação da alteração JDBC atual.

O [pom.xml](colaborador-service/pom.xml) sobrescreve somente
`postgresql.version=42.7.15`, preservando o parent/BOM Spring Boot 4.1.3,
a dependência sem versão própria e seu escopo `runtime`.
A [release oficial 42.7.15](https://jdbc.postgresql.org/changelogs/2026-11-23-42.7.15-release/)
corrige os oito CVEs PostgreSQL identificados, CVE-2026-134841 a
CVE-2026-134848. Essa versão estável na mesma linha é compatível, segundo os
requisitos publicados do driver, com Java 21 e PostgreSQL 18; a validação
integrada foi aprovada no run `48437167690` e preservada no run final,
conforme confirmação do mentor.

A sobrescrita é complementar: removê-la quando o BOM do Spring Boot adotado
incorporar 42.7.15 ou versão estável posterior corrigida, conferindo a versão
efetiva antes de removê-la. Não foram adicionados novos BOMs, dependências ou
versões diretamente na declaração JDBC.

Validação local leve com JDK 21: `./mvnw -B --no-transfer-progress
org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom
-Doutput=/tmp/portal-jdbc-effective-pom.xml` retornou sucesso; POM efetivo confirma
42.7.15 tanto no gerenciamento quanto na dependência `runtime`.
Não houve execução de testes, build Docker ou scan local; gerar POM
efetivo não comprova download do JAR nem aprovação funcional/segurança no CI.
`git diff --check` aprovado.

**Demais riscos:** OpenTelemetry foi posteriormente alinhado em 1.67.0 e
aprovado em b400ae6, reduzindo riscos de 5 para 4; JAXB
4.0.9 aguarda release corrigida confirmada e não tem entrada XML não confiável
identificada no código atual; Logback 1.5.38 requer avaliação conjunta Classic/Core
(correção em 1.6.5), sem o appender vulnerável configurado atualmente;
HdrHistogram 2.2.2 permanece com CVE disputado e sem release corrigida confirmada;
Commons Codec 1.21.0 chega por testes/Testcontainers, sem uso identificado do
padrão Blake3 afetado (1.23.0 corrige documentação, não o uso incorreto).
Essas avaliações não são supressões, falsos positivos declarados ou aceitação
definitiva de risco. Qualquer remediação independente depende da decisão do mentor.

JDBC 42.7.15 e a redução dos riscos de 13 para 5 foram aprovados em e0e7a71.
A remediação OpenTelemetry seguinte reduziu o indicador a quatro riscos, sem
suprimir os demais achados. M01.05 concluída no fechamento final.

### OpenTelemetry — BOM e remediação da CVE-2026-118259 (M01.05)

**Evidência remota confirmada pelo mentor:** commit `e0e7a71`,
[run 48437167690](https://github.com/chmoreira12/portal-colaborador/actions/runs/48437167690)
aprovado na segunda tentativa, após HTTP 429 do Maven Central na primeira.
PostgreSQL JDBC 42.7.15 efetivamente resolvido; 32 testes aprovados, sem falhas,
erros ou ignorados; Trivy, OIDC e importação JaCoCo aprovados; Quality Gate
**PASSED**. O indicador de riscos Sonar passou de 13 para 5, consistente com a
remediação das oito CVEs JDBC. Essa confirmação supera a pendência histórica
JDBC acima e não aprova antecipadamente a alteração OpenTelemetry atual.

O POM sobrescreve somente `opentelemetry.version=1.67.0`, mantendo o parent
Spring Boot 4.1.3 e sua importação nativa do BOM OpenTelemetry, sem fixar versões
isoladas de API/SDK/exportadores. PostgreSQL 42.7.15 permanece preservado.
O [advisory oficial](https://github.com/open-telemetry/opentelemetry-java/security/advisories/GHSA-ccrj-gw8r-854m)
confirma que 1.67.0 corrige consumo excessivo de CPU na leitura W3C de tracestate.
Propagação W3C, instrumentação HTTP, logs ECS correlacionáveis, MDC e exportação
externa desabilitada permanecem com as configurações existentes.

Verificações leves com JDK 21 e limite Maven de 256 MiB:

- POM efetivo: `./mvnw -B --no-transfer-progress org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom -Doutput=/tmp/portal-otel-effective-pom.xml`.
- Árvore completa: `./mvnw -B --no-transfer-progress org.apache.maven.plugins:maven-dependency-plugin:3.10.0:tree -Dverbose -DoutputFile=/tmp/portal-otel-dependency-tree.txt`.

Ambos retornaram sucesso, sem executar compilação/testes. Os 23 módulos do grupo
`io.opentelemetry` gerenciados no POM efetivo e os 13 efetivamente selecionados
na árvore estão alinhados em **1.67.0** (API, Context, Common, SDKs de
traces/métricas/logs, propagadores e exportadores). Spring Boot **4.1.3** e
Micrometer Tracing/bridge **1.7.3** permanecem. Não há artefatos do grupo separado
`io.opentelemetry.instrumentation` nesta árvore; a instrumentação existente é
fornecida pela integração Boot/Micrometer. SemConv **1.41.1** e Proto
**1.10.0-alpha** são de grupos/versionamentos independentes e não foram
atualizados. Não houve conflito de resolução relevante para OpenTelemetry;
a estabilidade documentada das APIs 1.x apoia a atualização, mas não substitui
a validação real de integração no CI.

Remover a sobrescrita quando o Spring Boot adotado gerenciar versão corrigida
e compatível, conferindo novamente o modelo e a árvore. As decisões sobre
JAXB, HdrHistogram, Logback e Commons Codec acima estão preservadas, sem novas
atualizações, exclusões ou supressões.

Revisão do diff e `git diff --check` aprovados. Não executados builds Docker,
testes Maven ou scans locais nessa revisão. Compatibilidade, testes de logs/MDC,
gates e redução efetiva do risco foram aprovados em b400ae6 e preservados no
run final; M01.05 concluída.

### Cache Maven explícito com restore-keys — M01.05

**Revisão e execução remotas confirmadas pelo mentor:** commit `b400ae6`,
[run 48445521039](https://github.com/chmoreira12/portal-colaborador/actions/runs/48445521039),
aprovado na segunda tentativa após HTTP 429 do Maven Central na primeira.
32 testes aprovados, incluindo os três `CorrelatedLoggingIT`; módulos principais
OpenTelemetry 1.67.0 confirmados; Trivy, OIDC, importação JaCoCo e Quality Gate
**PASSED**. Indicador Sonar de riscos 5→4, redução acumulada 13→4, consistente
com a remediação OpenTelemetry. Evidência reportada pelo mentor, sem nova
execução local. Supera as pendências OpenTelemetry acima para esse commit.

O [workflow](.github/workflows/colaborador-ci.yml) mantém Temurin 21 e substitui
o cache automático do setup-java pelas Actions oficiais
[actions/cache/restore e save v6.1.0](https://github.com/actions/cache/releases/tag/v6.1.0),
fixadas no SHA `55cc8345863c7cc4c66a329aec7e433d2d1c52a9`, verificado na tag
oficial. Runtime Node 24, compatível com o runner ubuntu-24.04 existente.
Há um único mecanismo, sem novos jobs, retries, mirrors ou alteração dos gates.

A chave tem o formato
`maven-v1-colaborador-service-ubuntu-24.04-<runner.os>-<runner.arch>-temurin-21-<hash>`.
O hash combina `colaborador-service/pom.xml`, `.mvn/**`, `mvnw` e `mvnw.cmd`.
O único restore-key termina antes do hash, mantendo serviço, esquema v1,
Ubuntu, sistema, arquitetura e Java/distribuição. Alterar POM/configuração Maven
muda a chave exata, mas permite aproveitar dependências de um cache anterior
compatível. Os paths de restore/save são iguais: `~/.m2/repository` e
`~/.m2/wrapper/dists`, com exclusão de `~/.m2/**/settings*.xml` (inclusive modelos
dentro da distribuição). Não são incluídos o restante de ~/.m2, settings.xml,
settings-security.xml, toolchains, .env, credenciais, tokens ou target/artefatos
de compilação da aplicação. Os JARs de dependências são o conteúdo esperado
do repositório Maven; o cache não é um artifact de build da aplicação.

| Resultado da restauração | Comportamento |
|---|---|
| Exata (cache-hit=true) | Recupera a chave completa; Maven continua normal; não grava novamente a entrada imutável |
| Parcial por prefixo (cache-hit=false e chave recuperada diferente) | Recupera o cache compatível mais recente; Maven resolve diferenças; main aprovada grava sob a nova chave completa |
| Miss total (nenhuma chave recuperada) | Maven/Wrapper baixam o necessário; main aprovada pode criar a primeira entrada |

Restore ocorre antes do `./mvnw -B clean verify`, que permanece incondicional:
cache hit nunca pula resolução, compilação ou testes. Save fica após todos os
gates e uploads, condicionado a sucesso, ref main, evento push/workflow_dispatch
e ausência de hit exato. PRs internos/forks e dispatch fora da main não executam
save. Nenhuma permissão foi ampliada. Aplicam-se também as
[restrições nativas de branch do GitHub](https://docs.github.com/en/actions/reference/workflows-and-actions/dependency-caching):
branches/PRs podem ler caches da main quando permitido, e main não lê caches
de PRs ou branches filhas. O cache contém apenas dependências/distribuição sem
configurações sensíveis; não é cofre, e PRs de forks podem ler o cache da base.

**Transição:** os caches setup-java anteriores usavam chaves sem serviço/Java,
com repository e Wrapper separados. Além da nova chave, a versão interna do
cache depende dos paths/compressão. Não há fallback legado nem prefixo amplo
para tentar reutilizá-los. A primeira main poderá ser fria; não são apagados
caches remotos. O uso de restore-keys reduz downloads nas mudanças seguintes,
mas **não garante eliminar HTTP 429**, especialmente para dependências novas,
cache ausente/evicto ou falha de restauração. Cache não substitui Maven Central,
validação de dependências nem os gates de segurança. A distribuição restaurada
não inclui settings*.xml; configurações padrão do Maven e settings gerados pelo
setup-java fora dos paths do cache continuam aplicáveis.

**Comprovação remota:** criação/hit exato aprovados em 175b094; recuperação
por prefixo confirmada em a6b9666; cache recuperado novamente no run final.
Ausência de gravação em PRs continua pendência de observação remota específica,
com restrição implementada/revisada no workflow. Não mudar dependências,
apagar caches ou enfraquecer prefixos apenas para produzir evidência.

Validação local: actionlint 1.7.12, sintaxe shell e git diff --check aprovados;
revisão confirma clean verify, permissions, Trivy, OIDC, Sonar, artifacts e demais
gates preservados. Nenhum build, teste ou scan pesado executado nessa revisão.
Evidências remotas do cache consolidadas no fechamento de M01.05 abaixo.

### Docker Buildx — cache persistente de camadas (M01.05)

**Evidências confirmadas pelo mentor, commit `175b094`,
[run 48449392556](https://github.com/chmoreira12/portal-colaborador/actions/runs/48449392556):**
a primeira tentativa foi integralmente aprovada e criou o cache Maven do runner;
a segunda e a terceira recuperaram exatamente esse cache (aproximadamente
132 MB), aprovaram os 32 testes e falharam no Docker Build ao baixar a distribuição
Maven 3.9.12, na instrução `RUN ./mvnw -B dependency:go-offline`. Os logs não
confirmam o código HTTP; não atribuir essas falhas especificamente a HTTP 429.
Criação e hit exato Maven estão aprovados; fallback por prefixo e ausência de
gravação em PRs ainda aguardam evidência remota.

O workflow agora usa Actions oficiais, com releases/SHAs verificados:

| Action | Versão | SHA completo |
|---|---|---|
| [docker/setup-buildx-action](https://github.com/docker/setup-buildx-action/releases/tag/v4.4.1) | v4.4.1 | f87e5991a6d7451dcb8d9637bfbc97413f497069 |
| [docker/build-push-action](https://github.com/docker/build-push-action/releases/tag/v7.4.0) | v7.4.0 | c3c9e263c25d99ce0380d002d59b67737d91b0dc |

Ambas usam Node 24, compatível com ubuntu-24.04. O builder usa explicitamente
`docker-container`, compatível com o backend `gha`, sem depender do image store
do driver Docker padrão. `cache-binary: false` evita outro cache automático de
ferramenta. A construção usa contexto local `./colaborador-service`, plataforma
`linux/amd64`, tag `colaborador-service:ci`, `load: true` e `push: false`.
A imagem é carregada no Docker do runner para o Trivy; nenhuma imagem é publicada
em registry. Dockerfile multi-stage, bases/digests, correção glibc dos dois stages,
usuário não root, Wrapper, cache Maven, verify e gates não foram alterados.

[Cache externo BuildKit](https://docs.docker.com/build/cache/backends/gha/):
`cache-from` importa `type=gha,scope=colaborador-service-linux-amd64-v1`.
`cache-to` usa o mesmo escopo, `mode=max` para incluir camadas intermediárias do
stage build, e `ignore-error=true` exclusivamente no exportador. O destino só
é definido para push/workflow_dispatch em refs/heads/main; nos PRs e dispatch de
outras branches fica vazio, sem exportação. Mantidas as restrições nativas de
branch/contexto do GitHub. Nenhuma permissão adicional ou credencial permanente.
Não são enviados settings, tokens, .env ou credenciais por build-args/secrets/COPY;
contexto e arquivos copiados continuam sujeitos ao Dockerfile/.dockerignore.

**Falha de exportação é perda de otimização:** ignore-error não ignora erros de
construção, carregamento da imagem ou gates Trivy/Sonar, nem foi adicionado
continue-on-error. A exportação acontece durante o build, **antes** dos gates
seguintes: cache salvo não significa imagem aprovada. Apenas a validação completa
aprova o pipeline. O cache Maven, diferente do BuildKit, continua sendo salvo
somente ao final da main bem-sucedida. Nenhuma verificação é pulada por cache hit.

Não há novos artifacts, build records, summaries, annotations ou atestações
publicados: DOCKER_BUILD_RECORD_UPLOAD, DOCKER_BUILD_SUMMARY e
DOCKER_BUILD_CHECKS_ANNOTATIONS=false; provenance=false e sbom=false.
Permanecem somente os uploads de relatórios de testes/cobertura/segurança já
existentes. Logs normais de execução continuam disponíveis no job.

| Mecanismo | Conteúdo e persistência |
|---|---|
| Cache Maven do runner | ~/.m2/repository e wrapper/dists, restaurados pelas Actions cache; não entram automaticamente no build Docker |
| Camadas BuildKit | Resultados das instruções, incluindo .m2 dentro do stage build, exportados/importados via gha/mode=max entre runners |
| Cache mounts | Diretórios separados das camadas; não são exportados automaticamente pelo gha. Não foram implementados mounts ou cache-dance |

A ordenação COPY/POM antes dos fontes permite reutilizar a camada de dependências
quando somente o código muda. Alterações no POM, Wrapper, Dockerfile, digests ou
camadas anteriores podem invalidá-la. Primeiro build, cache evicto/ausente ou
falhas de serviços externos ainda podem exigir downloads de Maven, dependências,
bases e pacotes APT. Cache aumenta consumo das cotas GitHub, pode sofrer evicção,
rate limiting ou indisponibilidade, e não garante eliminar falhas de rede. Não
foi introduzida infraestrutura paga nem persistência em runner privado.

**Atualizações de segurança e reconstrução fria:** o cache de RUN não verifica
se há novas versões nos repositórios APT. Quando uma correção exigir reexecução,
revisar/adotar digests corrigidos quando disponíveis e, em alteração controlada
do workflow, definir temporariamente `no-cache: true` no build e omitir
`cache-from`. Para renovar o namespace persistente, trocar v1 por uma nova versão
em ambos os escopos; isso sozinho não substitui no-cache quando houver cache
local. A main poderá exportar o novo cache, mas os gates continuam obrigatórios.
Depois da validação, retirar a opção temporária para reutilizar as novas camadas.
Não apagar caches/volumes/infraestrutura por inferência. `pull: true` sozinho
não atualiza bases fixadas por digest nem refaz as instruções RUN.

**Pendência Wrapper:** distributionSha256Sum não está configurado. O script
suporta verificação SHA-256 e troca ZIP por TAR.GZ quando não encontra unzip;
os arquivos têm checksums diferentes. A futura correção precisa considerar o
formato realmente baixado, sem desabilitar validação. Não foi implementada aqui.

**Validação remota aprovada:** d83a242 comprovou exportação/recuperação gha e
camada dependency:go-offline CACHED; o run final confirmou novamente cache Docker
e gates. Não foi provocada indisponibilidade para testar exportação opcional,
nem produzida execução artificial de PR. As respectivas condições permanecem
implementadas/revisadas e seus limites documentados.

Validação local somente estática: actionlint 1.7.12, bash -n dos cinco blocos
shell restantes, revisão de preservação dos demais passos e git diff --check
aprovados. Não executados builds, testes Maven ou scans locais nessa revisão.
BuildKit aprovado remotamente e M01.05 concluída no fechamento abaixo.

### Integridade da distribuição Maven Wrapper — M01.05

**Evidências confirmadas pelo mentor:** commit `d83a242`,
[run 48452999714](https://github.com/chmoreira12/portal-colaborador/actions/runs/48452999714)
aprovado nas duas tentativas, com exportação/recuperação BuildKit confirmadas,
camada dependency:go-offline CACHED, cache Maven recuperado, 32 testes e gates
Trivy, OIDC, JaCoCo e Quality Gate aprovados. Não é execução própria local e
não comprova a nova configuração de checksum.

O ZIP oficial Maven 3.9.12 (9.347.376 bytes), obtido pelo Maven Central sem
executá-lo, foi conferido contra o [SHA-512 oficial Apache](https://archive.apache.org/dist/maven/maven-3/3.9.12/binaries/apache-maven-3.9.12-bin.zip.sha512).
Seu SHA-256 foi calculado e configurado em
[distributionSha256Sum](colaborador-service/.mvn/wrapper/maven-wrapper.properties):
`305773a68d6ddfd413df58c82b3f8050e89778e777f3a745c8e5b8cbea4018ef`.
A tentativa anterior pelo Archive excedeu 60 segundos e ficou incompleta;
não foi usada na validação. Nenhum novo download foi necessário na aplicação
da mudança: o arquivo completo já validado foi novamente conferido.

Mantidos Maven **3.9.12**, Wrapper **3.3.4**, tipo **only-script**, URL ZIP e
scripts gerados intactos. O Wrapper aceita um único checksum: Windows usa ZIP;
Linux sem unzip troca o download por TAR.GZ, que tem hash diferente.
Por autorização explícita, o [Dockerfile](colaborador-service/Dockerfile) agora
instala **unzip somente no stage build**, no RUN APT existente, após update e
antes da limpeza, com --no-install-recommends e sem --only-upgrade no unzip.
A remediação glibc e sua comparação de versões permanecem integrais; runtime,
bases/digests e usuário final não mudaram.

**Pré-requisitos Linux:** unzip e pelo menos um dos comandos sha256sum ou
shasum, além das ferramentas já exigidas pelo Wrapper. unzip mantém o download
em ZIP; não usar o checksum ZIP para TAR.GZ nem remover a validação para
contornar incompatibilidade. Windows via mvnw.cmd utiliza extração e
Get-FileHash SHA256 do PowerShell. O mesmo ZIP/hash atende os ambientes assim
preparados. Este Linux tem unzip/sha256sum/sha512sum; Windows não foi executado.

A [verificação nativa](https://maven.apache.org/tools/wrapper/#checksum-verification-of-downloaded-binaries)
ocorre no download/instalação e falha se o hash divergir. Distribuição já
instalada em cache é reutilizada sem rehash: cache hit não comprova bootstrap
verificado. Não foram alteradas estratégias de cache, workflow ou gates.

**Critério obrigatório de validação remota:** na primeira execução do novo
commit, conferir no build Docker que o RUN APT com unzip e
`RUN ./mvnw -B dependency:go-offline` foram executados, **não CACHED**. A instrução
APT modificada invalida as camadas de build seguintes; antes da primeira
chamada do Wrapper não há distribuição Maven instalada por essas instruções.
O cache .m2 do runner não é montado no build. Com unzip instalado e a property
presente, esse bootstrap novo deve baixar ZIP e passar pela comparação SHA-256
antes de o Maven executar. Exigir evidência dessa execução e sucesso dos gates;
uma reexecução só com camadas CACHED não comprova a validação nova.

Se essa evidência estiver ausente, a entrega permanece sem validação definitiva.
Alternativa leve para a sessão remota autorizada: executar, em colaborador-service,
`MAVEN_USER_HOME="$RUNNER_TEMP/maven-wrapper-integrity-$GITHUB_RUN_ID-$GITHUB_RUN_ATTEMPT" MVNW_VERBOSE=true ./mvnw -version`,
com diretório inicialmente inexistente. Isso força download novo sem apagar
caches e permite observar a origem/formato; não executa testes ou compilação.
Esse comando foi documentado, não executado nem adicionado ao workflow.
Validação Windows exige sua própria evidência de bootstrap novo.

Validações locais leves aprovadas: SHA-256 configurado confere com ZIP e
SHA-512 oficial; sh -n dos cinco RUNs e mvnw; comparação confirma apenas a
adição de unzip no build e preservação dos scripts/runtime/glibc; git diff --check.
Não executados builds, testes Maven ou scans. Item 42 implementado e documentado,
Bootstrap novo com checksum aprovado em a6b9666; M01.05 concluída no fechamento
final, preservando a ausência de execução Windows própria como limitação.

### Escopo SonarQube em monorepo — M01.05

**Evidência aprovada pelo mentor:** commit `a6b9666`,
[run 48458382533](https://github.com/chmoreira12/portal-colaborador/actions/runs/48458382533)
aprovado na segunda tentativa: bootstrap Maven novo com checksum configurado,
recuperação do cache Maven por prefixo, 32 testes, Trivy e Quality Gate aprovados;
Sonar com quatro riscos de dependências e zero novos problemas. Não é execução
própria local nem aprovação antecipada do escopo ampliado abaixo.

O [pom-sonar.xml](pom-sonar.xml) é um agregador **exclusivo para análise**, com
packaging pom e somente colaborador-service como módulo. Não é parent do serviço,
não contém dependências/plugins e não substitui o build independente. O comando
`./mvnw -B clean verify` continua executado dentro de colaborador-service.
O agregador é usado apenas pelo goal Sonar; não executar clean/verify nele como
substituto da rotina de build aprovada.

Somente o passo Sonar passa a trabalhar na raiz e executar
`./colaborador-service/mvnw -B -f pom-sonar.xml org.sonarsource.scanner.maven:sonar-maven-plugin:5.8.0.7211:sonar`,
com os outputs de organização/projeto da Auth Action, token OIDC temporário e
Quality Gate existentes. `sonar.maven.scanAll=true` amplia a coleta de arquivos
não JVM elegíveis; não há sonar.sources/sonar.tests próprios nem exclusões
artificiais. Não há outro scanner/projeto Sonar ou alteração de dependências.
[Referência oficial](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/scanners/sonarscanner-for-maven#analysis-scope).

A raiz Maven real agora é o repositório. O scanner inclui sua .github pelo
mecanismo nativo e preserva as origens do módulo; scanAll coleta Dockerfile,
configurações e demais arquivos não JVM elegíveis na árvore. Os três testes Java
continuam associados a src/test/java pelo modelo Maven, sem duplicação como
fontes de produção. Arquivos application-test.yml são configurações elegíveis,
não novos testes Java. Não há migrations reais; nenhuma foi criada. Quando
existirem, confirmar inclusão e suporte do analisador ao SQL correspondente,
sem presumir análise semântica completa de PostgreSQL.

O XML JaCoCo combinado é referenciado por caminho absoluto
`$GITHUB_WORKSPACE/colaborador-service/target/site/jacoco/jacoco.xml`.
O módulo conserva src/main/java, src/test/java, target/classes e
target/test-classes nativos; é nele que a cobertura Java deve ser importada.
O agregador não tem código Java próprio. Apenas os resultados do verify anterior
são reutilizados, sem nova compilação/testes ou relatório agregado artificial.
[Importação JaCoCo](https://docs.sonarsource.com/sonarqube-cloud/analyzing-source-code/test-coverage/java-test-coverage).

**Estado remoto observado antes do push desta mudança:** API pública identifica
a análise de a6b9666 ainda com raiz colaborador-service, dois arquivos Java de
produção, três de teste (UTS) e pom.xml; Dockerfile/YAML/workflow ausentes.
O [S6506](https://sonarcloud.io/project/issues?id=chmoreira12_portal-colaborador&issues=AaJaz72xMqMWYcCKvrO9)
permanece CLOSED/FIXED, fechamento em 09/12/2026 18:22:24 UTC. Como o workflow
estava fora do escopo, isso não comprova reanálise da correção HTTPS. Reanálise
do arquivo original foi posteriormente confirmada no run final f92b864, com
workflow no inventário e S6506 permanecendo CLOSED/FIXED.

Validações leves locais: help:effective-pom 3.5.2 pelo Wrapper, com JDK 21 e
MAVEN_OPTS=-Xmx256m, confirmou os dois projetos, parent Boot 4.1.3 do serviço,
Java 21, caminhos nativos e versões JDBC/OTel preservadas; sem compilar/testar.
Actionlint 1.7.12, bash -n e git diff --check aprovados. Dockerfile, Wrapper,
POM do serviço, caches e demais gates permanecem intactos.

**Critério remoto atendido em f92b864:** raiz do repositório, workflow/Dockerfile
e configurações elegíveis incluídos, três testes Java UTS preservados, JaCoCo,
análise de dependências e gates aprovados. Inventário efetivo, distinção entre
indexação e resultados publicados e limites YAML estão no fechamento abaixo.
M01.05 concluída, sem novos builds, testes ou scans neste fechamento documental.

## Fechamento da M01 — 10/12/2026

M01 e M01.05 **CONCLUÍDAS**, conforme critérios do
[roadmap](docs/07-ROADMAP.md#4-m01--fundação-técnica-e-ci-inicial) e revisão do
mentor. Commit final técnico `f92b864dfe6ac2b6159d2402fd9526b68c4bb474`,
[run 48462707917](https://github.com/chmoreira12/portal-colaborador/actions/runs/48462707917)
integralmente aprovado na primeira tentativa. Nenhum commit/push foi realizado
pelo Codex neste fechamento documental.

| Evidência final | Resultado / origem |
|---|---|
| Testes | 32 aprovados, sem falhas, erros ou ignorados — mentor |
| Cache Maven/Docker | Recuperados — mentor |
| Trivy, OIDC, JaCoCo, Quality Gate | Aprovados — mentor; API Sonar confirma gate OK |
| Escopo Sonar | 6→49 arquivos indexados nos logs reportados pelo mentor; API publica 14 arquivos com resultados |
| Linhas, cobertura, duplicação | 563 ncloc, 89,8%, 0% — API pública e mentor |
| Segurança, confiabilidade, manutenibilidade | A/A/A; zero bugs, vulnerabilidades de código e code smells — API e mentor |
| Security Hotspots | Zero — API e mentor |
| Dependency Risks | Quatro, classificação B — mentor; não confundir com zero problemas de código |

Consulta pública vinculada à análise f92b864 de 10/12/2026 03:15:19 UTC:
Dockerfile (`docker`) e workflow original (`yaml`) estão no inventário, assim
como dois Java de produção, três Java de teste UTS, os dois POMs, application.yml,
application-staging.yml, application-prod.yml e scripts de inicialização
PostgreSQL/Kafka. O [S6506 individual](https://sonarcloud.io/project/issues?id=chmoreira12_portal-colaborador&issues=AaJaz72xMqMWYcCKvrO9)
permanece **CLOSED/FIXED** após a reanálise com workflow presente; sua data de
fechamento continua 09/12/2026 18:22:24 UTC, sem nova transição inventada.

**Limitações e pendências não bloqueantes preservadas:** indexação não equivale
a validação semântica de cada arquivo. A API não publica todos os 49 arquivos;
application-dev.yml e application-test.yml não constam dos 14 resultados.
Análise genérica de YAML não comprova binding/semântica Spring, profiles,
resolução de variáveis ou comportamento operacional; essas garantias dependem
dos testes/validações reais, não do gate isolado. YAML reconhecido no workflow
não significa que todo YAML recebeu as mesmas regras específicas.

JAXB 4.0.9, HdrHistogram 2.2.2, Logback 1.5.38 e Commons Codec 1.21.0 continuam
com a triagem anteriormente aprovada, sem supressões ou novas atualizações.
Acompanhar releases/aplicabilidade com o mentor, mantendo a política HIGH/CRITICAL.
Sobrescritas JDBC/OTel e atualização APT glibc continuam exigindo revisão futura
quando BOM/bases corrigidas forem adotados. Há limites de cache, rede/cotas,
reprodutibilidade APT e ausência de execução própria Windows/ARM64; PR sem
gravação permanece sem evidência remota específica. Proteção remota de branch
não foi configurada nem verificada por este fechamento; não é declarada entregue.

Os critérios do roadmap estão associados às evidências históricas de ambiente,
serviço/PostgreSQL real, smoke de imagem AMD64 não root/health, isolamento dos
bancos e CI aprovado em [08-PROGRESSO.md](docs/08-PROGRESSO.md). Não se declara
validação de migrations reais: elas e persistência UUID pertencem à M02 por
decisão registrada. Identidade/Gateway/frontend seguem seus incrementos,
sem antecipação. Não houve deploy/publicação de imagens ou infraestrutura cloud.

**Próxima tarefa definida no fechamento da M01: M02.01**, modelar setor, pessoa e papéis, unicidade global,
UUID/versões cadastral e de integração, constraints/índices e migrations reais,
com decisão de mapeamento documentada antes do código e testes PostgreSQL.
Naquele fechamento a M02 ainda não havia sido iniciada. O incremento atual
de Setor e seu estado de validação estão descritos no início deste README.

### Pessoas — normalização e configuração de entrada

M02.03 usa NormalizacaoPessoa para trim, CPF em máscara estrita, lowercase de
e-mail/uppercase de matrícula (Locale.ROOT, zeros preservados). @CPF do Hibernate
Validator atua na entrada, não nas fixtures/invariantes de armazenamento.
Telefone opcional é validado/convertido a E.164 pela libphonenumber 9.0.45,
fixada no POM, sem versão gerenciada pelo BOM do Boot. Formatos aceitos: 10/11
dígitos brasileiros com DDD ou internacional iniciado em +, sem extensões.
Entrada inválida é preservada para rejeição pela Bean Validation, sem reparo silencioso.

Configurar `portal.pessoas.dominios-permitidos` por ambiente (variável externa
`PORTAL_PESSOAS_DOMINIOSPERMITIDOS`, lista separada por vírgulas). Sem lista,
cadastros são rejeitados; comparação é de domínio completo, sem aceitar subdomínios
implicitamente. Nenhum domínio real/default é incluído. Testes usam empresa.example.com, sob domínio reservado para documentação; veja a nota de compatibilidade em docs/contracts/kafka/README.md.
Fonte: https://github.com/google/libphonenumber/releases/tag/v9.0.45 e POM oficial
https://github.com/google/libphonenumber/blob/v9.0.45/java/pom.xml (Java 8, compatível
com Java 21). Resolução/compilação e nova dependência serão verificadas no CI.

### M02.03 — núcleo interno de pessoas aprovado em 30685ef

PessoaService cadastra, consulta por papel e atualiza dados não sensíveis. Papel
é definido no servidor. Setor obrigatório para colaborador e opcional para gerente;
quando há novo vínculo, o destino deve estar ativo sob lock até commit. CPF,
e-mail e matrícula são globalmente únicos, inclusive entre papéis. Apenas as
constraints conhecidas/23505 são traduzidas; demais erros propagam com rollback.

Consultas administrativas usam Specifications por AND, nome literal com escape,
situação/setorId, papéis segregados e PageResponse 0/20, máximo 100. Ordenação:
nome, matricula, cargo, dataAdmissao, situacao, criadoEm, id; desempate ID. Filtro
textual vazio é ausente. Não há filtros por CPF, e-mail ou matrícula. Mapear o ID
do proxy Setor evita acessar nomes/atributos da associação; teste monitora loads.

Atualizações internas recebem versão e requests específicos por papel, permitindo
somente nome, cargo, setorId, dataAdmissao e telefone. CPF/matrícula/e-mail e
situação não são editáveis. Lock Pessoa→destino, @Version, Dirty Checking e flush;
no-op não força incremento. Vínculo inalterado com setor inativo é preservado.
Detalhes em ADR-017. versaoIntegracao permanece 1, sem fluxo de incremento.

Os novos cenários concorrentes usam Services reais, transações/conexões distintas,
latches, timeouts e pg_blocking_pids, reutilizando a infraestrutura PostgreSQL.
Cobrem unicidade entre papéis, versão inclusive no-op, cadastro/transferência
contra inativação nas duas ordens, preservação de vínculo e estado final.
A regressão de logs usa valores fictícios e eventos Logback de violações reais;
as categorias JDBC sensíveis estão restritas, com códigos operacionais seguros.
Logs do servidor PostgreSQL/infraestrutura exigem controles próprios antes do deploy.

Sem endpoints, consulta própria autenticada, alteração sensível/situação de pessoas,
bootstrap, provisionamento de contas, idempotência, Kafka ou Outbox. Não iniciar
M02.04. Nenhum build/teste/scan local executado; compilação do MapStruct, testes,
segurança da dependência e gates dos novos incrementos aguardam GitHub Actions.

### Fechamento integrado M02.03 e início M02.04

Mentor confirmou 30685ef/run 48912978570 na primeira tentativa: 226 testes
(123 unitários/103 integração), todos os gates aprovados e sete commits conferidos.
O protocolo ADR-016 está efetivamente aplicado/testado no PessoaService para
cadastro e transferência. Isso não representa aceite de endpoints, autorização
ou fluxos de identidade. Proteção dos logs do PostgreSQL continua pendente antes
da publicação. M02.04 em andamento, novas entregas aguardam CI integrado.

### M02.04 — comandos idempotentes e Outbox (aguardando CI)

M02.03 foi aprovada integrada em 30685ef/run 48912978570: 226 testes e gates.
O Bloco 03 implementa ComandosCadastrais como entrada interna dos cinco comandos
suportados, compondo os Services existentes sem endpoints. Pessoa, evento de
cadastro e resultado idempotente são persistidos numa transação PostgreSQL.
Setor e atualizações não sensíveis não geram eventos nem incrementam integração.

Schema Draft 2020-12 em docs/contracts/kafka: leitura tolerante a campos novos,
perfil produtor estrito sem CPF/matrícula/nome/telefone/segredos. NetworkNT 3.0.9
é dependência somente de testes, Java 17+/Jackson 3, Apache 2.0; format assertions
UUID/date-time/email explicitamente habilitadas. V3 armazena payload JSONB
imutável, metadados consistentes, UNIQUE pessoa/versão e estado PENDENTE.
Ainda não há publicação Kafka, lease, polling ou ACK.

V4 implementa escopo ator/método/recurso/chave, aquisição atômica por INSERT ON
CONFLICT DO NOTHING e releitura bloqueada em READ_COMMITTED. SHA-256 usa JSON
UTF-8 ordenado recursivamente, identificador estável do contrato de entrada,
versão esperada e versão de canonicalização. Apenas Records autorizados são
aceitos; nunca tokens/provas. Repetição retorna snapshot original antes de nova
comparação de versão, mesmo que o cadastro já tenha mudado.

Configurar `portal.idempotencia.retencao` externamente (padrão 7d). O bean interno
LimpezaIdempotencia.limparLote limita lotes e usa SKIP LOCKED: não remove pendentes,
não expirados ou respostas de pessoa com Outbox pendente. Não há agendamento ou
endpoint de limpeza. Cadastros com eventos ainda pendentes podem exceder 7 dias
de retenção; revisar capacidade, acesso e LGPD antes da publicação.

ContextoComando é estritamente interno. A API futura deverá derivar ator da
identidade autenticada, autorizar antes do replay e usar exclusivamente os fluxos
orquestrados. Não expor os Services de domínio como caminho alternativo de comando.
Logs da aplicação não registram payload, hash ou resposta; logs PostgreSQL seguem
pendência operacional. Novos testes de atomicidade, concorrência, retenção e
migração foram escritos, mas não executados localmente. M02.04 EM ANDAMENTO,
aguardando CI; autenticação, autorização, produtor/consumidor e conta permanecem pendentes.

### Encerramento integrado M02.04

9bfcab5/run 48920754891 tentativa 2 aprovado conforme mentor: 254 testes
(137 unitários/117 integração), todos os gates, cache Maven atualizado e oito
commits conferidos. V3/V4 e ADR-018 revisados. Tentativas anteriores tiveram
HTTP 429 e fixture de e-mail incompatível, corrigida sem relaxar contratos.
M02.04 CONCLUÍDA; isso não declara validação isolada de cada commit nem entrega
de Kafka, autorização, limpeza agendada ou proteção de logs PostgreSQL.
M02.05 EM ANDAMENTO com preparação HTTP isolada, sem ativar APIs produtivas.

### M02.05 — contratos e controllers preparados, aguardando CI

Onze operações estão descritas em docs/contracts/colaborador-v1.openapi.json.
SetorController, ColaboradorController e GerenteController ficam fora do scan
principal, importados somente nos testes. A aplicação normal continua sem APIs
administrativas/Swagger. Ativação futura exige segurança real da M04, sem bypass.
Cadastros usam ComandosCadastrais e ator UUID do Principal; não há PUT/PATCH de
pessoas, consulta própria ou saga. ETag/If-Match, chave UUID e paginação têm
parsing estrito; alterações desconhecidas no JSON são rejeitadas. Pessoas usam
Cache-Control no-store, resumos sem CPF/telefone e erros sanitizados.

Springdoc 3.2.1 e Spring Security config/web/test são test-scope. A geração isolada
produz target/contracts/colaborador-v1.generated.json e compara estrutura/semântica
relevante com o normativo; corpos HTTP também passam por validação de schema.
A política isolada testa papel e identidade via Spring Security Test, não JWT,
sessões ou proteção produtiva. Nenhum build/teste/scan foi executado localmente.
M02.05 e M02 EM ANDAMENTO até aprovação integrada. Persistem logs PostgreSQL,
publicação Kafka e alinhamento de @Email/format:email antes da M03.01.

### Encerramento M02 — evidência integrada

M02.05 e M02 CONCLUÍDAS no estado 057733d, run 48928116944 aprovado na primeira tentativa conforme mentor: 319 testes (201 unitários/MVC e 118 integração), sem falhas/erros/ignorados, Maven/Docker/Trivy/JaCoCo/Quality Gate aprovados. A aprovação integrada supera a pendência de CI do Bloco 04; não comprova execução separada de cada commit. Controllers continuam fora do component scan. Autenticação, autorização, alterações sensíveis e proteção dos logs PostgreSQL seguem pendentes. Próxima implementação: M03.01 Kafka Producer e Polling Publisher, ainda em andamento.

### Compatibilidade cadastral e Kafka — M03.01

NetworkNT 3.0.9 (Apache 2.0, Jackson 3) passa ao runtime sem trocar versão. ContratoCadastro reutiliza schemas compilados com formatos assertivos. E-mail incompatível gera entrada inválida sanitizada; evento estruturalmente inválido é falha interna. RegistroOutbox valida antes do flush, na mesma transação cadastral/idempotente. Schemas canônicos estão em src/main/resources/contracts/kafka; caminhos históricos docs/contracts/kafka são links simbólicos para a mesma fonte, sem cópias divergentes. Resolução restrita aos dois schemas classpath, sem HTTP/DNS. O antigo diagnóstico de divergência foi substituído por regressão; efetividade aguarda CI. Eventos legados inválidos serão preservados, sem edição ou exclusão automática; recuperação exige ação autorizada.

Referência de procedência: https://github.com/networknt/json-schema-validator (API SchemaRegistry/ResourceLoaders; dependência já aprovada nos gates anteriores, novo escopo sujeito ao CI).

### M03.01 — Kafka Producer e Polling Publisher implementados, aguardando CI

O starter Kafka usa BOM Boot 4.1.3 (Spring Kafka 4.1.3, kafka-clients 4.2.2);
Testcontainers Kafka 2.0.5 usa apache/kafka:4.2.2 real nos testes. NetworkNT 3.0.9
passa ao runtime para validar o schema oficial antes de gravar/enviar eventos.
Versões declaradas/gerenciadas conferidas estaticamente; resolução e segurança
do novo conjunto serão confirmadas no CI. Sem alteração de versões anteriores.

V5 adiciona lease/token, tentativas/backoff e confirmação ao Outbox, preservando
V1–V4 e o JSONB original. O polling adquire um evento por vez com SKIP LOCKED,
envia sem transação PostgreSQL, espera ACK e confirma somente com token/lease
vigente. Timeout é incerto: duplicatas conservam eventId, versão e payload.
Não há exactly-once fim a fim. A versão emitida continua somente a inicial 1.

Configurar KAFKA_BOOTSTRAP_SERVERS por ambiente; dev usa 127.0.0.1:9092 quando
não sobrescrito. A aplicação não provisiona tópicos: Compose/kafka-init existentes
mantêm três partições e retenções de 7/30 dias. TLS/SASL/ACL futuros exigem
configuração externa segura; não há credenciais versionadas. Cadastros não
esperam Kafka: pessoa, evento e resultado idempotente permanecem transacionais.

Defaults portal.outbox: polling=1s, lote=100, lease=45s, ack-timeout=20s,
janela=30s, backoff-inicial=1s, backoff-maximo=60s, retencao=7d,
limpeza=1h, alerta=5m. Timeouts do produtor e de metadados são finitos e validados
contra lease. Limpeza nunca remove pendências ou resultados protegidos por elas.
Métricas/alertas não contêm IDs/PII e não ampliam exposição do Actuator.

[KafkaOutboxIT](colaborador-service/src/test/java/br/com/portalcolaborador/colaborador/outbox/KafkaOutboxIT.java)
usa broker/PostgreSQL reais, script de tópicos existente, pausa real do broker,
barreiras, leases controlados por SQL e falha PostgreSQL após ACK. Scheduler é
desligado no profile test; polling é chamado explicitamente. Execução apenas no
GitHub Actions. Ver [ADR-020](docs/adr/ADR-020-outbox-publicacao-recuperavel.md)
e [operação](docs/09-OPERACAO.md).

A divergência de e-mail foi corrigida no caminho orquestrado, com erro de entrada
sanitizado e rollback integral. Legados incompatíveis ficam duráveis em backoff,
com alerta e recuperação manual autorizada; nunca corrigidos/apagados automaticamente.
Consumidor produtivo, Inbox, DLT/quarentena, contas, autenticação/autorização,
atualizações sensíveis e proteção dos logs PostgreSQL permanecem pendentes.

### Correção das bibliotecas de compressão transitivas do Kafka

O mentor confirmou no commit `74edecd`, run `49004504344`, tentativa 1:
349 testes aprovados (215 unitários/slices MVC e 134 integração, incluindo 15
KafkaOutboxIT), sem falhas/erros/ignorados, e Docker Build aprovado. Trivy
reprovou dependências Java no código-fonte e na imagem; SonarQube não executou.
Isso valida os testes desse estado, mas não conclui M03.01 nem aprova todos os gates.

Origem: starter Kafka → módulo Boot Kafka → Spring Kafka 4.1.3 →
kafka-clients 4.2.2 → bibliotecas de compressão **runtime**. O
[POM oficial do cliente](https://repo.maven.apache.org/maven2/org/apache/kafka/kafka-clients/4.2.2/kafka-clients-4.2.2.pom)
declara as versões vulneráveis; o BOM Boot 4.1.3 não gerencia diretamente essas
duas coordenadas, nem oferece propriedades para substituí-las.

| Dependência | Antes | Override temporário | Vulnerabilidades reportadas HIGH pelo Trivy |
|---|---|---|---|
| at.yawk.lz4:lz4-java | 1.11.2 | 1.11.4 | CVE-2026-106451 |
| org.xerial.snappy:snappy-java | 1.1.10.7 | 1.1.10.9 | CVE-2026-108106 e CVE-2026-93451 |

O POM utiliza propriedades locais explicitamente referenciadas por duas entradas
de dependencyManagement; não adiciona dependências diretas, muda escopos ou
substitui o parent/BOM. Spring Boot, Spring Kafka, Kafka Clients e demais versões
permanecem preservados. Não há exclusões, supressões ou redução dos gates.

Correções confirmadas nas fontes dos mantenedores: [LZ4 advisory](https://github.com/yawkat/lz4-java/security/advisories/GHSA-mcr4-qmvw-px4g)
e [release 1.11.4](https://github.com/yawkat/lz4-java/releases/tag/v1.11.4);
[Snappy advisory](https://github.com/xerial/snappy-java/security/advisories/GHSA-q233-g92q-qxp6),
[correção de buffer](https://github.com/xerial/snappy-java/issues/729) e
[release 1.1.10.9](https://github.com/xerial/snappy-java/releases/tag/v1.1.10.9).
Os três POMs publicados foram consultados por HTTPS e retornaram HTTP 200;
nenhum JAR, build ou scan foi executado localmente. O advisory do mantenedor LZ4
classifica o caso como Low; a classificação HIGH reportada pelo Trivy continua
sendo respeitada sem exceção. A falha envolve extração da biblioteca nativa em
diretório temporário compartilhado; os casos Snappy envolvem descompressão com
alocação não limitada e overflow de buffer. Não presumir isenção só porque o
produtor usa a compressão padrão ou não existe consumidor produtivo.

Compatibilidade estática: mesmas coordenadas e linhas de versão, bibliotecas com
alvos Java 7 (LZ4) e Java 8 (Snappy), utilizáveis na JVM 21; limites LZ4 1–17/default9
continuam compatíveis com Kafka 4.2.2. Correções endurecem tratamento de entradas
inválidas; compatibilidade efetiva, resolução Maven, conteúdo do JAR/imagem e
remediação dos três CVEs aguardam o CI completo e Trivy. Os 349 testes anteriores
não equivalem a execução com esses overrides.

Remover **cada** entrada e respectiva propriedade quando a gestão oficial do
Boot/BOM ou a dependência Kafka adotada fornecer a versão corrigida ou superior
compatível, confirmada na resolução efetiva. A remoção requer CI/testes e gates
aprovados e ausência das versões antigas no JAR/imagem; não remover apenas pelo
lançamento de uma nova versão upstream. M03.01 permanece EM ANDAMENTO.

### Aprovação integrada M03.01

16ea815/run49007205144, primeira tentativa, aprovados pelo mentor: 349 testes (215 unitários/MVC e134 integração, 15KafkaOutboxIT), sem falhas/erros/ignorados; Maven/Docker/Trivy/JaCoCo/Quality Gate aprovados. M03.01 CONCLUÍDA; M03.02 é a próxima implementação. Falhas anteriores preservadas: af8c32b falhou em tipo do teste (corrigido em74edecd); 74edecd passou testes/Docker e falhou no Trivy (corrigido em16ea815). Overrides LZ4/Snappy são temporários até gerenciamento upstream corrigido efetivamente adotado e validado. ACK incerto continua permitindo duplicatas; sem exactly-once. Segurança produtiva e logs PostgreSQL pendentes.

### identidade-service — fundação independente

Aplicação Java21/Boot4.1.3, banco identidade_db/identidade_user, porta local8081 e bind loopback. Credenciais por SPRING_DATASOURCE_PASSWORD, conexão externa em staging/prod; profiles/Flyway/JPA validate/Hikari/UTC/ECS/W3C/Actuator seguem fundação aprovada. Sem dependência Java do colaborador-service ou controllers de negócio. Wrapper3.3.4/Maven3.9.12 e checksum ZIP reaproveitados integralmente; unzip apenas no build Docker. Imagens Temurin21/Noble e digests da fundação aprovada, remediação glibc em ambos stages e UID/GID10001 preservados; sem pull/build local. Referência oficial: https://hub.docker.com/_/eclipse-temurin . Overrides PG42.7.15/OTel1.67.0/LZ4 1.11.4/Snappy1.1.10.9 aplicáveis preservados. Bibliotecas/BOM já aprovados; novo conjunto ainda aguarda CI. Não há login, credenciais, sessão ou ativação.

### M03.02 — Conta pendente, Kafka Consumer e Inbox implementados, aguardando CI

O identidade-service é independente: Java21/Boot4.1.3, Hikari/PostgreSQL/Flyway,
JPA validate, porta8081/loopback, ECS/W3C e Actuator somente health. DataSource
local aponta identidade_db/identidade_user; senha externa sem default, staging/prod
inteiramente externos e migrações por Job futuro. Docker preserva digests Temurin21/
Noble e remediação glibc aprovados, usuário não root e unzip apenas no build.
Maven3.9.12/Wrapper3.3.4 com checksum ZIP idêntico à referência aprovada; scripts
não editados. Nenhuma arquitetura ARM64 foi validada em execução nesta sessão.

Conta possui UUID local, pessoaId/e-mail únicos, papel, snapshot cadastral, ativação
PENDENTE, @Version e versões observada/de segurança independentes. Restrições
pré-provisionamento e fences não são apagados pela criação da conta. Âncora pessoa
com INSERT ON CONFLICT + FOR UPDATE serializa operações antes de conta/Inbox em
READ_COMMITTED. Conta e Inbox persistem ou sofrem rollback juntas. Duplicata igual
não repete efeitos; eventId/conteúdo ou pessoa/versão divergentes são falhas de
integridade. Hash SHA-256 considera campos conhecidos normalizados; extras
compatíveis não alteram equivalência e não são persistidos. Sem limpeza Inbox,
horizonte mínimo90dias e preservação futura de fences.

Consumer Kafka individual no group identidade-service-pessoas-v1, autoCommitfalse,
AckMode.RECORD e commit local antes de retornar ao container. Chave UUID deve
corresponder à pessoa do envelope. Schema de leitura tolerante, formatos assertivos
e somente referências locais. Cópia física do schema tem cmp obrigatório no CI
contra fonte normativa única; nenhuma classe/entidade compartilhada entre serviços.
Falhas param container nativamente, sem descartes/avanço fictício de offset;
retry/DLT/quarentena completos continuam M03.03. Esse comportamento pode bloquear
todas partições do container até recuperação autorizada. Não iniciar M03.03 agora.

[Harness externo](integration-tests/src/test/java/br/com/portalcolaborador/integration/ProvisionamentoDistribuidoIT.java)
usará PostgreSQL/Kafka Testcontainers, bancos/usuários e JVMs separados. Fixture
somente de teste aciona ComandosCadastrais→Outbox→polling reais sem HTTP; consumidor
produtivo cria conta/Inbox no processo identidade. Replay do JSON original verifica
unicidade e avanço real do offset. Nenhuma dependência Maven produtiva cruzada,
nenhum endpoint de bypass, fixture na imagem ou credencial de CI encaminhada aos
processos (ambiente dos filhos é explicitamente restrito). Logs efêmeros não são
artifacts. Este harness exige os dois builds prévios; cada serviço mantém clean
verify independente, e o CI executa o harness separado depois deles.

Pipeline sequencial executa ambos serviços e harness, duas imagens/Trivy e uma
análise Sonar agregada, com coberturas absolutas por módulo e harness classificado
como testes. Failures continuam bloqueantes; artifacts always/14dias. Dependências
runtime/overrides já aprovados foram reutilizados, sem MapStruct/libphonenumber/
Springdoc desnecessários na identidade. Awaitility4.3.0 de teste e plugin Maven
Dependency3.10.0 pelo BOM são usados no harness; versões efetivamente resolvidas,
compatibilidade, cobertura e segurança do novo conjunto aguardam CI.

Referências: [ADR-021](docs/adr/ADR-021-identidade-inbox-e-provisionamento.md),
[operação](docs/09-OPERACAO.md), [roteiro89–96](docs/10-ROTEIRO.md).
Não foram implementados login, JWT, BCrypt, sessão, convite, ativação, bootstrap, saga ou
provisionamento externo. Elegibilidade de domínio não concede acesso; ATIVO
cadastral não ativa conta, INATIVO permanece inelegível. Logs PostgreSQL e segurança
produtiva continuam pendentes. Sem builds/testes/scans locais, push ou deploy.

### Revisão e validação local do Bloco06 — 13/12/2026

Após o run `49147972158`/`6bec67b` (369 testes aprovados e um erro de integração, conforme mentor), os dois AdminClients de teste receberam `request.timeout.ms=5000` e `default.api.timeout.ms=10000` (`05c7709`). O timeout total da API não pode ser inferior ao timeout de requisição. As JVMs independentes do harness têm limites explícitos de recursos e temporários no diretório do executor (`bf557b5`), sem herdar credenciais/ambiente do CI. A asserção de rastreamento agora exige o traceId no log do listener, além dos logs do produtor.

Validação própria executada com JDK21, sequencialmente e com memória monitorada: `test-compile`, `test` e `clean verify` nos dois serviços; preparação do classpath e `clean verify` do harness conforme workflow. Resultado final: **349 testes do colaborador-service (215 unitários/slices e134 integração), 21 do identidade-service (10 unitários e11 integração) e1 distribuído**, zero falhas, erros ou ignorados. O harness comprovou cadastro→Outbox→Kafka→conta/Inbox em aplicações/bancos separados, repetição idempotente, offsets e encerramento dos processos. A identidade foi revalidada após reforçar a asserção de W3C.

Relatórios combinados JaCoCo locais: colaborador **95,74% linhas /79,05% branches**; identidade **95,80% linhas /69,12% branches**. HTML e XML em `<serviço>/target/site/jacoco/`; relatórios de testes em `target/surefire-reports/` e `target/failsafe-reports/`, incluindo este último no harness. Não equivalem às métricas Sonar remotas. Schemas equivalentes, XML/YAML, scripts shell, actionlint1.7.12 e git diff --check aprovados. [Evidências e comandos](docs/08-PROGRESSO.md).

Nenhum Docker Build, Trivy ou Sonar executado localmente. **Pronto para push pelo usuário quanto às validações locais; M03.02 continua EM ANDAMENTO até aprovação integrada do GitHub Actions.** Segurança produtiva, logs do servidor PostgreSQL, retry/DLT/quarentena, convites e ativação permanecem pendentes. Nenhum endpoint administrativo foi ativado, nenhuma migration anterior ou dependência foi alterada nesta revisão.

### Encerramento M03.02 — aprovação integrada

Mentor confirmou `16032bc19373d792e64fdcc8ae3f2621ffa7b982`, run `49150730669`, tentativa1 SUCCESS:371 testes (349 cadastrais,21 identidade,1 distribuído), zero falhas/erros/ignorados; Docker dos dois serviços, Trivy e Sonar Quality Gate aprovados. M03.02 CONCLUÍDA; M03.03 EM ANDAMENTO. Aprovação do estado integrado, sem atribuir execução individual a cada commit. Conta pendente não equivale a ativação/autenticação/autorização; histórico das falhas e correções preservado.

### M03.03 — Resiliência Kafka, DLT e recuperação

O identidade-service classifica falhas por tipos/códigos seguros e usa DefaultErrorHandler:
tentativa inicial +3 retries transitórios (1/2/4s, teto5s); permanentes seguem para
quarentena. Cada entrega tem nova transação; causa SQL/payload não chega ao logger Kafka.
Após commit da quarentena, envia DLT somente com metadados, espera ACK e confirma
estado no PostgreSQL antes de permitir offset. Duplicatas preservam ocorrência/eventId;
sem exactly-once PostgreSQL/Kafka. Pendências por pessoa não alteram conta/fences;
agregados saudáveis continuam quando seguro. Chave ambígua ou material inseguro
suspende duravelmente a partição. Material permitido é imutável e limitado a64KiB;
JSON duplicado/trailing é rejeitado e campos adicionais do leitor continuam tolerados
na operação normal, sem retenção indiscriminada de dados desconhecidos.

Recuperação pelo profile exclusivo `recuperacao`, sem web/listener, sob autorização
externa IAM/OS; responsável declarado é metadado de auditoria, não autenticação.
Reutiliza Conta/Inbox, UUID original e locks por pessoa; não edita payload/fences.
Valida material/hash antes de liberar partição; após liberação, reiniciar a aplicação
consumidora sem resetar offsets. Conflitos irresolúveis v1 permanecem bloqueados.
[Procedimento operacional](docs/09-OPERACAO.md), [decisão](docs/adr/ADR-022-kafka-quarentena-e-recuperacao.md).
Métricas sem labels pessoais e alertas sanitizados limitados por código; nenhum
endpoint Actuator adicional, dependência, workflow ou Dockerfile alterado neste bloco.

Validação própria: **410 testes aprovados**, zero falhas/erros/ignorados (349 cadastrais,
60 identidade e1 distribuído). Suíte completa dos dois serviços e fluxo real entre
aplicações/bancos independentes aprovados. Relatórios em `<serviço>/target/surefire-reports/`,
`target/failsafe-reports/`, `target/site/jacoco/{index.html,jacoco.xml}`; harness em
`integration-tests/target/failsafe-reports/`. Métricas locais JaCoCo não são resultado Sonar.
[Comandos, cobertura e limitações](docs/08-PROGRESSO.md). Docker Build, Trivy e Sonar
continuam exclusivos do GitHub Actions. Sem autenticação/ativação/convites produtivos;
proteção dos logs PostgreSQL, controles IAM/infraestrutura e revisão de retenção
permanecem requisitos antes da publicação. M03.04 não iniciada.

### Correção Sonar da recuperação Kafka — item111

Run49181561630/ea5042e:410 testes, Docker e Trivy aprovados; Quality Gate FAILED,
conforme mentor. Corrigidos Consumer/try-with-resources, laço redundante e asserção
explícita do teste de contrato consultado na API pública. Validação local:413 testes
sem falhas/erros/ignorados, incluindo3 regressões novas e harness distribuído.
O encerramento operacional admite até30s de limpeza nativa, leitura mantém15s.
Reanálise Sonar e CI pendentes; M03.03 EM ANDAMENTO. Sem push/M03.04.

### Encerramento M03.03 e início do Bloco08

Mentor confirmou d7dcda0d9079d63aabbed1abc1a05ecb18ca64ab/run49183866657 tentativa1 SUCCESS:413 testes (349 cadastrais,63 identidade,1 distribuído), zero falhas/erros/ignorados, Docker Build, Trivy e Sonar Quality Gate aprovados. Aprovação integrada, sem atribuir execução individual aos commits. M03.03 CONCLUÍDA; M03.04 EM ANDAMENTO. Provisionamento pendente não equivale a ativação/autenticação/autorização. Bloco08 autorizado nos incrementos112–122, com validações locais sequenciais, sem push/M03.05/M04.

### M03.04 — Credenciais, convite SMTP e ativação interna

Identidade grava Inbox/Conta/token/fila/auditoria na mesma transação. Elegibilidade exige conta pendente, cadastroATIVO e ausência de restrições/quarentena, inclusive RECUPERANDO. Só recuperação concluída emite convite. Reentrega não duplica. BCrypt{bcrypt}/custo12, mínimo15 pontos de códigoUnicode e máximo72bytes UTF-8 sem trim/truncamento; lista local100mil SecLists/MIT. Token256bits, SHA-256,24h, uso único e revogação atômica. Material temporário AES-256-GCM com chave externa versionada/AAD; nunca token em claro no banco.

Fila persistente com SKIP LOCKED/lease/fencing e4 tentativas máximas; JavaMailSender fora da transação, confirmaçãoSMTP antes do estadoENVIADO e limpeza lógica de cifra. Janela pós-aceitação pode duplicar o mesmo convite. Ativação não cria sessão/JWT, não remove fences/restrições nem muda papel/situação. Reenvio interno genérico revoga convites anteriores. APIs públicas continuam indisponíveis; controlesM04 permanecem pendentes.

Configuração externa obrigatória: PORTAL_CONVITES_CHAVE (Base64 de32bytes), PORTAL_CONVITES_VERSAOCHAVE, PORTAL_CONVITES_ORIGEM e PORTAL_CONVITES_REMETENTE; SMTP_HOST/PORT/USERNAME/PASSWORD e flagsTLS/autenticação. Produção exige HTTPS e SMTP autenticado/TLS. Para Mailpit local, profiledev, origemloopback e PORTAL_CONVITES_LOCAL=true são explícitos; SMTP_PORT=1025, SMTP_AUTH/SMTP_STARTTLS/SMTP_STARTTLS_REQUIRED=false somente nesse ambiente. Não versionar chaves/credenciais. [Runbook e rotação](docs/09-OPERACAO.md), [ADR-023](docs/adr/ADR-023-credenciais-convites-e-notificacoes.md).

457 testes aprovados localmente, zero falhas/erros/ignorados:349 cadastrais,107 identidade,1 distribuído. Harness comprova reinício/fila durável e fluxo completo até SMTP/Mailpit e ativação interna, sem endpoint de bypass. [Evidências/cobertura](docs/08-PROGRESSO.md). Inbox/fences preservados; proteção dos logsPostgreSQL, IAM/gestão de chaves, backups e retenção antes de produção continuam pendentes. Sem envio real externo, login, JWT, SES ou frontend.

### Encerramento M03.04 — evidência do mentor

a350472f66093ab578cb92c8fc86b47dc934d1b0/run49195227527 tentativa3 SUCCESS:457 testes (349 cadastrais,107 identidade,1 distribuído), zero falhas/erros/ignorados; Docker dos dois serviços, Trivy, Sonar Quality Gate e cacheMaven aprovados. Tentativas1/2 falharam exclusivamente por HTTP429 na resolução Maven Central; terceira passou sem mudança de código. M03.04 CONCLUÍDA; M03.05 EM ANDAMENTO, Bloco09 autorizado. M03/M04 não encerrados/iniciados por inferência.

### M03.05 — Bootstrap seguro e continuidade administrativa

Bootstrap exclusivo/sem web por ApplicationRunner; configuração pessoal em arquivo protegido, HMAC externo/versionado, controle único V6 e replay permanente. Cadastro de gerente, Outbox, controle e auditoria são atômicos. Não há senha inicial ou recuperação de acesso por novo bootstrap. [Runbook](docs/09-OPERACAO.md) e [ADR-024](docs/adr/ADR-024-bootstrap-e-continuidade-administrativa.md).

Identidade V10 serializa operações administrativas por organização→pessoa e preserva pelo menos um gerente apto nas restrições controladas; contenções técnicas mantêm fail-closed. Ativação e recuperação seguem ordem compatível. Nenhum endpoint novo.

Validação própria:488 testes (cadastro223+145, identidade49+69, harness2), zero falhas/erros/ignorados. JaCoCo:cadastro95,49% linhas/76,32% branches; identidade95,00%/72,84%. Harness comprova bootstrap real→worker normal→Kafka→Conta/Inbox→Mailpit→ativação/gerente apto e replay sem duplicação. RAM disponível mínima1121MiB, sem interrupção. Compose somente estático; execução containerizada/IAM/RBAC/Kubernetes e logsPostgreSQL produtivos pendentes. Docker Build/Trivy/Sonar serão validados noCI. M03.05 eM03 permanecem EM ANDAMENTO até aprovação remota; sem push ouM04 pelo agente.

### Bloco 10A — Fundação da persistência de sessões

Identidade-service: V11 adiciona sessões por conta e histórico de refresh tokens por hash SHA-256 único, com limites temporais e integridade referencial. Records internos e repository JDBC transacional seguem os padrões existentes. Não há geração/rotação de tokens, login, JWT, revogação por serviço ou endpoints. M04.01 permanece EM ANDAMENTO; validação completa dos dois serviços e harness obrigatória ao final desse incremento. Este sub-bloco não libera push nem autoriza o Bloco 10B.

### Bloco 10B — Autenticação interna de credenciais

Spring Security Core7.1.3 gerenciado pelo Boot, UserDetailsService no primário, authorities do papel persistido e AuthenticationManager/DaoAuthenticationProvider usando o encoder existente. V12 adiciona revisão de credencial para futura revalidação sem retornar hash. Falhas de credenciais são genéricas; indisponibilidade nega acesso e permanece distinguível internamente. Nenhuma segurança HTTP, sessão ou emissão de tokens implementada. Validação integrada completa dos dois serviços/harness continua obrigatória ao final da M04.01; não há liberação para push neste sub-bloco.


### M04.01 — Núcleo interno de autenticação e sessões

Core/JOSE7.1.3 e Nimbus10.9.1, RSA externo protegido e JWKS público interno, Access JWT RS256 e refresh opaco256bits. Sessões PostgreSQL revalidam conta/credencial sob locks; rotação atômica, reuse detection com revogação commitada, revogação individual/global, integração com restrições/quarentena e auditoria sem credenciais. Prazos iniciais5min/7dias/30dias. V13 preserva histórico e invalida sessões legadas sem prova; revisão global impede reutilizar snapshots após substituição da credencial.

Validação local:549 testes, sem falhas/erros/ignorados; harness real inclui autenticação→JWT→refresh→revogação e persistência após reinício. JaCoCo cadastro95,49% linhas/76,32% branches; identidade96,04%/73,88%. [ADR-025](docs/adr/ADR-025-autenticacao-jwt-sessoes-e-refresh.md), [progresso](docs/08-PROGRESSO.md) e [configuração/rotação de chaves](docs/09-OPERACAO.md). M04.01 permanece EM ANDAMENTO até CI. Não há endpoints de autenticação/JWKS, autorização HTTP produtiva ou M04.02 implementada. Access token revogado ainda exige a futura consulta autoritativa nos serviços protegidos.

### Encerramento M04.01

Mentor confirmou e8feff8/run49433447509/job152164173100 SUCCESS:549 testes (223+145 cadastro,68+111 identidade,2 harness), zero falhas/erros/ignorados, Docker Build dos serviços, Trivy e Sonar Quality Gate PASSED; S2119 corrigido. M04.01 CONCLUÍDA; M04.02 inicia somente pela fundação de clientesOAuth2. Endpoints e segurança HTTP permanecem pendentes. Histórico da reprovação anterior preservado no progresso.


### Bloco11A — Fundação persistente de clientes OAuth2

Authorization Server7.1.3 oficial gerenciado pelo BOM, sem starter ou endpoints. V14 preserva o schema JDBC oficial com TIMESTAMPTZ, client ID único, hashBCrypt e habilitação explícita (default bloqueado). ClientesServico usa escrita/mapper oficiais; não cria conta ou sessão de usuário, cliente produtivo padrão, token ou JWKS HTTP. Commons Logging1.3.6 direto preserva a API já presente no baseline diante da exclusão transitiva do artefato oficial.

Validação local da identidade:69 unitários+52 integrações focadas, zero falhas/erros/ignorados; não é reexecução completa dos549 casos aprovados remotamente. [ADR-026](docs/adr/ADR-026-authorization-server-e-clientes-de-servico.md) em implementação; [progresso](docs/08-PROGRESSO.md) e roteiro154–157. BLOCO11A CONCLUÍDO localmente, novo CI pendente; M04.02 EM ANDAMENTO. Bloco11B não iniciado.

### M04.02 — Authorization Server e comunicação interna implementados

Spring Authorization Server oficial7.1.3 emite JWT de serviço RS256 pelo POST `/oauth2/token`, somente Client Credentials/Basic e scopes registrados. GET `/oauth2/jwks` expõe apenas chaves públicas existentes. V14 registra clientes; V15 mantém revisão global que invalida tokens em bloqueio, rotação e alteração de permissões, inclusive após reabilitação. Nenhum Bearer de serviço é persistido.

POST `/internal/v1/sessoes/validacao` exige token de serviço atual, audiência `portal-internal`, cliente autorizado e scope `sessoes:validar`. Consulta o primário sem cache positivo. O colaborador-service utiliza OAuth2 Client oficial, HTTP Service Client/RestClient e token reutilizável; Resilience4j oferece circuito, bulkhead, retry limitado e orçamento total, sem fallback autorizador. Não há segurança HTTP geral de negócio, login público, Gateway ou M04.03 implementados.

Validação local final: **600 testes**, zero falhas, erros ou ignorados: cadastro 245 unitários + 145 integrações; identidade 73 unitários + 135 integrações; harness2. Não somados testes focados/repetidos. JaCoCo cadastro 95.79% linhas/78.33% branches; identidade 96.07%/72.46%. RAM disponível mínima 1678MiB; swap livre mínima 7202MiB; nenhuma interrupção por recursos. Confirmação remota do novo estado ainda pendente.

[ADR-026](docs/adr/ADR-026-authorization-server-e-clientes-de-servico.md), [operação](docs/09-OPERACAO.md), [progresso](docs/08-PROGRESSO.md), roteiro161–180. Docker Build, Trivy e SonarQube somente no próximo GitHub Actions. Sem push pelo agente.

### Encerramento integrado da M04.02

Mentor confirmou57538b2/workflow49672820889/job153001200972 SUCCESS:604 testes (245+145 cadastro,74+138 identidade,2 harness), zero falhas/erros/ignorados, Docker Build, Trivy e Sonar PASSED; S4502 corrigidas. M04.02 CONCLUÍDA; M04.03 inicia pela fundação criptográfica, sem liberação de APIs ou autorização de usuário completa. Limites produtivos anteriores preservados.

Bloco12C: autenticação JWT/sessão conectada às cadeias HTTP dos dois serviços, com erros401/403/503 sanitizados, contexto stateless e CSRF nativo. Negócios continuam deny-all; controllers cadastrais fora do scan.15 novos casos HTTP e168 testes focados totais aprovados localmente, sem equivaler a validação integrada. RBAC/titularidade e liberação de APIs seguem pendentes. Sem push ou início do12D.


### 12C.1 — biblioteca técnica compartilhada (PR#1, validação pendente)

A decisão anterior de duplicação das classes técnicas foi revisada no ADR-027. A partir deste incremento, instalar o JAR comum antes dos builds independentes:

```bash
./colaborador-service/mvnw -B -f portal-security-common/pom.xml clean install
(cd colaborador-service && ./mvnw -B clean verify)
(cd identidade-service && ./mvnw -B clean verify)
```

Para builds de imagem, usar a raiz do repositório (substitui as instruções históricas de contexto por serviço):

```bash
docker build -f colaborador-service/Dockerfile -t colaborador-service:local .
docker build -f identidade-service/Dockerfile -t identidade-service:local .
```

CI inclui a cobertura comum via merge JaCoCo. Sem nova aplicação, sem mudança de contrato, sem exclusões Sonar. M04.03 em andamento; 12D/12E/12F pendentes.


### M04.03 — consolidação 12F (PR#1)

12A–12E aprovados no CI do commit `fa8ffe8`, com 664 testes, Docker, Trivy e Sonar. O incremento12F amplia o harness real para autenticação JWT de usuário, titularidade, negação HTTP nos dois serviços e revogação; não publica os controllers. Validação integral do novo estado pendente. M04.04 Gateway ainda não iniciada.


### Aprovação integral da M04.03 — 16/12/2026

e88d07677b9661527a2cf476b9b9b7aadcdaeda4, run49880884056/job153715848594 SUCCESS: 664 testes (266+162 cadastro,84+150 identidade,2 harness), zero falhas/erros/ignorados; biblioteca comum, JaCoCo, Docker Build, Trivy e Sonar PASSED; Sonar PR#1:89,6% cobertura e 0% duplicação em código novo. Negócios permanecem deny-all até M05. M04.04 próxima; merge e CI da main ainda pendentes.


### M04.04 — Fundação do Gateway (13A)

PR#1 integrado por merge commit 6b36d199df600707de0325dd1d93a913f3049105; CI pós-merge run49938452533 SUCCESS. Histórico individual preservado.

Build independente: `./colaborador-service/mvnw -B -f api-gateway/pom.xml clean verify`. Imagem: `docker build -f api-gateway/Dockerfile -t api-gateway:local .`. Execução local em loopback porta8080 (configurável), sem rotas; somente health operacional. Gateway WebFlux com BOM Spring Cloud2025.1.5, sem dependência servlet. CI inclui testes, cobertura e imagem. Validação pendente; roteamento e segurança pública ainda não implementados.
