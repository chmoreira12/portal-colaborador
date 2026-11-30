# Portal do Colaborador — Progresso e continuidade

**Versão-alvo:** 1.0  
**Última atualização:** 2026-11-29  
**Repositório:** https://github.com/chmoreira12/portal-colaborador  
**Branch de referência:** `main`  
**Último commit remoto verificado nesta revisão:** `4febb55ae776d8d51414949ba11996646b706ef6` — `docs: consolidate architecture decision records`.

## 1. Estado atual e próxima ação

| Item | Estado |
|---|---|
| Marco atual | M00 — Base documental e prontidão; revisão aprovada, aguardando versionamento final |
| Última tarefa concluída e versionada | M00.04 — 13 ADRs iniciais e índice (`4febb55`) |
| Tarefa atual | M00.05 — registrar revisão final de prontidão e ajustes editoriais |
| Situação de M00.05 | Revisão remota e local concluídas em 2026-11-29; fechamento documental preparado, commit/push ainda não confirmados |
| Próxima tarefa após confirmação | M01.01 — verificar ambiente local e definir versões compatíveis |
| Desenvolvimento de código | Não iniciado: árvore versionada contém exclusivamente documentação e `.gitignore` |
| Testes, CI/CD e deploy | Não executados nem validados |
| Impedimento atual | Nenhum conflito crítico identificado para M01; confirmar versionamento deste fechamento antes de iniciar |

### Próxima tarefa concreta — M01.01

- Confirmar o commit de fechamento M00.05 e verificar novamente branch/HEAD/estado local antes da tarefa.
- Solicitar ao usuário a saída de `java -version`, `javac -version`, `git --version`, `docker --version`, `docker compose version`, `docker info` e `mvn -version`. Se Maven global estiver ausente, avaliar a necessidade real diante do Maven Wrapper aprovado. Não instalar nem alterar o ambiente sem autorização.
- Conferir Java 21 LTS e compatibilidade de Spring Boot 4.x, Spring Cloud, Maven e dependências aplicáveis com fontes oficiais atualizadas. Selecionar versões estáveis exatas, inclusive BOMs, sem introduzir versões preview/RC/snapshot ou tags flutuantes. Validar bibliotecas conforme forem incorporadas; não antecipar versões de Angular ou AWS sem necessidade.
- Registrar ferramentas observadas, resultados, versões escolhidas, referências oficiais, eventuais limitações e próxima tarefa em `08-PROGRESSO.md`. Fixar as versões nos builds no momento da criação dos projetos. Não declarar build/teste aprovado sem execução.
- Critério de conclusão: ambiente Java/Git/Docker/Compose verificado e utilizável, estratégia Maven Wrapper definida, compatibilidade das versões necessárias ao primeiro serviço fundamentada, pendências resolvidas ou explicitadas. Próxima tarefa: M01.02, inicializar `colaborador-service` conforme roadmap, em incremento autorizado.

A conclusão de M00 é condicionada apenas à confirmação do versionamento final desta atualização e dos ajustes editoriais. Nenhuma autorização para executar o Codex, alterar arquivos diretamente, provisionar infraestrutura ou iniciar deploy decorre deste registro.

## 2. Inventário documental

| Documento | Estado nesta revisão |
|---|---|
| `AGENTS.md` | Versionado; instruções de autonomia, mentoria e execução |
| `01-VISAO-GERAL.md` | Versionado; escopo e finalidade |
| `02-REQUISITOS.md` | Versionado; RF-001 a RF-021 |
| `03-ARQUITETURA.md` | Versionado; arquitetura alinhada a frontend, Redis e AWS |
| `04-SEGURANCA.md` | Versionado; mecanismos de segurança e consistência |
| `05-CONTRATOS.md` | Versionado; contratos REST, internos e Kafka |
| `06-TESTES.md` | Versionado; estratégia e critérios de qualidade |
| `07-ROADMAP.md` | Versionado; marcos M00 a M12 |
| `08-PROGRESSO.md` | Versionado em `4febb55`; fechamento M00.05 preparado, aguardando commit/push |
| `09-OPERACAO.md` | Versionado em `7c53158` |
| `docs/adr/` | 13 ADRs e índice versionados em `4febb55` |
| `docs/contracts/` | OpenAPI e JSON Schema executáveis a versionar nos incrementos aplicáveis |

A existência dos documentos não comprova a execução das respectivas funcionalidades. Em M00.05, foram verificadas a árvore remota completa, as decisões normativas e os ADRs em `4febb55`, bem como a correspondência com a saída dos comandos Git locais fornecida pelo usuário. Os ajustes editoriais desta entrega não alteram decisões arquiteturais.

## 3. Estado verificável de implementação

Em M00.02 (2026-11-28), os caminhos esperados de build retornaram HTTP 404. Em M00.05 (2026-11-29), a árvore remota recursiva de `4febb55` foi consultada integralmente (sem truncamento) e comparada com `git ls-files` fornecido pelo usuário. Ambos apresentam os mesmos 25 arquivos versionados: `.gitignore`, AGENTS, nove documentos numerados, treze ADRs e seu índice. Não existe código de aplicação versionado nesse snapshot.

| Componente / arquivo esperado | Estado |
|---|---|
| `colaborador-service/pom.xml` | Ausente; projeto backend a iniciar |
| `identidade-service/pom.xml` | Ausente; projeto backend a iniciar |
| `api-gateway/pom.xml` | Ausente; Gateway a iniciar |
| `frontend/package.json` | Ausente; SPA a iniciar |
| `compose.yml` | Ausente; ambiente integrado a configurar |
| `README.md` | Ausente; instruções reproduzíveis a criar |
| `docs/08-PROGRESSO.md` | Versionado (`4febb55`); fechamento M00.05 preparado |
| `docs/09-OPERACAO.md` | Versionado (`7c53158`) |

Não há evidência de implementação ou execução dos RF-001 a RF-021 nesta revisão. Todos permanecem pendentes de implementação e aceite. Não há versões exatas de dependências, builds, migrações, contratos executáveis, infraestrutura, credenciais configuradas, resultados de cobertura ou deploy confirmados. A árvore versionada e o estado local foram verificados em M00.05. As versões das ferramentas instaladas ainda serão verificadas em M01.01; arquivos ignorados pelo Git não foram inspecionados.

## 4. Controle dos marcos

Estados: **PENDENTE**, **EM ANDAMENTO**, **BLOQUEADO**, **CONCLUÍDO**. Conclusão exige evidência e critérios do roadmap e de `06-TESTES.md`. Uma tarefa parcialmente implementada permanece em andamento; não confundir planejamento com entrega.

| Marco | Entrega | Estado |
|---|---|---|
| M00 | Base documental e prontidão | EM ANDAMENTO — revisão aprovada, falta versionar fechamento |
| M01 | Fundação técnica e CI inicial | PENDENTE |
| M02 | Núcleo cadastral, setores, pessoas e Outbox | PENDENTE |
| M03 | Kafka, identidade, convite e primeiro gerente | PENDENTE |
| M04 | Autenticação, sessão, autorização e Gateway | PENDENTE |
| M05 | Fluxos administrativos e consulta própria integrados | PENDENTE |
| M06 | Redis: cache e proteção distribuída | PENDENTE |
| M07 | Ciclo de credenciais e alterações sensíveis distribuídas | PENDENTE |
| M08 | Frontend Angular integrado | PENDENTE |
| M09 | Operabilidade, desempenho e qualidade de release | PENDENTE |
| M10 | Kubernetes local e Helm | PENDENTE |
| M11 | Infraestrutura AWS e entrega contínua em homologação | PENDENTE |
| M12 | Produção AWS, verificação e portfólio 1.0 | PENDENTE |

### Tarefas de M00

| Tarefa | Estado | Evidência / próximo resultado |
|---|---|---|
| M00.01 | CONCLUÍDO | AGENTS e 01–07 na main; commits na seção 7 |
| M00.02 | CONCLUÍDO | `36fc905` confirmado na main |
| M00.03 | CONCLUÍDO | `7c53158` confirmado na main |
| M00.04 | CONCLUÍDO | `4febb55` confirmado na main; 13 ADRs e índice presentes |
| M00.05 | EM ANDAMENTO | Revisão aprovada; evidências registradas; confirmar commit/push do fechamento para concluir M00 e iniciar M01.01 |

Demonstrações D1 a D5 do roadmap: todas pendentes. Nenhum percentual de código concluído é atribuído sem evidência.

## 5. Decisões vigentes e pontos de atenção

Esta seção é um índice para retomada, não uma nova especificação. Em caso de dúvida, consultar documentos normativos completos. Consultar também o [índice dos ADRs](adr/README.md) para justificativas e alternativas.

| Assunto | Fonte oficial |
|---|---|
| Escopo de setores, pessoas e identidade; apenas GERENTE e COLABORADOR | `01-VISAO-GERAL.md`, `02-REQUISITOS.md` |
| Java 21, Spring Boot 4.x, Maven; microsserviços independentes, PostgreSQL por domínio, Flyway e package by feature | `03-ARQUITETURA.md` |
| Kafka, Outbox/Inbox, polling, snapshots, versões, idempotência, retry/DLT | `03-ARQUITETURA.md`, `05-CONTRATOS.md` |
| JWT RS256, refresh opaco rotativo, BCrypt, sessões PostgreSQL, OAuth2 Client Credentials, fail closed, saga e proteção do último gerente | `04-SEGURANCA.md`, `05-CONTRATOS.md` |
| Redis para cache cadastral e rate limiting, não fonte de verdade de segurança | `03-ARQUITETURA.md`, `04-SEGURANCA.md` |
| REST v1, UUID, Problem Details, ETag/If-Match e idempotência | `05-CONTRATOS.md` |
| Angular, TypeScript, Angular Material, RxJS, Nginx | `03-ARQUITETURA.md`, `04-SEGURANCA.md` |
| Testes JUnit Jupiter, Mockito, Testcontainers, WireMock, Vitest, Playwright, k6; qualidade JaCoCo, SonarQube Cloud e Trivy | `06-TESTES.md` |
| Docker, GitHub Actions, Kubernetes/Helm, observabilidade, Terraform e AWS (EKS, ECR, RDS, MSK, ElastiCache, SES e serviços auxiliares) | `03-ARQUITETURA.md`, `04-SEGURANCA.md`, `07-ROADMAP.md`; detalhamento em `09-OPERACAO.md` versionado |
| Mentoria, autonomia técnica e controle de execução pelo usuário | `AGENTS.md`, `07-ROADMAP.md` |

Pendências previstas, não defeitos de implementação comprovados:

- Confirmar o commit de fechamento M00.05 e então iniciar M01.01. Os ajustes editoriais incluem referências já existentes em 07, a remoção de nota histórica sobre GHCR/ECR em 04 e o alinhamento das ferramentas de testes complementares em AGENTS com 06 e ADR-010. Não há mudança de escopo ou stack; 03 já remete a 06 para ferramentas complementares.
- Validar versões estáveis e compatíveis de Java/Spring Boot/Spring Cloud e ferramentas de build/teste em M01.01; frontend e demais dependências no incremento aplicável. Fixar versões verificadas nos builds, sem substituir stack silenciosamente.
- Versionar OpenAPI e JSON Schema antes do código consumidor/produtor correspondente, conforme contratos e roadmap.
- Validar parâmetros de segurança, retenção, carga e desempenho com evidências em ambiente adequado; valores documentados não são capacidade medida.
- Confirmar disponibilidade e configuração de serviços CI/qualidade, limites de planos e ferramentas locais no momento apropriado.
- Avaliar custos, quotas, região e orçamento AWS e obter autorização explícita antes de provisionamento; não confundir release local com produção.

## 6. Validações e evidências

| Verificação | Resultado nesta revisão |
|---|---|
| Consulta ao histórico de commits remoto | 11 commits identificados em M00.02; `36fc905`, `7c53158` e `4febb55` confirmados posteriormente, 14 commits documentais conhecidos |
| Releitura de roadmap e AGENTS | Concluída em M00.02; M00.03 e M00.04 identificadas no roadmap |
| Consulta a caminhos esperados de build e documentação pendente | Concluída em M00.02; inventário histórico na seção 3 |
| Revisão documental de M00.04 | AGENTS e 01–09 consultados no commit `7c53158`; 13 ADRs e índice preparados, referências normativas conferidas; sem execução de código/infraestrutura |
| Revisão documental de M00.03 | Consultados documentos 03–08; elaborado 09 e atualização de progresso; referências oficiais AWS, Terraform e GitHub verificadas; nenhuma execução de infraestrutura |
| Revisão de prontidão M00.05 | Árvore remota recursiva em `4febb55` sem truncamento, 25 arquivos versionados; comparação das decisões de arquitetura, segurança, contratos, testes, roadmap, operação e 13 ADRs; nenhum conflito crítico identificado para iniciar M01 |
| Estado local fornecido pelo usuário (2026-11-29) | `git status --short --branch`: `## main...origin/main`, sem alterações reportadas; `git rev-parse HEAD`: `4febb55ae776d8d51414949ba11996646b706ef6`; `git ls-files`: mesmos 25 caminhos da árvore remota |
| Limites da revisão | Comandos locais executados pelo usuário; não houve acesso direto à máquina, inspeção de arquivos ignorados nem validação de ferramentas instaladas. O snapshot verificado antecede as alterações editoriais desta entrega |
| Compilação, testes unitários/integração/E2E | Não executados; etapa documental |
| CI, cobertura, análise de vulnerabilidades, Kubernetes e AWS | Não executados nem confirmados |

Não registrar testes como aprovados ou coberturas estimadas. Testes de código não são aplicáveis nesta etapa documental. A confirmação do commit final é o único item pendente de M00.05; as verificações técnicas de ferramentas e compatibilidade pertencem a M01.01.

## 7. Histórico de avanços

Histórico inicial reconstruído a partir dos commits remotos efetivamente consultados, em ordem cronológica. Datas em UTC; hashes abreviados referenciam commits reais do repositório.

| Data UTC | Commit | Entrega registrada |
|---|---|---|
| 2026-11-20 | `851e319` | `docs: add initial codex instructions and gitignore` |
| 2026-11-20 | `ab35fe9` | `docs: add project overview` |
| 2026-11-23 | `6188458` | `docs: add portal functional requirements` |
| 2026-11-23 | `2e69782` | `docs: align requirements filename with documentation structure` |
| 2026-11-24 | `9fe5ff2` | `docs: define system architecture` |
| 2026-11-28 | `c8dcb21` | `docs: define security architecture` |
| 2026-11-28 | `d6ee417` | `docs: align architecture with frontend Redis and AWS` |
| 2026-11-28 | `8c5bcc0` | `docs: update agent instructions and development workflow` |
| 2026-11-28 | `686cd6c` | `docs: define REST and Kafka integration contracts` |
| 2026-11-28 | `1c9a7285` | `docs: define testing and quality strategy` |
| 2026-11-28 | `986996e` | `docs: define implementation roadmap` |
| 2026-11-28 | `36fc905` | `docs: establish project progress tracking` |
| 2026-11-28 | `7c53158` | `docs: define infrastructure and operational strategy` |
| 2026-11-29 | `4febb55` | `docs: consolidate architecture decision records` |
| 2026-11-29 | A confirmar | M00.05 — revisão remota/local aprovada, ajustes editoriais e progresso preparados; aguardando versionamento |

O commit da própria atualização deve ser registrado após sua confirmação, na próxima atualização apropriada, sem inventar hash ou gerar commits apenas para referenciar a si mesmo.

## 8. Protocolo de retomada e atualização

Em cada nova sessão:

1. Ler `AGENTS.md` e este arquivo. Verificar branch, HEAD, estado do Git e histórico recente. Se acesso remoto, pedir ao usuário somente as informações locais necessárias; não presumir árvore de trabalho limpa.
2. Ler a tarefa atual no roadmap e os requisitos, arquitetura, segurança, contratos, testes, operação e ADRs pertinentes. Verificar o código existente e os resultados reais.
3. Confirmar divergências e pendências; selecionar uma tarefa, definir escopo e critério de conclusão. O mentor decide arquitetura ordinária dentro do escopo; mudanças relevantes de negócio/custo e execução externa exigem autorização aplicável.
4. Explicar conceitos no contexto da tarefa, orientar comandos e preparar a instrução para Codex. O usuário autoriza a execução. O mentor não altera diretamente o repositório sem pedido explícito.
5. Revisar o código produzido, explicar decisões e testes, executar/solicitar validações e registrar evidências, falhas e limitações.
6. Atualizar este documento no mesmo incremento, junto aos demais documentos afetados. Revisar diff, orientar Conventional Commit em inglês e push pelo usuário. Confirmar o commit quando solicitado.

Se o usuário mudar de conversa, retomar pela fonte versionada. O estado local prevalece como evidência de alterações ainda não publicadas; a main é a referência remota, não uma garantia de sincronização local. Não substituir requisitos/arquitetura por este registro operacional.

### Modelo de registro para cada avanço

Preencher somente com fatos observados; remover campos inaplicáveis ou indicar motivo. Manter o resumo inicial atualizado e acrescentar registros cronológicos sem apagar histórico útil.

```markdown
### AAAA-MM-DD — Mxx.yy — Nome da tarefa
- Estado: PENDENTE | EM ANDAMENTO | BLOQUEADO | CONCLUÍDO
- RFs e contratos aplicáveis:
- Objetivo e critério de conclusão:
- Arquivos/componentes alterados:
- Decisões/ADRs e documentação atualizada:
- Validações executadas (comandos, ambiente e resultados):
- Validações não executadas e motivo:
- Pendências/bloqueios e impacto:
- Conceitos estudados / evidências de aprendizado:
- Commit/PR/execução CI (quando confirmados):
- Próxima tarefa específica e dependências:
```

Não manter credenciais, tokens, dados pessoais reais, valores de segredos ou logs sensíveis neste arquivo. Referenciar relatórios e commits sanitizados quando existirem. O registro deve facilitar auditoria, handoff e retomada; não substituir os contratos, os testes nem a Definition of Done de `06-TESTES.md`.
