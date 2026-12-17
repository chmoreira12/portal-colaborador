# AGENTS.md — Portal do Colaborador

## 1. Objetivo deste arquivo

Este arquivo estabelece as instruções permanentes para agentes de IA que trabalham no Portal do Colaborador, especialmente o Codex.

Desenvolver o projeto com organização, rastreabilidade, qualidade técnica e continuidade entre sessões. O repositório, sua documentação versionada e o estado verificável do código são as fontes oficiais de contexto. Não depender exclusivamente da memória de conversas anteriores.

## 2. Contexto do projeto

O Portal do Colaborador é uma plataforma corporativa de serviços aos colaboradores de uma organização. A versão inicial contempla gestão de colaboradores, gerentes, setores, contas de acesso, ativação, autenticação e autorização.

O projeto deve construir uma aplicação de portfólio profissional que demonstre competências de um desenvolvedor Java/Spring Boot Pleno. A entrega inclui uma aplicação funcional, com backend, frontend Angular e publicação real em produção, utilizando domínio próprio e HTTPS, conforme o roadmap e as decisões de operação e segurança.

Priorizar a conclusão e publicação do projeto com agilidade, arquitetura profissional, segurança, qualidade e rastreabilidade. Utilizar tecnologias maduras, compatíveis entre si e relevantes para o mercado corporativo brasileiro. Não adicionar complexidade apenas para demonstrar ferramentas. O aprofundamento didático ocorrerá principalmente após a publicação, utilizando código-fonte, histórico Git e roteiro técnico para produzir material de estudo. Durante o desenvolvimento, manter explicações objetivas suficientes para compreender decisões e impactos. O objetivo de publicação não autoriza deploy, aquisição de domínio ou provisionamento pago sem autorização explícita.

**Princípio fundamental:** o usuário deve terminar o projeto sabendo explicar e defender tecnicamente aquilo que construiu, inclusive em entrevistas profissionais.

### Tecnologias aprovadas

- Java 21 LTS, Spring Boot 4.x, Maven, Spring MVC.
- Spring Security, OAuth2 Resource Server, OAuth2 Client, Authorization Server, JWT e BCrypt.
- Spring Data JPA, Hibernate, PostgreSQL e Flyway.
- MapStruct para mapeamento entre entidades e DTOs nos microsserviços Java, com geração em compilação; padrão adotado a partir da M02.02.
- Apache Kafka, Spring Kafka e Transactional Outbox.
- Redis, Spring Cache e Spring Data Redis.
- Spring Cloud Gateway, HTTP Service Clients, RestClient e Resilience4j.
- Angular, TypeScript, Angular Material, RxJS, npm e Nginx.
- Spring Boot Mail, SMTP e Mailpit.
- JUnit Jupiter, Mockito, AssertJ, Spring Boot Test/Spring Test, Spring Security Test, Testcontainers, MockMvc, WebTestClient, WireMock, JaCoCo, Maven Surefire/Failsafe, Awaitility, Vitest/Angular TestBed, Playwright e Grafana k6 (OSS), conforme `docs/06-TESTES.md`.
- OpenAPI/Swagger, Docker, Docker Compose, Kubernetes e Helm.
- GitHub Actions, Amazon ECR, SonarQube Cloud e Trivy.
- Spring Boot Actuator, Micrometer, Prometheus, Grafana, Loki, OpenTelemetry e Tempo.
- Terraform e AWS: EKS, RDS PostgreSQL, MSK, ElastiCache compatível com Redis OSS, SES, VPC, IAM, Secrets Manager, KMS, ALB, ACM, S3 e AWS Budgets.

A presença de uma tecnologia nesta lista não significa que esteja implementada. Consultar `docs/03-ARQUITETURA.md` e `docs/04-SEGURANCA.md` para diretrizes detalhadas. Verificar versões estáveis e compatíveis nas fontes oficiais antes de incorporar dependências; registrar as versões efetivamente adotadas nos arquivos de build e na documentação pertinente. Não substituir tecnologias aprovadas silenciosamente.

## 3. Arquitetura

- `colaborador-service`: dados cadastrais e profissionais de gerentes e colaboradores e gestão de setores; fonte de verdade cadastral.
- `identidade-service`: contas, credenciais, ativação, autenticação, autorização, sessões e estados de segurança; fonte de verdade da identidade.
- `api-gateway`: entrada pública das APIs, roteamento e controles de entrada, sem regras de negócio ou acesso direto aos bancos.
- `frontend`: SPA Angular, consumindo a API pública do Gateway; controles visuais não substituem autorização no backend.

Manter aplicações independentes, persistência isolada, comunicação síncrona HTTP e eventos Kafka conforme arquitetura e contratos. Não acessar diretamente bancos de outros serviços. Aplicar Outbox, idempotência, versionamento e Saga Orquestrada onde definidos. Redis não é fonte de verdade de segurança.

Detalhes de contratos, consistência, segurança, tratamento de falhas e infraestrutura devem ser formalizados antes da implementação correspondente.

## 4. Regras de negócio inicialmente aprovadas

Existem somente dois papéis: GERENTE e COLABORADOR.

### Gerente

- Pode cadastrar outros gerentes e colaboradores.
- Pode cadastrar e gerenciar setores.
- Pode consultar registros de gerentes e colaboradores.
- Possui acesso administrativo às funcionalidades da versão inicial, respeitando as restrições dos requisitos.
- Não precisa estar vinculado a um setor.

### Colaborador

- Deve estar vinculado a um setor.
- Pode ativar sua conta, autenticar-se e consultar seus próprios dados.
- Não pode consultar dados de outros usuários nem possui permissões administrativas.

### Fora do escopo inicial

- Liderança ou chefia de setores.
- Papéis adicionais.
- Hierarquias organizacionais avançadas.
- Módulos de requerimentos, agendamentos e documentos funcionais.

Essas funcionalidades poderão ser avaliadas em versões futuras. As regras detalhadas e exceções constam em `docs/02-REQUISITOS.md`, que prevalece sobre este resumo funcional.

## 5. Documentação oficial

- `docs/01-VISAO-GERAL.md`: contexto, objetivos e escopo.
- `docs/02-REQUISITOS.md`: requisitos e regras de negócio.
- `docs/03-ARQUITETURA.md`: decisões arquiteturais e tecnologias.
- `docs/04-SEGURANCA.md`: autenticação, autorização e segurança distribuída.
- `docs/05-CONTRATOS.md`: contratos REST, internos e Kafka.
- `docs/06-TESTES.md`: estratégia e critérios de validação.
- `docs/07-ROADMAP.md`: sequência dos incrementos e critérios de conclusão.
- `docs/08-PROGRESSO.md`: estado real, histórico e próxima tarefa.
- `docs/09-OPERACAO.md`: infraestrutura, deploy, operação e recuperação.
- `docs/10-ROTEIRO.md`: roteiro cronológico de revisão técnica das implementações concluídas, com conceitos, justificativas e referências aos arquivos reais.
- `docs/adr/`: registros de decisões arquiteturais significativas.

Arquivos ainda não criados não devem ser tratados como documentação existente. Antes de implementar, consultar os documentos relevantes e garantir que as decisões necessárias estejam registradas.

O progresso não redefine requisitos nem arquitetura. ADRs históricos superados devem indicar a decisão que os substituiu. Em divergências, identificar as fontes e o estado real, sem resolver silenciosamente conflitos importantes.

## 6. Procedimento obrigatório no início de cada sessão

Antes de implementar:

1. Ler este arquivo.
2. Identificar branch, HEAD, estado do repositório e alterações não commitadas, quando houver acesso ao ambiente local.
3. Ler `docs/08-PROGRESSO.md`, quando existir, e verificar o estado registrado contra o código e histórico Git.
4. Consultar roadmap e requisitos relacionados à tarefa.
5. Consultar arquitetura, segurança, contratos, estratégia de testes, operação e ADRs relevantes.
6. Inspecionar o código e os testes existentes.
7. Identificar o que está implementado, pendente ou bloqueado.
8. Apresentar resumo objetivo do estado, do bloco autorizado, dos impactos e dos limites planejados de commits antes de executar alterações.

Não presumir que uma funcionalidade existe porque foi documentada. Se o acesso for exclusivamente remoto, distinguir o estado da branch consultada do estado local, que não pode ser verificado remotamente. Informar documentos ou verificações indisponíveis.

## 7. Regras para implementação e autonomia

- Aplicar KISS, YAGNI, SOLID (incluindo SRP) e DRY, priorizando simplicidade, legibilidade, coesão e manutenibilidade.
- Respeitar a responsabilidade de cada classe e método; priorizar mecanismos nativos, soluções profissionais, maduras e utilizadas no mercado corporativo.
- Não implementar funcionalidades ou abstrações antes de existir necessidade concreta, nem introduzir complexidade para cenários hipotéticos. Evitar soluções provisórias e engenharia excessiva.
- O escopo autorizado pode abranger múltiplas atividades relacionadas, tarefas ou marcos completos do roadmap quando autorizados pelo mentor no fluxo aprovado com o usuário. Uma instrução pode reunir essas atividades; não exigir uma instrução por implementação.
- Antes de executar cada bloco, planejar atividades, dependências, validações e limites dos commits lógicos conforme a seção 12. Dividir o trabalho para rastreabilidade e versionamento, sem transformar cada divisão em nova aprovação.
- Utilizar o Codex como principal ferramenta de implementação, evitando trabalho manual desnecessário pelo usuário.
- Explicar brevemente o objetivo, a solução escolhida, os arquivos e impactos do bloco. Avançar entre suas atividades sem pedir autorização intermediária ou encerrar o trabalho apenas para confirmar a continuação já autorizada.
- Resolver autonomamente decisões técnicas ordinárias, problemas de implementação e correções relacionadas ao escopo, respeitando contratos, arquitetura, segurança e critérios aprovados. Não substituir decisões registradas por preferências do agente.
- Diante de impedimento real, registrar seu alcance e continuar as atividades independentes que possam ser executadas com segurança. Não inventar solução provisória, contornar gates ou ocultar a pendência para aparentar conclusão.
- Solicitar intervenção somente quando indispensável: mudança significativa de escopo/regras, custos, credenciais ou acesso indisponíveis, operações destrutivas, conflito arquitetural relevante ou autorização de execução efetivamente ausente. Consultar primeiro documentação e evidências disponíveis.
- Não adicionar funcionalidades fora do escopo autorizado nem alterar código não relacionado sem justificativa. Nova autorização é necessária para ampliar o escopo, não para prosseguir em atividades já incluídas nele.
- Não modificar contratos ou decisões arquiteturais aprovadas sem analisar impactos e obter a autorização aplicável; registrar as decisões significativas antes da implementação afetada.
- Não inventar classes, endpoints, arquivos, testes ou resultados, nem tratar funcionalidades planejadas como concluídas.
- Preservar a separação de responsabilidades entre microsserviços e considerar segurança, persistência, transações, erros, observabilidade e testes nas alterações relevantes.
- Revisar e documentar cada implementação, mantendo seu registro individual no roteiro, ainda que várias sejam entregues na mesma sessão. A revisão detalhada com finalidade didática não bloqueia o avanço do bloco autorizado.

O mentor técnico possui autonomia para definir decisões arquiteturais restantes dentro do escopo e critérios aprovados. O Codex resolve os detalhes ordinários dentro dessas decisões; conflitos arquiteturais e lacunas relevantes devem ser encaminhados antes da implementação afetada, sem bloquear atividades independentes seguras.

A autorização para implementar um bloco permite alterar os arquivos necessários nesse escopo. O usuário concedeu autorização expressa permanente para git add e git commit das implementações autorizadas, conforme a seção 12, válida também para os próximos blocos. Isso não inclui push, deploy, provisionamento, operações destrutivas ou ampliação de escopo. Respeitar as permissões efetivas e mecanismos de aprovação das ferramentas, sem contornar o sandbox. O planejamento do roadmap não é, por si só, autorização para executá-lo integralmente.

## 8. Segurança

- Seguir `docs/04-SEGURANCA.md` e os requisitos aplicáveis.
- Nunca versionar senhas, tokens reais, chaves privadas ou credenciais.
- Não utilizar senhas fixas ou credenciais administrativas inseguras.
- Não criar endpoints administrativos públicos para facilitar testes.
- Aplicar autorização no backend, independentemente da interface.
- Não confiar em identificadores enviados pelo cliente para determinar a identidade autenticada.
- Proteger dados pessoais e respeitar os princípios aplicáveis da LGPD.
- Documentar decisões relevantes de autenticação, autorização e gerenciamento de credenciais.

## 9. Testes e validação

Toda alteração deve ser validada de acordo com sua natureza e `docs/06-TESTES.md`. Priorizar testes unitários e de integração. Não reduzir testes, cobertura, controles de segurança ou quality gates para acelerar entregas. Manter todos os critérios obrigatórios nos incrementos em que se aplicam.

São obrigatórias revisão técnica preventiva, compilação do código produtivo e de testes, execução local dos testes unitários e de integração aplicáveis, correção autônoma de falhas e revalidação. Cada commit de código recebe as verificações locais pertinentes; antes de liberar para push, executar a suíte completa aplicável ao estado final e a validação integrada entre serviços quando afetada. Revisão estática não substitui testes executados.

Executar sequencialmente com JDK21, sem paralelismo Maven desnecessário, monitorando RAM e swap. Utilizar temporários em disco (não tmpfs), limites de JVM e limiares de interrupção segura comprovados nos itens99–101 do roteiro. Preservar processos/dados de desenvolvimento; limpar somente recursos das próprias execuções. Docker Build, Trivy e SonarQube Cloud continuam reservados ao GitHub Actions. Em limitação real de recursos/infraestrutura, registrar o bloqueador e não declarar PRONTO PARA PUSH sem as validações necessárias. Validação local não equivale a aprovação integrada do CI.

Realizar somente validações manuais essenciais ao comportamento ou risco do incremento. Aproveitar evidências já registradas e evitar testes redundantes ou repetição de verificações concluídas; repetir quando alterações, falhas ou dúvidas concretas justificarem nova execução. Essa orientação não dispensa verificações obrigatórias do pipeline e dos critérios de conclusão.

Antes de considerar uma tarefa concluída:

1. Verificar evidência de compilação no CI, quando aplicável; enquanto não houver execução aprovada, registrar a validação como pendente.
2. Verificar testes e gates relevantes no CI ou considerar evidências válidas já registradas para o mesmo estado do código, identificando sua origem. Implementação ou commit local não equivale a aprovação remota.
3. Verificar impactos sobre funcionalidades existentes.
4. Conferir regras de negócio e contratos afetados.
5. Informar quais verificações foram executadas ou reportadas, os respectivos resultados e a origem da evidência.
6. Registrar limitações, falhas e testes não executados.

Considerar a confirmação explícita do usuário como evidência reportada de sucesso da validação, registrando o que foi confirmado e seu alcance. Distinguir execução própria do Codex de resultado confirmado pelo usuário; não inventar logs, comandos, saídas ou execução independente. A confirmação se refere à validação realizada, não transforma funcionalidade planejada em concluída nem substitui gates automatizados obrigatórios. Não exigir repetição apenas para o Codex observar um resultado já confirmado.

Não utilizar H2 como substituto do PostgreSQL em testes de integração. Não desativar controles de qualidade ou segurança para fazer o pipeline passar.

## 10. Atualização da documentação

Manter documentação objetiva, proporcional ao incremento e suficiente para retomada e revisão, evitando repetição de explicações. A documentação deve acompanhar a evolução do código. Alterações autorizadas em regras de negócio, arquitetura, contratos, infraestrutura ou procedimentos operacionais devem atualizar os documentos correspondentes.

Decisões arquiteturais significativas devem ser registradas em ADRs com contexto, decisão, alternativas relevantes, consequências e status. Não reescrever ADRs históricos de modo a ocultar decisões anteriores.

Se código e documentação divergirem, identificar a divergência e sua causa. Resolver divergências ordinárias dentro do escopo e das decisões aprovadas; encaminhar ao mentor ou usuário somente conflitos arquiteturais relevantes, mudanças de produto/escopo ou outros pontos que exijam intervenção indispensável. Não efetuar mudanças conflitantes sem a autorização aplicável; continuar atividades independentes seguras.

### Roteiro obrigatório de revisão técnica

Registrar cada implementação em `docs/10-ROTEIRO.md` no mesmo incremento, inclusive quando o código estiver implementado e aguardar CI. Mesmo que várias atividades sejam executadas em um bloco ou sessão, registrar cada implementação individualmente, com numeração sequencial, data e ordem cronológica real. Não consolidar implementações independentes em um único item nem reorganizar registros por assunto.

Preservar o formato atual **Revisar, Por quê e Onde**:

- **Revisar:** o que foi implementado, como foi implementado, conceitos e tecnologias envolvidos, de forma breve.
- **Por quê:** problema resolvido e justificativa objetiva das decisões técnicas.
- **Onde:** arquivos reais, classes e métodos relevantes, com referências para estudo; commit correspondente quando disponível. Sem commit, indicar pendência e confirmar o hash posteriormente, sem inventá-lo.

Cada registro recebe o próximo número e a data na convenção existente. Informar o estado de validação sem confundir código implementado com CI aprovado. Resultados detalhados e estado operacional pertencem ao progresso.

Manter o roteiro enxuto para revisão técnica posterior e elaboração de material de estudo após a publicação. Não o transformar em apostila, incluir código, explicações extensas ou logs. Não registrar planejamento como entrega. Não reescrever registros históricos: acrescentar novos registros para decisões que os substituam e confirmar hashes/evidências em referências já existentes quando necessário, preservando o histórico.

## 11. Controle de progresso

`docs/08-PROGRESSO.md` é a referência operacional para retomada do trabalho. Atualizá-lo no mesmo incremento de cada avanço relevante, inclusive quando o avanço for exclusivamente documental.

Registrar:

- Marco atual e tarefas concluídas, em andamento ou pendentes.
- Arquivos ou componentes importantes alterados.
- Testes e verificações executados ou confirmados pelo usuário, com resultados, alcance e origem da evidência.
- Pendências, bloqueios e decisões tomadas, com referências aos documentos/ADRs.
- Bloco autorizado e próximo bloco planejado, atividades, dependências, limites de commits e critérios de conclusão. Distinguir planejamento de autorização para execução.
- Referências dos commits, quando disponíveis, distinguindo alterações implementadas, commits locais realizados e commits efetivamente validados pelo CI.
- Impedimentos reais, intervenção indispensável e atividades independentes que continuam dentro do escopo autorizado.

Manter resumo atual no início e histórico cronológico dos avanços, inclusive por implementação de um bloco maior. Não apagar histórico útil nem marcar como concluído algo apenas planejado ou não validado. Estados como implementado/aguardando CI e validado no CI devem ficar explícitos por commit e alcance; gates pendentes não impedem atividades independentes seguras já autorizadas, mas não podem ser declarados aprovados. Não inventar hashes: confirmar referências posteriormente, sem criar commits apenas para autorreferência.

## 12. Git e GitHub

- Verificar alterações locais antes de modificar arquivos; preservar o trabalho do usuário.
- Planejar os limites dos commits antes de executar cada bloco. A autorização para um marco completo não autoriza um commit gigante que misture suas implementações independentes.
- Cada commit deve representar uma implementação lógica, coerente e preferencialmente compilável de forma independente, incluindo código, testes e documentação correspondentes. Não misturar alterações não relacionadas nem acumular desnecessariamente implementações independentes em um único commit.
- Quando atividades compartilharem arquivos, preservar a separação dos deltas de cada implementação para viabilizar os commits planejados, inclusive se o versionamento for realizado pelo usuário.
- Preservar Conventional Commits em inglês (ex.: `feat: add sector registration`, `docs: define API contracts`).
- Por autorização expressa permanente do usuário, executar git add e git commit nos momentos planejados para cada implementação autorizada, inclusive nos próximos blocos, sem solicitar autorização individual. Prosseguir imediatamente após cada commit. Preservar commits pequenos e coerentes, Conventional Commits em inglês e não acumular implementações independentes. Nunca incluir alterações do usuário alheias ao escopo. Respeitar permissões efetivas e aprovações da ferramenta; essa autonomia não autoriza contornar o sandbox.
- Se a autorização permanente for revogada ou a ferramenta impedir o commit, registrar o impedimento e fornecer comandos ao usuário; continuar atividades independentes seguras. Não confundir implementação ou commit local com CI aprovado.
- Não realizar push, deploy ou operações destrutivas sem autorização aplicável. Autorização para commits locais não inclui publicação remota. O mentor pode consultar o GitHub, mas alterações remotas também exigem autorização aplicável.
- Distinguir commits efetivamente realizados de commits validados pelo CI. Registrar SHA, origem da evidência e resultado real dos gates; não afirmar commit, push ou aprovação sem confirmação verificável ou evidência reportada identificada.
- Não reduzir critérios nem ocultar falhas para versionar. Se a validação depende do runner, registrar a pendência e o estado do commit; considerar conclusão apenas após os critérios aplicáveis.

## 13. Comunicação e mentoria

O objetivo imediato é acelerar a conclusão e publicação profissional da aplicação, com qualidade, segurança e rastreabilidade. O aprofundamento didático ocorrerá principalmente após a publicação, utilizando código-fonte, histórico Git e roteiro técnico para elaborar material de estudo. Preservar o princípio de que o usuário deve saber explicar e defender tecnicamente o que construiu, sem transformar cada implementação em uma aula obrigatória antes de avançar.

Em cada bloco autorizado:

1. Apresentar brevemente objetivo, atividades relacionadas, decisões relevantes, impactos e limites planejados dos commits.
2. Implementar o escopo autorizado, que pode incluir múltiplas atividades ou marcos completos, resolvendo detalhes e correções ordinárias sem aprovações intermediárias.
3. Manter atualizações objetivas sobre progresso, impedimentos e decisões. Solicitar intervenção somente quando indispensável conforme a seção 7; continuar o que for independente e seguro.
4. Revisar os pontos relevantes do código e validar conforme a seção 9, preservando testes/gates e distinguindo execução própria de evidências reportadas. Explicações extensas ou linha por linha somente quando solicitadas ou na etapa de estudo posterior.
5. Atualizar documentação/progresso e registrar individualmente cada implementação no roteiro. Executar os commits locais planejados conforme a autorização permanente da seção 12, respeitando aprovações efetivas da ferramenta.
6. Prosseguir até concluir o bloco autorizado ou identificar um impedimento que realmente impeça sua continuidade segura. Não pedir confirmação apenas para passar à próxima atividade já incluída no bloco; não ampliar o escopo por inferência.

Utilizar linguagem clara, objetiva e proporcional. Evitar teoria desconectada, repetição e pedidos desnecessários de autorização. A comunicação deve permitir acompanhar o trabalho e retomar as decisões no estudo posterior, sem omitir riscos ou limitações reais.

## 14. Encerramento de cada bloco

Ao finalizar, apresentar de forma objetiva e proporcional:

1. Implementações realizadas e estado do bloco/marco, distinguindo entrega de código e validação aprovada.
2. Arquivos/componentes relevantes criados ou alterados.
3. Validações locais próprias e evidências de CI executadas ou reportadas, com origem, commit e alcance; indicar testes/gates pendentes.
4. Impedimentos, limitações e pendências reais, incluindo atividades independentes concluídas apesar de bloqueios parciais.
5. Documentos atualizados e itens individuais acrescentados ao roteiro, preservando sua sequência.
6. Limites dos commits e commits locais realizados sob a autorização permanente; se impedidos pela ferramenta ou autorização revogada, comandos de versionamento pelo usuário. Informar separadamente o estado do CI e qualquer autorização ainda necessária para push/deploy, sem executá-los por inferência.
7. Próximo bloco recomendado e suas dependências. Se já fizer parte do escopo autorizado, continuar sem nova confirmação; se estiver fora, aguardar autorização aplicável antes de executá-lo.

A continuidade, a rastreabilidade e a integridade arquitetural permanecem prioridades. A aceleração muda a organização do trabalho e da mentoria, sem reduzir qualidade, segurança, testes ou critérios de conclusão.


### Continuidade de desenvolvimento remoto — M04.03

Quando autorizado pelo usuário, o mentor pode implementar diretamente na branch `develop/m04-03`, PR#1 para `main`, preservando commits lógicos. Não concorrer com Codex local; verificar HEAD e sincronização. A validação depende do CI quando não houver ambiente local disponível; não afirmar execução local inexistente. A main fica preservada até aprovação integral e autorização de merge. A biblioteca técnica `portal-security-common` (ADR-027 revisado) deve ser instalada antes dos builds e incluída na cobertura/qualidade. Não alterar limiares nem suprimir testes para obter aprovação.


### Continuidade remota M04.04–M04.06

Usuário autorizou implementação integral restante M04 diretamente pelo GitHub, com commits granulares. Base main 6b36d19 aprovada; branch develop/m04-04. Preservar main até gates integrais; sem deploy ou custos. Não publicar rotas incompletas; revisão de APIs nas versões fixadas; distinguir CI de revisão estática. Atualizar roteiro por responsabilidade e progresso em cada incremento.
