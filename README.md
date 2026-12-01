# Portal do Colaborador

Plataforma corporativa educacional e de portfólio. A documentação normativa está
em [docs/](docs/01-VISAO-GERAL.md) e o estado verificável em
[08-PROGRESSO.md](docs/08-PROGRESSO.md).

Nesta etapa (M01.02), existe somente a fundação do `colaborador-service`, sem
funcionalidades de negócio. O serviço possui build Maven independente; não há
POM agregador na raiz.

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
variáveis de conexão local. Nenhuma infraestrutura persistente é criada por
esta tarefa.

Compose (M01.03), profiles e evolução da persistência (M01.04), Dockerfile e CI
(M01.05) permanecem nos incrementos seguintes. Não há cobertura de código de
negócio aplicável nesta etapa. Commits e pushes dependem da revisão do mentor
e são executados pelo usuário.
