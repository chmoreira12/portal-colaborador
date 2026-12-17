# Portal do Colaborador — Roadmap de implementação

**Versão-alvo:** 1.0  
**Status:** Planejamento dos incrementos; nenhuma entrega de código é presumida concluída.  
**Referências normativas:** `../AGENTS.md`, `01-VISAO-GERAL.md`, `02-REQUISITOS.md`, `03-ARQUITETURA.md`, `04-SEGURANCA.md`, `05-CONTRATOS.md`, `06-TESTES.md`, `09-OPERACAO.md`.  
**Controle de execução:** `08-PROGRESSO.md`.

## 1. Objetivo e estratégia

Construir a versão 1.0 de forma incremental, com entregas pequenas, integráveis, testáveis e rastreáveis, abrangendo o ciclo profissional completo: modelagem, código, persistência, APIs, segurança, integração distribuída, frontend, qualidade, observabilidade, infraestrutura e produção AWS.

Priorizar competências de backend Java/Spring Boot relevantes para atuação Pleno. Entregar primeiro uma base funcional demonstrável e aprofundar as capacidades distribuídas sem criar versões provisórias que exijam refatorações evitáveis. O frontend integra os fluxos já estabilizados; a infraestrutura local e a automação evoluem desde o primeiro incremento, e não apenas no encerramento.

O roadmap é uma ordem de dependências e entregas, não uma promessa de datas. Cada marco é dividido em tarefas pequenas pelo mentor, uma por vez. As etapas de mentoria ocorrem durante o desenvolvimento, usando o código real, e não como cursos teóricos separados. Não antecipar implementação de funcionalidades futuras apenas para adicionar tecnologias.

Nenhuma etapa autoriza automaticamente execução de comandos, alterações remotas, criação de recursos pagos ou deploy. Seguir `AGENTS.md`: o usuário controla a execução e realiza commits/pushes; Codex atua apenas no escopo autorizado. O mentor define decisões técnicas dentro do escopo e orienta o desenvolvimento.

## 2. Mapa de entregas

| Marco | Entrega | Dependências principais |
|---|---|---|
| M00 | Base documental e prontidão | Documentos 01–09, AGENTS e ADRs iniciais |
| M01 | Fundação técnica e CI inicial | M00 |
| M02 | Núcleo cadastral, setores, pessoas e Outbox | M01 |
| M03 | Kafka, identidade, convite e primeiro gerente | M02 |
| M04 | Autenticação, sessão, autorização e Gateway | M03 |
| M05 | Fluxos administrativos e consulta própria integrados | M02–M04 |
| M06 | Redis: cache e proteção distribuída | M04–M05; proteção de auth antecipada em M04 |
| M07 | Ciclo de credenciais e alterações sensíveis distribuídas | M03–M06 |
| M08 | Frontend Angular integrado | M04–M07 |
| M09 | Operabilidade, desempenho e qualidade de release | M01–M08 |
| M10 | Kubernetes local e Helm | M09 |
| M11 | Infraestrutura AWS e entrega contínua em homologação | M10 e autorização de custos |
| M12 | Produção AWS, verificação e portfólio 1.0 | M11 e autorização de produção |

A implementação pode antecipar pré-requisitos técnicos de marcos posteriores quando necessários ao marco corrente. Em particular, autorização, proteção antiabuso, observabilidade básica, testes e CI são transversais. Não considerar requisitos parcialmente implementados como aceitos.

### Pontos de demonstração

- **D1 — Backend integrado local:** após M05, bootstrap, ativação, login, cadastro e consulta autenticados e provisionamento por Kafka; funcionalidades ainda pendentes explicitadas.
- **D2 — Backend distribuído completo:** após M07, RF-001 a RF-021 validados no backend, cache, segurança, recuperação e testes de falhas.
- **D3 — Aplicação full stack local:** após M08, jornadas principais completas em navegador.
- **D4 — Release candidata:** após M10, aplicação reproduzível em Kubernetes local, qualidade e operação verificadas.
- **D5 — Release 1.0:** após M12, homologação e produção validadas, respeitadas as autorizações. Sem provisionamento autorizado, manter D4 como resultado local, não anunciar produção.

## 3. M00 — Base documental e prontidão

### Tarefas

- M00.01: consolidar `AGENTS.md` e documentos 01 a 07, conferindo consistência entre requisitos, arquitetura, segurança, contratos e testes.
- M00.02: criar `08-PROGRESSO.md` com estado verificável, referências dos commits reais, pendências e próxima tarefa concreta.
- M00.03: criar `09-OPERACAO.md`, incluindo runbooks, ambientes, infraestrutura AWS, custos, rollback e recuperação.
- M00.04: registrar ADRs iniciais para decisões significativas, sem duplicar especificações. Registrar contexto, decisão, alternativas, consequências e status; referenciar documentação normativa. Cobrir fronteiras e persistência isolada, stack Java/Spring, Outbox e integração Kafka, sessão/JWT e OAuth2 interno, BCrypt, saga e último gerente, Redis, Angular, deploy Kubernetes/AWS/Terraform. Agrupar quando fizer sentido; não criar ADR para cada configuração ordinária.
- M00.05: verificar branch, HEAD, árvore real, alterações locais (pelo usuário se acesso remoto), documentos versionados e ausência de conflitos críticos. Atualizar progresso e selecionar M01.01.

**Conclusão:** documentação-base versionada e coerente; nenhuma dependência ou funcionalidade marcada implementada sem evidência; tarefas seguintes identificadas. A definição de contratos executáveis e versões específicas segue o incremento correspondente, como previsto nos documentos 03, 05 e 06.

## 4. M01 — Fundação técnica e CI inicial

### Tarefas

- M01.01: verificar Java 21 LTS, Git, Docker/Compose e Maven; conferir compatibilidade de Spring Boot 4.x, Spring Cloud e bibliotecas nas fontes oficiais. Fixar versões estáveis nos arquivos de build, usar BOMs e Maven Wrapper por aplicação. Validar Node.js LTS, Angular/TypeScript e npm no momento da criação do frontend. Não escolher versões por novidade nem assumir compatibilidade.
- M01.02: iniciar `colaborador-service` com Spring MVC, Data JPA, PostgreSQL, Flyway, Validation, Actuator e ferramentas de teste compatíveis. Definir pacote-base e organização por funcionalidade. Criar README com comandos reais, `.gitignore`, `.editorconfig` e configurações externas sem segredos. Iniciar `identidade-service` quando necessário à fundação e usar a mesma convenção, sem módulo Maven compartilhado.
- M01.03: criar `compose.yml` e configurações locais de PostgreSQL com bancos e usuários separados, Kafka, Redis e Mailpit. Fixar imagens, volumes, health checks e portas locais restritas; nunca usar credenciais produtivas. Iniciar dependências por perfil/necessidade sem exigir AWS. Testcontainers independente do Compose para testes.
- M01.04: configurar profiles, Hikari, Flyway e Hibernate `ddl-auto=validate`; testar inicialização e migrações em PostgreSQL real. Estabelecer padrão de timestamps UTC, UUID, tratamento de erros, logs correlacionáveis e endpoints Actuator restritos.
- M01.05: criar Dockerfile(s) reproduzíveis multi-stage e usuário não root; validar build e inicialização local. Adicionar CI inicial via GitHub Actions com `./mvnw -B verify`, JUnit/Mockito/Testcontainers, relatórios e Trivy conforme aplicabilidade. Introduzir JaCoCo desde o início; SonarQube Cloud e gates conforme disponibilidade e código elegível, sem mascarar falhas. Detectar aplicações afetadas conforme o monorepo evoluir. Sem publicação/deploy AWS nesta fase.

**Conceitos de mentoria:** JVM/JDK, Maven, dependências/BOM, IoC/DI, auto-configuração, profiles, Docker, imagens/volumes/redes, pools, migrações, testes e CI.

**Conclusão:** aplicações backend iniciais compilam e iniciam com dependências reais; CI inicial executado e evidenciado; smoke tests passam; isolamento dos bancos demonstrado. Sem endpoint de negócio exposto desprotegido.

## 5. M02 — Núcleo cadastral, setores, pessoas e Outbox — CONCLUÍDO

### Tarefas

- M02.01: modelar setor, pessoa e papéis, com identidade interna UUID, versão cadastral e versão de integração distintas. Uma fonte de unicidade global para CPF, e-mail e matrícula entre os dois papéis; persistir constraints, índices e referências internas. Escolher mapeamento JPA simples adequado ao domínio sem herança artificial; documentar a escolha significativa antes do código. Migrações SQL e testes concorrentes com PostgreSQL.
- M02.02 (**CONCLUÍDA**, estado integrado f26581f/run 48847502838 aprovado pelo mentor; sem aceite de endpoints): implementar domínio de setores: criação, consulta, atualização, alteração lógica de situação, normalização de sigla, constraints, preservação de vínculos. Implementar repositories e services com transações, DTOs, mappers e testes. Preservar integridade quando criação/transferência de pessoa concorre com inativação de setor.
- M02.03 (**CONCLUÍDA**, aprovação integrada 30685ef/run 48912978570, sem aceite de APIs/identidade): implementar núcleo de cadastro de pessoas, campos/normalização do contrato, validações por papel, vínculo obrigatório/opcional, restrição de setor ativo e unicidade global. Implementar consultas e alterações não sensíveis de forma testável, sem incluir alterações de e-mail/situação ainda dependentes da saga. Não implementar rota de troca de papel ou exclusão física.
- M02.04 (**CONCLUÍDA**, aprovação integrada 9bfcab5/run 48920754891 tentativa 2): implementar infraestrutura de idempotência pública e Outbox no colaborador-service: registrar pessoa, evento `PESSOA_CADASTRADA` e resultado idempotente na mesma transação. Versionar JSON Schema v1 antes do produtor. Implementar versionamento otimista e tratamento de conflitos no núcleo.
- M02.05 (**CONCLUÍDA**, 057733d/run 48928116944, 319 testes/gates aprovados pelo mentor; preparação HTTP sem exposição produtiva): preparar contratos OpenAPI e testes dos controllers do incremento; usar Spring Security Test em testes, sem login falso, perfil de bypass, senha padrão ou rota administrativa pública. A publicação/ativação das rotas protegidas depende de M04; testar componentes internos e slices até lá. As rotas de atualização devem permanecer não disponibilizadas enquanto não garantirem todos os controles previstos em seu contrato; não retornar sucesso para alterações sensíveis incompletas.

**RFs iniciados:** RF-001 a RF-009, RF-011, RF-012, RF-014, RF-020. Aceite parcial de domínio, não aceite funcional integral.

**Conceitos de mentoria:** modelagem relacional, JPA/Hibernate, entity lifecycle, associações, constraints, DTO, Bean Validation, queries, paginação, transações, locks, optimistic locking, idempotência, Transactional Outbox.

**Conclusão:** domínio cadastral validado com testes de integração reais e concorrência; registro Outbox atômico; nenhum acesso administrativo sem segurança. Fluxos dependentes de identidade continuam pendentes.

## 6. M03 — Kafka, identidade, convite e primeiro gerente — CONCLUÍDA

### Tarefas

- M03.01 (**CONCLUÍDA**, 16ea815/run49007205144, 349 testes/gates conforme mentor): implementar tópico `portal.pessoas.cadastro.v1`, produtor Spring Kafka e Polling Publisher. Respeitar chave pessoaId, ordem por agregado, lease/claim concorrente, ACK, backoff e recuperação previstos no contrato. Testar rollback, falha do broker e duplicidade após ACK.
- M03.02 (**CONCLUÍDA**, 16032bc/run49150730669): implementar persistência de conta única no identidade-service, estados de ativação, snapshot cadastral, restrições pré-provisionamento, versões/fences e Inbox. Consumir evento de cadastro, deduplicar, validar schema e persistir efeitos com inbox na mesma transação; offset somente após sucesso. Não compartilhar tabelas, entidades ou credenciais entre serviços.
- M03.03 (**CONCLUÍDA**, d7dcda0/run49183866657): implementar tratamento de falhas Kafka, retry bloqueante, DLT, quarentena durável, recuperação ordenada e alertas mínimos conforme contrato. Testar eventos inválidos, fora de ordem e falhas de persistência/publicação antes de liberar offsets. Não remover restrições de segurança via evento isolado.
- M03.04 (**CONCLUÍDA**, a350472/run49195227527 tentativa3): implementar BCrypt, política de senhas, token opaco de convite por hash, envio persistente de e-mail com conteúdo temporário protegido, SMTP/Mailpit e ativação/reenvio de uso único. Testar token expirado/usado, concorrência, conta inelegível e falha do e-mail. A disponibilização pública depende dos controles de entrada de M04. Usar link configurado e dados fictícios.
- M03.05 (**CONCLUÍDA**, c67d1b5/run49295505656): implementar bootstrap autorizado por `ApplicationRunner`, profile exclusivo sem servidor web, trava/registro único e criação via mesmo fluxo cadastral/Outbox. Implementar a guarda transacional inicial de elegibilidade administrativa na identidade. Rodar bootstrap local com configuração protegida e validar repetição idempotente, provisionamento e convite; não disponibilizar endpoint público nem senha inicial fixa. A ativação poderá ser testada por integração antes de liberar acesso público.

**RFs:** RF-009 (bootstrap), RF-010 (base de proteção), RF-014, RF-015 e RF-020 (provisionamento inicial). Aceite externo depende de M04.

**Conceitos de mentoria:** brokers/tópicos/partições, consumer groups, offsets, entrega at-least-once, idempotência, Outbox/Inbox, DLT, segurança de senhas, processamento assíncrono de e-mail.

**Conclusão:** um gerente pode ser cadastrado e ter sua conta pendente provisionada por Kafka, com convite e ativação válidos em teste integrado; repetição e falhas não duplicam conta nem liberam credenciais indevidas. Não declarar bootstrap disponível em produção sem procedimento operacional.

## 7. M04 — Autenticação, sessão, autorização e Gateway

### Tarefas

- M04.01 (**CONCLUÍDA**, e8feff8/run49433447509/job152164173100,549 testes e gates aprovados pelo mentor): implementar autenticação do usuário e emissão RS256/JWKS, claims, validação de credenciais e estado da conta, sessões PostgreSQL e refresh token opaco com rotação/reuse detection. Fixar regras de expiração, locks e revogação conforme segurança. Persistir auditoria e testar commit da revogação em reuse. Chaves de teste/local protegidas e não reutilizadas em produção.
- M04.02 (**CONCLUÍDA**,57538b2/workflow49672820889/job153001200972;604 testes e gates aprovados pelo mentor): implementar Spring Authorization Server no identidade-service (suporte integrado ao Spring Security compatível com Boot 4), OAuth2 Client Credentials e scopes internos, clientes distintos, audiência interna, endpoint de validação de sessão e fail closed. HTTP Service Clients com RestClient e timeouts. Implementar tratamento de falha, Circuit Breaker, Bulkhead e Retry restrito a chamadas seguras, sem fallback permissivo.
- M04.03 (**CONCLUÍDA**, e88d076/run49880884056/job153715848594,664 testes e gates aprovados; merge 6b36d19/run49938452533 SUCCESS; negócios deny-all até publicação M05): configurar Resource Server e SecurityFilterChain dos serviços MVC, method security, RBAC, autorização por titularidade, validação local JWT e consulta síncrona à sessão autoritativa em cada requisição protegida. Verificar que role, sub e sid não são aceitos arbitrariamente de entrada e token de serviço não equivale a usuário.
- M04.04 (**EM ANDAMENTO**,13A aprovado em 03d7ca3/run49945260226; 13B catálogo candidato implementado, CI pendente): iniciar `api-gateway` com Spring Cloud Gateway reativo, SecurityWebFilterChain, rotas públicas explícitas, CORS, rate limiting Redis, propagação de trace e Problem Details. Bloquear roteamento de `/internal/v1`, emissão de token de serviço e Actuator administrativo. Implementar proteção distribuída por IP/identificador nos endpoints de identidade habilitados, inclusive refresh e ativação/reenvio. Falha de limitador crítico deve negar temporariamente acesso sensível; Redis não armazena autorização positiva. Proteger login, refresh e demais rotas aplicáveis com CSRF/origem, cookies e `no-store` conforme contratos. Não implementar autenticação provisória para facilitar testes.
- M04.05: completar os endpoints de login, refresh, logout atual/global (incluindo efeitos transacionais e cookies), ativação, reenvio e CSRF; validar contratos OpenAPI, segurança, concorrência e erros públicos. Logout pode ser antecipado aqui pois depende do mecanismo de revogação; RF-019 só é aceito após testes completos. Recuperação, alteração de senha e reautenticação serão habilitadas após M07. A rota pública de uma funcionalidade incompleta não deve ser publicada.
- M04.06: executar jornada local bootstrap → convite Mailpit → ativação → login → requisição autenticada → refresh → logout. Testar acesso negado, indisponibilidade da identidade, token revogado, JWT de audiência inválida e tentativa de contornar Gateway.

**RFs:** RF-009, RF-014, RF-015, RF-016, RF-017 e RF-019. RF-017 continua transversal; RF-010, RF-020 e demais operações dependem das validações completas nos marcos posteriores.

**Conceitos de mentoria:** Spring Security, filtros, autenticação vs autorização, JWT/JWKS, RS256, sessões, OAuth2, Client Credentials, CSRF, cookies, CORS, Gateway, tolerância a falhas.

**Conclusão:** identidade e comunicação autenticada entre serviços funcionam de ponta a ponta. Nenhum endpoint publicado sem todos os controles aplicáveis. Testes de revogação e autorização executados com infra real quando necessário.

## 8. M05 — Fluxos administrativos e consulta própria

### Tarefas

- M05.01: disponibilizar contratos completos de setores sob autorização, com paginação, filtros, ETag/If-Match, Idempotency-Key na criação, tratamento padronizado de erros e OpenAPI versionado. Validar RF-001 a RF-004 com acesso real, incluindo conflito de vínculo ativo/inativo.
- M05.02: disponibilizar cadastro de colaboradores e gerentes, listagem e detalhe administrativos; garantir que 201 confirma pessoa+Outbox e não conta/convite. Implementar consulta própria por `/pessoas/me` a partir de identidade validada. Testar cadastro de ambos os papéis, provisionamento, convite, ativação e login; validar permissão e isolamento dos dados.
- M05.03: testar núcleo de atualização cadastral não sensível com concorrência e autorização, incluindo gerente editando a si mesmo, transferência de setor e vínculo histórico. Manter PUT completo de pessoa e PATCH de situação não publicados até M07, pois os contratos exigem controles sensíveis e saga. Não criar endpoint alternativo provisório.
- M05.04: criar jornada de API E2E em `tests/e2e/` conforme estratégia de testes; usar dados fictícios e identidade real, Mailpit, Gateway e os dois serviços. Atualizar README com roteiro reproduzível e limitações do marco D1. Exibir o estado real dos RFs e exemplos de resposta.

**RFs:** concluir RF-001 a RF-006, RF-009, RF-011, RF-014, RF-015, RF-016, RF-017 e RF-019 nos cenários aplicáveis à entrega; RF-007/008/010/012/013/020 aguardam M07 para aceite integral quando dependentes de saga. Não marcar RF por simples presença de uma classe ou rota.

**Conceitos de mentoria:** controllers REST, validação, paginação, HTTP status, Problem Details, OpenAPI, autorização por papel/titularidade, testes de API e integração.

**Conclusão:** D1 reproduzível, com cadastro/consulta seguros, conta provisionada assincronamente e login real. Restrições das funcionalidades ainda não disponíveis documentadas.

## 9. M06 — Redis: cache e proteção distribuída

### Tarefas

- M06.01: implementar Spring Cache e Spring Data Redis para detalhe de setor por ID, Cache Aside, TTL inicial de 60s, isolamento de chaves e serialização explícita de DTO sem dados pessoais. Autorizar e validar sessão antes do cache. Não usar cache para unicidade, atividade de setor ou outras decisões autoritativas.
- M06.02: invalidar cache após commit de alteração de setor; tratar rollback, corrida entre preenchimento e invalidação, expiração e falha Redis conforme consistência eventual definida. Fallback de leitura ao PostgreSQL; evitar que falha de cache se torne falha de segurança ou sucesso indevido.
- M06.03: consolidar limites distribuídos já implementados em M04, com operações atômicas e TTL por finalidade, IP/identificador/sessão. Testar concorrência entre réplicas, indisponibilidade Redis e ausência de enumeração. Limites iniciais conforme `04-SEGURANCA.md`, sem bloqueio permanente do último gerente.
- M06.04: medir cache hit/miss, tempo de leitura e carga de banco com dados sintéticos; testar frio/quente e degradação. Registrar evidências sem prometer ganho de desempenho antes da medição.

**RFs:** RF-002/003/004, RF-016/017; controles transversais aplicáveis a RF-015/018/021 quando habilitados.

**Conceitos de mentoria:** Redis, TTL, cache-aside, invalidação, consistência eventual, métricas, rate limiting e diferença entre cache e fonte de verdade.

**Conclusão:** cache melhora ou tem efeito medido nas leituras sem alterar garantias de segurança; limites funcionam em cenário distribuído; fallback e fail closed diferenciados e testados.

## 10. M07 — Ciclo de credenciais e alterações sensíveis distribuídas

### Tarefas

- M07.01: implementar recuperação de senha e alteração autenticada de senha, tokens de finalidade, proteção antiabuso, revogação global transacional e auditoria. Validar respostas genéricas, token de uso único, concorrência, senha anterior inválida após alteração e ausência de auto login. Publicar rotas somente com controles completos.
- M07.02: implementar reautenticação e prova curta vinculada ao ator/sessão/operação/campos conforme seção 7 de `05-CONTRATOS.md`; consumo idempotente interno, sem propagar senha. Implementar autorização do ator com JWT validado na primeira autorização de comando crítico; não persistir JWT para retomadas. Testar expiração, uso indevido, troca de alvo e revogação concorrente.
- M07.03: implementar alterações de CPF/matrícula e atualização integral de pessoa sem e-mail alterado, incluindo prova quando exigida, unicidade, ETag/If-Match e idempotência. Manter dados sensíveis fora de eventos. Validar regras de edição própria do gerente e setor.
- M07.04: implementar orquestrador persistente no colaborador-service: intenção/estado, reserva por pessoa, operationId, versões, comandos de preparação/conclusão, recuperação e GET de operação. Sem transação local aberta durante HTTP. 202 com Location apenas para intenção durável ainda pendente; 200 somente após conclusão confirmada. Implementar reconciliação sem desbloqueio compensatório inseguro.
- M07.05: implementar inativação/reativação, com bloqueio/revogação efetivos antes da conclusão de inativação e remoção do bloqueio cadastral somente após commit de reativação confirmado. Preservar bloqueios independentes, conta pendente, restrições pré-provisionamento e sessões revogadas. Testar timeout após commit remoto, falha de Kafka, repetições e eventos antigos.
- M07.06: implementar saga de mudança de e-mail, reserva de unicidade nos dois domínios, bloqueio temporário, revogação, invalidação de convites/recuperações, commit cadastral e conclusão da identidade; preservar outros bloqueios. Tratar toda atualização PUT com novo e-mail como unidade lógica. Testar reenvio/novo convite para conta pendente e falhas parciais sem liberação prematura.
- M07.07: completar guarda transacional de continuidade administrativa para toda redução de elegibilidade; verificar gerente apto, impedir autoativação/autoinativação, testar duas operações concorrentes e mudanças de e-mail do último gerente. Operações que bloqueiam acesso não podem eliminar último gerente apto nas condições controladas previstas. Implementar procedimento excepcional separado conforme segurança e operação, sem endpoint público, senha fixa ou elevação silenciosa. Validar segurança do bootstrap e recuperação em ambiente isolado.
- M07.08: publicar PUT/PATCH completos de pessoas e GET de operação após todos os mecanismos aplicáveis; concluir integração Kafka de snapshots de e-mail/situação, respeitando fences, DLT/quarentena e reconciliação. Executar matriz RF-001 a RF-021 no backend, com testes concorrentes e de falha entre serviços. Verificar auditoria e métricas de pendências sem segredos.

**RFs:** RF-007, RF-008, RF-010, RF-012, RF-013, RF-018, RF-020 e RF-021; regressão de todos os RFs, inclusive RF-014/015/016/017/019.

**Conceitos de mentoria:** Saga Orquestrada, consistência distribuída, locks e corridas, idempotência de comandos, versionamento, timeout de resultado incerto, autorização interserviços, segurança de alterações sensíveis, observabilidade de falhas.

**Conclusão:** D2; todos os RFs têm aceite backend executado e rastreável, sem pendências críticas de segurança/consistência. A recuperação excepcional deve ser testada localmente e documentada antes da produção. Nenhum estado de operação é confundido com sucesso de negócio.

## 11. M08 — Frontend Angular integrado

### Tarefas

- M08.01: iniciar `frontend/` com Angular estável compatível com Node.js LTS/TypeScript, standalone, Angular Material, RxJS, Router, Reactive Forms, npm lockfile, Vitest/TestBed, lint e build. Organizar por funcionalidades e componentes compartilhados somente quando há reuso real; definir layout responsivo e acessível. Configurar integração local pela mesma origem via proxy ou CORS explícito, conforme segurança.
- M08.02: implementar telas de ativação, login, recuperação e redefinição de senha, gerenciamento de sessão em memória, interceptor, CSRF, refresh single-flight inclusive entre abas, guards, logout atual/global e alteração de senha. Não persistir tokens no storage; remover tokens de finalidade do histórico e evitar scripts externos nessas páginas.
- M08.03: implementar área de gerente: listagem, filtros, paginação, criação, detalhe, edição e situação de setores; cadastro, consulta e atualização de colaboradores/gerentes. Usar ETag/If-Match, Idempotency-Key, confirmação de ações sensíveis, reautenticação e tratamento de 202/polling de operações. Tratar conflitos sem sobrescrever dados concorrentes. Não apresentar cadastro como ativação de conta nem 202 como conclusão.
- M08.04: implementar área do colaborador e consulta própria, sem opções administrativas; controles de UI não substituem segurança do backend. Implementar estados de carregamento, vazio, erro, expiração de sessão, 403, 409, 412, 428, 429 e 503, conforme contratos; não expor mensagens internas.
- M08.05: testes Vitest/TestBed e Playwright das jornadas, acessibilidade e responsividade; testes de cookie/CSRF, armazenamento de tokens, refresh concorrente, revogação, polling e acesso indevido. Build Nginx em contêiner não root conforme viabilidade da imagem, SPA routing e headers de segurança; manter frontend e API na mesma origem. Atualizar Compose e CI frontend.

**RFs:** todos os RFs aplicáveis à interface, sem criar tela para bootstrap, recuperação administrativa excepcional, comandos internos ou troca de papel.

**Conceitos de mentoria:** TypeScript, componentes, DI Angular, templates, signals/estado local quando apropriado, RxJS, formulários, HTTP, roteamento, interceptors, UI responsiva e testes E2E. Não introduzir biblioteca global de estado sem necessidade demonstrada.

**Conclusão:** D3; fluxos aprovados executáveis pelo navegador com backend real e dados fictícios; testes de contrato/UI e regressão passam. Nenhum mock no caminho produtivo.

## 12. M09 — Operabilidade, desempenho e qualidade de release

### Tarefas

- M09.01: consolidar Actuator, Micrometer, Prometheus, Grafana, Loki, OpenTelemetry e Tempo, usando instrumentação compatível e propagação W3C em HTTP/Kafka. Definir dashboards e alertas de latência, erros, saturação, DB, Redis, consumer lag, Outbox, DLT, saga, envio de e-mail, circuit breaker e falhas de validação de sessão. Correlacionar logs e traces sem dados pessoais/segredos; evitar labels de alta cardinalidade.
- M09.02: instrumentar health checks e distinguir liveness/readiness/startup; testar indisponibilidade de dependências, timeouts, limites de recursos e graceful shutdown. Não induzir reinícios em cascata por falha externa.
- M09.03: executar Grafana k6 OSS em ambiente isolado, com parâmetros de `06-TESTES.md`; registrar p95, erros, cache, provisionamento e conclusão de saga separadamente, com recursos/duração/versão. Investigar gargalos com evidência; não alterar segurança para atingir metas.
- M09.04: consolidar CI por aplicação e mudanças transversais, Surefire/Failsafe, JaCoCo, LCOV, SonarQube Cloud, Trivy, lint, builds e contratos executáveis. Aplicar gates definidos em `06-TESTES.md` (80% cobertura em código novo e critérios complementares). Validar tratamento de exceções, relatórios, segredos e permissões do workflow; registrar bloqueios do plano/ferramenta se houver.
- M09.05: revisar README, ADRs, diagramas de contexto/contêineres e sequências de login, cadastro e saga, exemplos sanitizados, documentação operacional e evidências de testes. Corrigir divergências autorizadas antes do release candidato.

**Conceitos de mentoria:** métricas, logs, traces, golden signals, troubleshooting, performance, qualidade contínua, vulnerabilidades, observabilidade distribuída.

**Conclusão:** gates aplicáveis passam com evidência, falhas são diagnosticáveis, metas iniciais avaliadas sem confundir ensaio com SLA, runbooks atualizados. Problemas críticos não são postergados para produção.

## 13. M10 — Kubernetes local e Helm

### Tarefas

- M10.01: criar cluster local Kubernetes (kind como ferramenta inicial, sem custo cloud) e validar versão compatível. Estudar Pod, Deployment, Service, DNS, ConfigMap, Secret, namespace, probes, recursos e Jobs no contexto do projeto.
- M10.02: criar charts Helm para serviços, Gateway, frontend e configurações operacionais. Preparar dependências locais de PostgreSQL, Kafka, Redis e Mailpit para laboratório, sem tratá-las como substitutas definitivas dos serviços gerenciados AWS. Não manter dois caminhos de regras de negócio por ambiente.
- M10.03: configurar ingress/roteamento mesma origem, Service DNS, isolamento de rede e acesso a endpoints internos/Actuator, RBAC e workloads não root. Se o cluster local não aplicar NetworkPolicy por padrão, habilitar CNI compatível antes de declarar isolamento validado. Validar TLS e gestão de segredos representativos sem expor credenciais; requisitos finais AWS em M11.
- M10.04: configurar recursos, probes, réplicas e estratégia de rolling update/rollback; validar graceful shutdown, outbox/consumer concorrentes, migrações e Job bootstrap/recovery. Avaliar HPA com métricas e requests configurados; não prometer escalabilidade ilimitada. Validar compatibilidade de migrações com versões em execução.
- M10.05: executar `helm lint`, renderização, validação de manifests, Trivy e smoke/E2E no cluster local. Testar falhas de Pod, DNS, rede, reinício, revogação, persistência e operação; documentar instalação, atualização, recuperação e destruição local.

**Conceitos de mentoria:** Kubernetes, service discovery, manifests, Helm, networking, configuração externa, escalabilidade, rollout e rollback.

**Conclusão:** D4; aplicação completa executável em Kubernetes local, charts versionados, sem segredos reais ou dependência cloud; limitações de equivalência ao EKS explícitas. Nenhum recurso AWS criado neste marco.

## 14. M11 — AWS, Terraform e homologação

### Tarefas

- M11.01: definir região, contas/ambientes, domínio/DNS, orçamento e dimensionamento de EKS, RDS, MSK, ElastiCache e demais serviços com preços e quotas vigentes. Estimar custo total contínuo e de destruição/retenção. Obter autorização explícita do usuário antes de provisionar qualquer recurso pago. AWS Budgets e alertas devem existir antes dos recursos de maior custo; alertas não são limite rígido de cobrança.
- M11.02: implementar Terraform em `infrastructure/terraform/`, com módulos/roots por ambiente, versões fixadas, backend S3 criptografado/versionado/locking, IAM mínimo e separação de states. Planejar bootstrap do backend e credenciais iniciais sem circularidade. `fmt`, `validate`, Trivy e plano revisado; nunca publicar state ou plan sensível. Aplicação do plano depende da autorização e do ambiente correto.
- M11.03: provisionar, quando autorizado, VPC, sub-redes públicas/privadas, Security Groups, EKS, ECR, RDS PostgreSQL (bancos e usuários separados), MSK, ElastiCache compatível com Redis OSS, SES, Secrets Manager/KMS, ALB/ACM e acessos necessários. Usar Pod Identity, TLS, ACLs Kafka, isolamento e backups conforme arquitetura e segurança. Configurar acesso privado de workloads e saída mínima necessária, sem expor bancos ou serviços internos. Validar domínio/identidade SES e restrições do sandbox antes de afirmar entrega de e-mail.
- M11.04: integrar Helm com values de homologação, CSI para secrets, identidade de workloads e certificados. Configurar GitHub Actions OIDC para AWS, ECR e acesso de deploy restrito; sem chaves permanentes. Publicar imagens aprovadas por digest, implantar homologação automaticamente em pipeline autorizado, executar smoke/E2E e gates. Separar workflows sem privilégios dos de release.
- M11.05: validar rede, DNS, TLS, segredos, health checks, backup/restauração, dashboards, migrações, Kafka/Redis, operação de bootstrap/recovery e recuperação de deploy. Executar ensaio de carga autorizado, não produtivo. Registrar release candidata, digest(s), plano Terraform, testes e custos observados sem divulgar segredos.

**Conceitos de mentoria:** AWS IAM/VPC/EKS/ECR/RDS/MSK/ElastiCache/SES, IaC, state Terraform, OIDC, TLS, políticas de rede, entrega contínua, custos e segurança cloud.

**Conclusão:** homologação AWS validada e release candidata aprovada pelos gates. Se autorização, orçamento ou serviços estiverem indisponíveis, registrar bloqueio no progresso; manter entrega local D4 sem inventar deploy. Não reduzir requisitos de segurança para contornar custos.

## 15. M12 — Produção AWS e release 1.0

### Tarefas

- M12.01: revisar checklist de produção de `09-OPERACAO.md`, autorização de custos, segurança, LGPD, retenção, backups, restauração, migrações e plano de rollback. Definir critérios de disponibilidade/recuperação validados, responsáveis e procedimento de incidente. Não alegar conformidade ou SLA sem evidência.
- M12.02: provisionar ambiente produtivo isolado mediante autorização; aplicar Helm com os mesmos digests aprovados em homologação. Exigir aprovação manual de produção, verificar migrations e compatibilidade; rollback de aplicação não implica rollback destrutivo de banco. Executar Job bootstrap autorizado uma única vez e validar ativação do primeiro gerente.
- M12.03: executar smoke tests produtivos controlados, verificar HTTPS, roteamento, sessão/segurança, observabilidade, e-mail, backups e alertas. Não executar carga agressiva ou cenários destrutivos em produção. Confirmar resultados e custos; monitorar implantação e utilizar runbooks de incidente/rollback se necessário.
- M12.04: registrar release `v1.0.0` somente após critérios de conclusão; preparar README de portfólio com arquitetura, execução local, jornadas demonstráveis, testes e trade-offs. Evidenciar trabalho real: commits, ADRs, diagramas, relatórios de testes, prints sanitizados, dashboards e CI/CD. Não apresentar funcionalidades planejadas como realizadas nem expor segredos, dados pessoais ou credenciais de demonstração.
- M12.05: revisar plano de manutenção, rotação de chaves/segredos, recuperação administrativa, limpeza de recursos e retenção. Definir com o usuário se ambiente permanecerá ativo ou será destruído para evitar custos; exigir autorização para destruição e preservar dados necessários.

**Conceitos de mentoria:** release, promoção imutável, operação de produção, incidentes, segurança operacional, recuperação, custo cloud e comunicação técnica em entrevistas.

**Conclusão:** D5 quando produção realmente validada e autorizada; se não, registrar versão local/homologação e pendência de produção sem declarar a meta integral concluída.

## 16. Rastreabilidade dos requisitos

| RF | Marcos de implementação/validação principal |
|---|---|
| 001–004 | M02 domínio; M05 API/aceite; M06 cache e regressão; M08 UI |
| 005–006 | M02 domínio; M03 provisionamento; M04 segurança; M05 API/aceite; M08 UI |
| 007–008 | M02 domínio; M05 testes de núcleo; M07 atualização/saga/aceite; M08 UI |
| 009 | M02 cadastro; M03 bootstrap e Kafka; M04 ativação/login; M05 API/aceite; M07 proteção; M12 bootstrap produtivo |
| 010 | M03 guarda inicial; M07 continuidade, concorrência e recuperação; M10–M12 operação |
| 011 | M02 domínio; M05 API/aceite; M08 UI |
| 012–013 | M02 domínio; M05 testes de núcleo; M07 atualização/saga/aceite; M08 UI |
| 014 | M02 Outbox; M03 Kafka/Inbox/convite; M05 E2E; M07 regressão |
| 015 | M03 ativação; M04 controles/aceite; M07 regressão; M08 UI |
| 016–017 | M04 identidade e autorização; M05 rotas de negócio; M06 antiabuso/cache; M07 regressão; M08 UI |
| 018 | M07 recuperação e revogação; M08 UI |
| 019 | M04 logout/aceite; M07 regressão; M08 UI |
| 020 | M02 eventos; M03 integração inicial; M07 sincronização/saga/aceite |
| 021 | M07 alteração de senha; M08 UI |

M09–M12 validam requisitos transversais de desempenho, segurança, qualidade e operação. A matriz de aceite de `06-TESTES.md` continua normativa. Um RF só é concluído após os cenários aplicáveis passarem, com indicação da camada e ambiente validado.

## 17. Fluxo obrigatório de cada tarefa

1. Retomar o repositório conforme `AGENTS.md`: verificar branch/HEAD, ler `08-PROGRESSO.md`, roadmap, documentos e código real pertinentes. Confirmar o estado local com o usuário se houver acesso apenas remoto.
2. Selecionar uma tarefa do marco atual e definir objetivo, dependências, RFs/contratos e critérios de aceite. Formalizar decisões relevantes, contratos executáveis e versões antes do código afetado.
3. Mentor explica o conceito necessário, sua utilização profissional e o problema concreto; prepara instrução objetiva para Codex com escopo, arquivos, critérios e restrições. O usuário autoriza a implementação.
4. Codex executa somente a tarefa autorizada. Revisar diff e código real, explicar anotações, classes, métodos, configuração, transações, segurança e testes pertinentes. Não presumir que código gerado está correto.
5. Executar verificações apropriadas: compilação, testes, migrações, integração, qualidade e segurança. Corrigir falhas dentro do escopo; registrar o que não foi executado e a razão.
6. Atualizar documentação, ADRs quando aplicável e `08-PROGRESSO.md` no mesmo incremento. Registrar entregas, resultados reais, pendências, próxima tarefa e commit anterior quando pertinente. Não inventar hash do próprio commit antes de criá-lo.
7. Orientar o usuário a revisar `git status`/diff, adicionar arquivos pertinentes, realizar commit Conventional Commits em inglês e push. Confirmar remotamente quando solicitado. Retomar somente a próxima tarefa autorizada.

A tarefa não está concluída apenas porque o Codex informou sucesso. A Definition of Done de `06-TESTES.md` prevalece. Não abrir trabalho independente antes de concluir ou registrar bloqueio explícito da etapa corrente.

## 18. Estado, mudanças e critério geral de conclusão

O roadmap expressa o plano, não o estado real. `08-PROGRESSO.md` deve manter marco atual, tarefa atual e próxima tarefa exata, histórico cronológico, referências de commits, resultados de testes e pendências. Não manter percentuais arbitrários de implementação nem apagar evidências. Mudanças de ordem por dependência técnica são permitidas pelo mentor, com justificativa e atualização documental; mudança significativa de escopo, regra de negócio, custo ou execução externa exige autorização aplicável.

A versão 1.0 completa exige RF-001 a RF-021 implementados e testados, frontend integrado, segurança distribuída efetiva, documentação e contratos coerentes, CI/CD com gates, infraestrutura Kubernetes/Helm, observabilidade, procedimentos de operação e produção AWS efetivamente verificada conforme autorização. A falta de orçamento/autorização cloud não impede demonstrar a aplicação local, mas impede declarar concluída a etapa de produção.

Evidências de portfólio e de aprendizado devem distinguir competências praticadas neste projeto de experiência profissional anterior. Priorizar capacidade de explicar decisões, escrever/revisar código, diagnosticar falhas e reproduzir a aplicação, não quantidade de ferramentas no currículo.

### Referências complementares

- Spring Boot — Testcontainers: https://docs.spring.io/spring-boot/reference/testing/testcontainers.html
- Spring Boot — Cloud Deployment: https://docs.spring.io/spring-boot/how-to/deployment/cloud.html
- Spring Cloud: https://spring.io/projects/spring-cloud
- Angular: https://angular.dev/
- Kubernetes: https://kubernetes.io/docs/
- AWS EKS — boas práticas: https://docs.aws.amazon.com/eks/latest/best-practices/introduction.html
- Terraform: https://developer.hashicorp.com/terraform/docs

As referências técnicas orientam validação de versões e implementação no momento apropriado. As escolhas de stack e sequência seguem a documentação aprovada do projeto; a presença de tecnologias em vagas de mercado não substitui a avaliação de compatibilidade, necessidade e custos.
