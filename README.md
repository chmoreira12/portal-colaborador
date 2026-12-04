# Portal do Colaborador

Plataforma corporativa educacional e de portfólio. A documentação normativa está
em [docs/](docs/01-VISAO-GERAL.md) e o estado verificável em
[08-PROGRESSO.md](docs/08-PROGRESSO.md).

A M01.02 foi concluída no commit `60e9977`. Existe a fundação do
`colaborador-service`, sem funcionalidades de negócio. A M01.03 está em
andamento, com a configuração local do PostgreSQL disponível. O serviço possui
build Maven independente; não há POM agregador na raiz.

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
`integration-test` e verifica o resultado em `verify`. Neste incremento há
somente `ColaboradorServiceApplicationIT`: ele inicia o contexto Spring com
`@SpringBootTest`, conecta ao PostgreSQL 18.7 via `@ServiceConnection`, confirma
JPA/Flyway disponíveis e executa SQL real. Consulte
`target/failsafe-reports/` para os resultados. `./mvnw test` isoladamente não
executa essa integração. Falta de Docker deve causar falha, sem pular o teste.

## Execução local

Disponibilize um PostgreSQL exclusivo para o serviço e forneça externamente
as variáveis Spring Boot abaixo, com valores do seu ambiente:

- `SPRING_DATASOURCE_URL`: URL JDBC do banco do colaborador-service.
- `SPRING_DATASOURCE_USERNAME`: usuário exclusivo desse banco.
- `SPRING_DATASOURCE_PASSWORD`: senha fornecida por mecanismo local protegido.

Não existem valores padrão de credenciais. Não versionar segredos nem incluí-los
em comandos compartilhados. O Spring Boot não carrega arquivos `.env`
automaticamente. Com as variáveis já disponíveis no processo:

```bash
./mvnw spring-boot:run
```

A aplicação escuta em `127.0.0.1:8080` por padrão. O Actuator expõe por HTTP
somente `GET /actuator/health`, sem componentes ou detalhes internos, e não
expõe endpoints por JMX. `SERVER_ADDRESS` permite configurar outro endereço
explicitamente quando o ambiente exigir.

Hibernate usa `ddl-auto=validate` e `open-in-view=false`; Flyway permanece
habilitado. Ainda não existem entidades ou migrações de negócio: não há script
artificial de schema e o Flyway pode informar ausência de migrações. O teste
utiliza banco descartável gerenciado pelo Testcontainers, sem depender das
variáveis de conexão local. O Testcontainers não utiliza o volume persistente
do Compose.

## PostgreSQL local — M01.03 em andamento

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

### Validação de acesso e isolamento — evidência pendente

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

### Validação de persistência — evidência pendente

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
O marcador permanece no banco local; sua eventual limpeza exige etapa própria.

Redis e Mailpit permanecem pendentes na M01.03. Profiles e evolução da
persistência (M01.04), Dockerfile e CI (M01.05) continuam nos incrementos
seguintes. A integração da M01.02 com Testcontainers não comprova o isolamento
ou a persistência deste Compose. Commits e pushes são realizados pelo usuário
após revisão.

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
