# Portal do Colaborador — Segurança

**Versão-alvo:** 1.0  
**Status:** Diretrizes aprovadas e decisões técnicas consolidadas para implementação incremental.

## 1. Princípios e responsabilidades

- O `identidade-service` controla contas, credenciais, sessões, bloqueios, emissão de tokens e autorização das operações de identidade.
- O `colaborador-service` controla dados cadastrais e situação funcional, autoriza operações do seu domínio e coordena alterações cadastrais sensíveis.
- O `api-gateway` realiza roteamento, validação inicial de JWT, rate limiting e controles de entrada. Cada serviço de destino valida autenticação e autorização independentemente do Gateway.
- PostgreSQL é a fonte de verdade dos estados de segurança. Redis não é fonte de verdade de permissões, contas ou sessões.
- Negar acesso por padrão. Não considerar dados de identidade fornecidos arbitrariamente pelo cliente como confiáveis.
- Separar estado cadastral, ativação da conta e bloqueios de segurança independentes.

## 2. Autenticação de usuários

Utilizar Spring Security, autenticação por e-mail corporativo normalizado e senha, `AuthenticationManager`, `DaoAuthenticationProvider` e `PasswordEncoder`. O login é uma operação REST própria do portal, não o grant OAuth2 Resource Owner Password Credentials.

Somente contas ativadas, com situação funcional ativa e sem bloqueios impeditivos podem autenticar ou renovar sessões. Respostas de falha de login são genéricas. Para contas inexistentes, executar verificação de hash equivalente para reduzir diferenças de tempo observáveis.

Após autenticação, criar uma sessão persistente e emitir Access Token JWT e Refresh Token opaco. A criação da sessão deve verificar novamente o estado da conta e a versão das credenciais sob controle transacional, impedindo que login concorrente com revogação utilize credenciais desatualizadas.

## 3. Access Token

Utilizar Spring Security OAuth2 Resource Server e suporte JOSE/Nimbus. Emitir JWT assinado com RS256, chave RSA de no mínimo 2048 bits e identificador `kid`. Somente o `identidade-service` acessa a chave privada. Disponibilizar chaves públicas via JWKS.

| Claim | Conteúdo |
|---|---|
| `sub` | `pessoaId` imutável |
| `iss` | Emissor configurado por ambiente |
| `aud` | Audiência autorizada da API do portal |
| `iat` | Instante de emissão |
| `exp` | Instante de expiração |
| `jti` | Identificador único do token |
| `sid` | Identificador da sessão |
| `roles` | Papel `GERENTE` ou `COLABORADOR` |

Não incluir dados pessoais desnecessários. Validar algoritmo permitido, assinatura, emissor, audiência, expiração, consistência temporal e presença/formato das claims obrigatórias. Validar `nbf` se presente. Configurar tolerância de relógio limitada (inicialmente 30 segundos); não estender a validade efetiva de sessões revogadas ou expiradas. Diferenciar tokens de usuário e serviço por audiência e perfil de claims obrigatório, sem aceitar um no contexto do outro.

Chaves privadas devem ser persistentes entre reinicializações e compartilhadas de maneira segura entre réplicas autorizadas do emissor. Rotacionar usando novo `kid`, publicar a chave nova antes de começar a assinar e manter a pública anterior durante a validade dos tokens emitidos e tolerância de relógio. Em comprometimento, interromper uso e confiança na chave afetada, invalidar sessões pertinentes e garantir atualização dos validadores; não depender apenas da expiração do cache JWKS.

## 4. Sessões e Refresh Token

| Parâmetro | Valor inicial |
|---|---|
| Access Token | 5 minutos |
| Refresh Token | 7 dias |
| Duração absoluta da sessão | 30 dias |

Parâmetros configuráveis externamente. Aplicar expiração deslizante com limite absoluto; nenhum token deve ultrapassar o limite da sessão, inclusive seu prazo de inatividade.

Manter sessões independentes por login. Persistir identificador da sessão, conta associada, criação, última renovação, expiração por inatividade, expiração absoluta, revogação e motivo. Persistir histórico de Refresh Tokens com hash único, sessão, emissão, expiração e consumo/revogação. Nunca persistir Refresh Tokens em texto puro.

Gerar Refresh Tokens opacos com `SecureRandom`, 256 bits de entropia e codificação Base64 URL-safe. Armazenar SHA-256 do token. O token não pode acessar diretamente recursos protegidos.

A cada renovação, validar conta, sessão e token; consumir o token e persistir o sucessor na mesma transação. Serializar operações concorrentes de segurança por conta e sessão, com ordem consistente de locks. Em caso de reutilização de token previamente consumido de uma sessão ainda válida, revogar toda a sessão, registrar evento de segurança e exigir login. Confirmar a transação de revogação mesmo quando a resposta HTTP for erro de autenticação. Tokens desconhecidos não podem revogar sessões arbitrárias. Não repetir automaticamente uma renovação cujo resultado seja incerto; exigir novo login se necessário.

Manter histórico de tokens consumidos pelo menos até o fim da validade absoluta da sessão. Após esse prazo, aplicar política de limpeza e retenção de auditoria.

Logout atual revoga exclusivamente a sessão identificada pelo `sid`; logout global revoga todas as sessões da conta. Alteração e recuperação de senha revogam todas as sessões. Nenhuma operação de revogação retorna sucesso antes do commit. Logout e alterações de conta não podem restaurar tokens revogados.

### Base de persistência — Bloco 10A (notas para o futuro ADR de autenticação)

A migration V11 do identidade-service armazena sessões e histórico de refresh tokens, sem implementar autenticação ou emissão. Datas são `TIMESTAMPTZ`/`Instant`, e o hash é SHA-256 hexadecimal canônico com unicidade global. A escrita JDBC exige transação existente, como nos componentes de identidade já adotados. O estado persistido não concede acesso nem substitui a futura verificação de conta, credencial, restrições e sessão.

Os valores iniciais de 7/30 dias continuam configuráveis e serão aplicados pela futura orquestração: a migration não os fixa. Ela exige criação ≤ última renovação < expiração por inatividade ≤ expiração absoluta e limita cada refresh à janela da sessão. Triggers locais preservam o prazo absoluto original, a progressão temporal e marcas já persistidas de consumo/revogação, sem implementar rotação, reutilização ou serviços de revogação. Campos de consumo e revogação podem coexistir para preservar o histórico. Motivos são códigos internos sanitizados de até 64 caracteres; seu catálogo operacional será definido junto aos fluxos correspondentes.

FKs sem exclusão em cascata evitam apagar o histórico incidentalmente. Não há limpeza neste incremento; tokens consumidos devem permanecer pelo menos até o prazo absoluto da sessão. Futuras decisões de retenção, locks de autenticação, auditoria e fluxos de segurança serão formalizadas no ADR próprio quando implementadas. Não há token em texto puro, geração de refresh, endpoint ou configuração de Spring Security produtiva nesta fundação.

## 5. Validação de sessão e autorização

A cada requisição protegida de usuário, o serviço de destino valida o JWT e consulta o estado atual da sessão e conta. O `identidade-service` realiza a consulta localmente; o `colaborador-service` usa endpoint interno autenticado do `identidade-service`. Confirmar associação entre `sub`, `sid` e conta, situação funcional, ativação, bloqueios, papel vigente e prazos da sessão. Consultar a base primária, não réplica de leitura sujeita a atraso.

Aplicar Fail Closed: falha de integração, timeout ou indisponibilidade não autoriza acesso. Não utilizar cache positivo de sessões ou permissões. A validação local do JWT no Gateway não substitui a verificação no serviço de destino.

Utilizar `SecurityFilterChain` nos serviços MVC, `SecurityWebFilterChain` no Gateway reativo, `SessionCreationPolicy.STATELESS` nas APIs servlet e `@EnableMethodSecurity` / `@PreAuthorize` nos serviços de negócio. Converter `roles` em authorities `ROLE_GERENTE` e `ROLE_COLABORADOR`.

- GERENTE: operações administrativas autorizadas, respeitando restrições de negócio.
- COLABORADOR: consulta exclusivamente dos próprios dados funcionais por operação dedicada, além das funcionalidades de identidade permitidas ao titular.
- Identidade e propriedade derivam do contexto autenticado, nunca de um identificador arbitrário recebido do cliente.
- Tokens de serviço não conferem permissões administrativas de usuário.

HTTP 401 para credenciais inválidas, expiradas ou revogadas; 403 para identidade válida sem autorização; 429 para limites excedidos; 503 para impossibilidade temporária de verificar segurança. Padronizar erros em `05-CONTRATOS.md`, sem detalhes internos.

A revogação impede novas autorizações após seu commit, não cancela retroativamente requisições em execução. Operações críticas de alteração de segurança devem verificar novamente as condições relevantes no ponto de efetivação, com proteção transacional no serviço responsável.

## 6. Credenciais e política de senhas

Utilizar `DelegatingPasswordEncoder` com BCrypt como algoritmo de escrita padrão, identificador `{bcrypt}`, salt aleatório automático e fator de custo inicial 12. Validar desempenho antes de produção, mantendo custo mínimo 10. Permitir atualização de hash após autenticação bem-sucedida sem sobrescrever alterações concorrentes de senha.

- Mínimo de 15 caracteres e máximo de 72 bytes em UTF-8; rejeitar entradas maiores sem truncamento.
- Permitir espaços, Unicode e colagem de senhas. Não impor composição artificial nem troca periódica sem motivo de segurança.
- Rejeitar senhas comuns/comprometidas mediante lista local versionada ou mecanismo equivalente que não envie senhas em texto puro a terceiros.
- Não normalizar silenciosamente, registrar ou transmitir senhas em eventos.
- Alteração exige senha atual correta e nova senha diferente, conforme RF-021.

BCrypt foi escolhido por maturidade e integração com o ecossistema Java; a limitação de 72 bytes e a alternativa Argon2id devem constar na decisão arquitetural.

## 7. Ativação, recuperação e e-mail

| Configuração | Valor inicial |
|---|---|
| Convite de ativação | 24 horas |
| Token de recuperação | 15 minutos |
| Entropia | 256 bits (`SecureRandom`) |
| Persistência | SHA-256 do token |

Tokens são opacos, específicos por finalidade e conta, revogáveis e de uso único. Validar elegibilidade da conta, expiração e finalidade. Reemissão invalida tokens anteriores da mesma finalidade. Consumo e alteração de credenciais ocorrem na mesma transação. Ativação e recuperação não criam sessão automaticamente. Recuperação não ativa conta pendente nem remove bloqueios. Alteração de senha invalida tokens pendentes de recuperação.

Solicitação pública de recuperação ou reenvio deve retornar resposta genérica e não revelar existência, situação ou elegibilidade da conta. Aplicar rate limiting por origem e identificador normalizado.

Utilizar Spring Boot Mail, SMTP, Mailpit no desenvolvimento e Amazon SES em produção. Envio assíncrono com fila persistente de notificações (outbox local), retentativas limitadas e monitoramento. Para permitir reenvio após falha sem armazenar tokens em claro, proteger o conteúdo temporário necessário ao envio com criptografia autenticada e chave externa; excluir o conteúdo sensível após envio confirmado ou expiração. Não incluir tokens em eventos Kafka, logs ou auditoria. Entrega de e-mail pode ocorrer mais de uma vez, sem gerar novos tokens a cada tentativa de envio.

Links de ativação e recuperação apontam para origem HTTPS configurada pelo servidor; não construir links a partir de cabeçalhos arbitrários. Preferir token no fragmento da URL, lido pelo frontend e removido do histórico após captura; enviá-lo ao backend em corpo POST. Sem scripts de terceiros nessas páginas e com `Referrer-Policy: no-referrer`.

## 8. Segurança do frontend Angular

Utilizar SPA Angular e publicar frontend e API sob a mesma origem em produção. O cliente utiliza Access Token em memória e cabeçalho `Authorization: Bearer`. Refresh Token enviado exclusivamente por cookie `HttpOnly`, `Secure` em produção, `SameSite=Strict`, sem atributo Domain, com Path restrito ao conjunto de endpoints de autenticação que necessitam dele. Não armazenar credenciais em localStorage ou sessionStorage. Respostas de autenticação devem utilizar `Cache-Control: no-store`.

Proteger login, refresh e logout e outras operações autenticadas por cookie contra CSRF: verificar origem permitida e utilizar mecanismo CSRF do Spring Security com token enviado em cabeçalho pelo Angular. Disponibilizar obtenção inicial do token CSRF e renová-lo conforme fluxo. Não desativar CSRF globalmente por utilizar JWT; exceções somente para endpoints exclusivamente Bearer sem autenticação automática por cookies.

Implementar interceptor HTTP para anexar Access Token apenas à própria API. Coordenar renovação single-flight, inclusive entre abas (Web Locks e comunicação entre abas sem persistir tokens); em clientes sem coordenação suportada, falhar de forma segura e solicitar novo login quando necessário. Evitar retries automáticos de operações mutáveis não idempotentes. Guards e ocultação de componentes são controles de experiência, não autorização.

Restringir CORS a origens explicitamente autorizadas em desenvolvimento. Não utilizar origem curinga com credenciais. Aplicar CSP adequada ao Angular, proteção contra framing, HSTS em produção, `X-Content-Type-Options` e evitar bypasses de sanitização. Limpar estado local e cookie no encerramento de sessão conforme confirmação do servidor.

## 9. Comunicação autenticada entre microsserviços

Utilizar OAuth2 Client Credentials para chamadas internas, com suporte de Authorization Server do Spring Security compatível com Spring Boot 4 (Spring Authorization Server), OAuth2 Client e Resource Server. O `identidade-service` hospeda a emissão de tokens de serviço. Não utilizar password grant. O login REST próprio de usuários e a emissão de seus JWTs compartilham infraestrutura de chaves, mas possuem fluxos e validação distintos.

Cada aplicação possui client ID e secret exclusivos, registro persistente e scopes mínimos por operação. Armazenar secrets de clientes por hash no emissor e disponibilizar as credenciais originais somente ao cliente autorizado por gestão externa de segredos. Utilizar token JWT de serviço com RS256, audiência interna específica, subject identificando o cliente, scopes e validade inicial de 5 minutos, sem refresh token ou sessão de usuário. Reutilizar token de serviço até próximo da expiração; não emitir a cada chamada.

Exigir audiência, scopes e identidade do serviço autorizado em endpoints internos. Para alterações iniciadas por usuário, encaminhar contexto do ator de forma autenticada; operações críticas devem validar sua identidade/permissão no serviço responsável, sem confiar em cabeçalhos públicos. Rotação e comprometimento de credenciais de serviço exigem procedimento de bloqueio do cliente e invalidação efetiva de tokens internos, com verificação de cliente habilitado para operações críticas.

Proteger comunicação HTTP com TLS, inclusive interna em produção. Restringir rede por NetworkPolicy e Security Groups. Não rotear endpoints internos nem o endpoint de emissão de tokens de serviço pelo Gateway público.

## 10. Consistência distribuída de segurança

Aplicar Saga Orquestrada persistente no `colaborador-service`, com identificador de operação, estado, versão, dados mínimos de reconciliação e retentativas. Não manter transação de banco aberta durante chamada HTTP. Serializar alterações sensíveis por pessoa e impedir operações conflitantes enquanto existir transição pendente. Registrar solicitações com idempotência e rejeitar repetição com parâmetros divergentes.

### 10.1. Inativação

1. Registrar intenção persistente, reservando a transição e validando regras cadastrais.
2. Solicitar ao `identidade-service` bloqueio cadastral por operação/versionamento via HTTP autenticado. A identidade registra o bloqueio, revoga todas as sessões e invalida tokens de finalidade incompatível na mesma transação. Proteger continuidade administrativa conforme seção 11.
3. Após confirmação durável, concluir situação cadastral inativa e evento Outbox em transação local.
4. Publicar evento Kafka e reconciliar o estado final; preservar possibilidade de recuperação de qualquer etapa.

Falhas ou respostas perdidas não permitem inferir sucesso. Consultar resultado da operação idempotente e retomar. Não desbloquear automaticamente uma conta após falha parcial. Se a conta ainda não foi provisionada, persistir a restrição cadastral/versionamento de modo que provisionamento posterior não habilite acesso indevido.

### 10.2. Reativação

Concluir a alteração cadastral ativa e evento Outbox antes de retirar o bloqueio cadastral correspondente na identidade. A identidade só permite acesso após confirmação da versão e transição esperadas. Preservar bloqueios independentes e situação pendente de ativação; não restaurar sessões anteriores. Reportar conclusão apenas após confirmação da identidade.

### 10.3. Alterações sensíveis

CPF e matrícula: autorização administrativa, validação de unicidade, reautenticação recente do ator (senha atual, prova de curta duração vinculada à sessão e operação, sem repassar senha a outro serviço) e auditoria. Não alteram identificador interno.

E-mail corporativo: tratar por saga, com reserva da unicidade no cadastro e na identidade, bloqueio temporário de alteração, revogação de sessões e de convites/recuperações anteriores antes da conclusão. Após commit cadastral, aplicar novo e-mail na identidade, retirar somente a restrição temporária correspondente e emitir notificações sem credenciais. Conta previamente ativada permanece ativada; conta pendente recebe novo convite se elegível. Não disponibilizar login pelo novo e-mail antes da conclusão cadastral. Manter bloqueios independentes. Caso falhe parcialmente, manter estado seguro e reconciliar, sem liberar reservas prematuramente.

### 10.4. Kafka e recuperação

Eventos cadastrais não podem retirar restrições de segurança ou concluir transições críticas por si sós. Usar `operationId` e versões monotônicas para vincular confirmação síncrona, eventos e reconciliação. Consumidores idempotentes ignoram estados antigos e preservam bloqueios próprios. Persistir resultados de comandos idempotentes até não haver possibilidade de repetição efetiva; rejeitar comandos antigos mesmo após limpeza. Monitorar operações pendentes e encaminhar falhas persistentes para intervenção administrativa auditada.

## 11. Continuidade administrativa e bootstrap

O `identidade-service` é o ponto de serialização das mudanças de elegibilidade administrativa: manter uma linha de controle transacional da organização, bloqueada antes de alterações que reduzam o conjunto de gerentes aptos. Usar locks PostgreSQL/JPA pessimistas e ordem de aquisição definida. Gerente apto possui conta ativada, estado funcional efetivamente ativo, papel GERENTE e ausência de bloqueio impeditivo ou transição que suspenda acesso; não depende de possuir sessão aberta.

Rejeitar operações administrativas que deixem a organização sem gerente apto e impedir autoativação/autoinativação. Incluir todas as transições que afetem elegibilidade, não apenas inativação cadastral. Revogar sessões por logout ou senha não retira elegibilidade se a conta ainda puder autenticar. Limites de tentativas devem ser temporários e não bloquear permanentemente o último gerente. Em incidente real de comprometimento, não manter credenciais comprometidas ativas para satisfazer a contagem: acionar recuperação excepcional auditada. A garantia de continuidade aplica-se às operações administrativas controladas após inicialização; não garante disponibilidade durante falhas externas ou incidentes.

Bootstrap: Kubernetes Job executa `ApplicationRunner` do `colaborador-service` com profile dedicado e sem servidor web. Usar configuração protegida, trava/registro único de inicialização persistente, validações cadastrais e Outbox. Criar somente o primeiro gerente, com conta provisionada via Kafka e convite por e-mail. Antes da ativação inicial, permitir apenas esse fluxo controlado; não expor administração pública. Reexecução idempotente não cria outro gerente. Em desenvolvimento, usar a mesma rotina no Docker Compose.

Recuperação excepcional: rotina operacional separada, executada por operador autorizado com IAM/RBAC restritos, autorização explícita, referência de incidente e auditoria; restaurar acesso por convite/recuperação controlada, nunca por senha fixa ou elevação pública. Detalhar runbook em `09-OPERACAO.md` antes de produção.

## 12. Redis e proteção contra abuso

Utilizar Spring Data Redis e rate limiting distribuído no Spring Cloud Gateway (Redis RateLimiter). Complementar no `identidade-service` por conta/identificador e finalidade, com operações atômicas e TTL. Não utilizar IP como único critério; confiar em cabeçalhos de encaminhamento somente de proxies autorizados.

Parâmetros iniciais configuráveis: login 5 falhas por identificador em 15 minutos e 30 por IP em 15 minutos; recuperação/reenvio 3 por identificador por hora e 20 por IP por hora; ativação, refresh e reautenticação com limites por IP e sessão/identificador aplicável, inicialmente 30 por minuto por IP e 10 por minuto por sessão/identificador. Implementar proteção progressiva e temporária, sem bloqueio permanente induzido por terceiros. Não revelar existência de conta. Em falha do limitador crítico, rejeitar temporariamente novas tentativas sensíveis com 503. Ajustar limites por testes e monitoramento; não tratar os valores como metas de capacidade.

Utilizar Spring Cache e Redis para consultas de setores, inicialmente detalhes por ID e TTL de 60 segundos, com invalidação após commit, chaves separadas por ambiente/domínio e fallback de leitura ao PostgreSQL. Autorizar antes de acessar o cache. Validações de situação ativa, integridade, unicidade, sessões e decisões de segurança consultam dados autoritativos. Não usar cache de dados pessoais na primeira entrega. Documentar consistência eventual e estratégia de invalidação em `03-ARQUITETURA.md`; ampliar cache somente após medição.

## 13. Infraestrutura, AWS e segredos

- Desenvolvimento: Docker Compose com PostgreSQL, Kafka, Redis e Mailpit; credenciais locais não reutilizadas fora de desenvolvimento.
- Produção-alvo: Amazon EKS, VPC com serviços e dados em sub-redes privadas, balanceador HTTPS (ALB), ACM, RDS PostgreSQL, MSK, ElastiCache compatível com Redis OSS e SES. Manter apenas entrada autorizada publicamente. Registry AWS ECR como destino de publicação para deploy na AWS; promover o mesmo digest de imagem aprovado.
- Utilizar Terraform para infraestrutura e Helm para recursos Kubernetes. Isolar ambientes e contas/credenciais; não utilizar dados reais de produção em testes.
- IAM de menor privilégio, EKS Pod Identity ou mecanismo equivalente, RBAC Kubernetes restrito e GitHub Actions autenticado na AWS via OIDC, sem chaves AWS permanentes no pipeline.
- AWS Secrets Manager e KMS para segredos e criptografia; disponibilizar secrets somente aos workloads autorizados, preferencialmente por volume CSI, e prever rotação/reload. Não versionar secrets, arquivos de configuração sensíveis ou state Terraform contendo credenciais. Proteger state remoto com criptografia, controle de acesso e locking.
- TLS para HTTP, PostgreSQL, Kafka e Redis em produção, autenticação de clientes e permissões próprias por aplicação. ACLs Kafka restritas aos tópicos necessários. Habilitar criptografia em repouso e backups protegidos.
- Pods não root, privilégios mínimos, NetworkPolicy com negação padrão e regras explícitas para fluxos necessários. Actuator e interfaces administrativas restritos à rede operacional.
- Configurar AWS Budgets e alertas antes de provisionar; aprovar custos e dimensionamento em `09-OPERACAO.md`. Serviços gerenciados podem gerar custos contínuos. Infraestrutura de aprendizado deve poder ser destruída com segurança, preservando dados necessários.

## 14. Auditoria, privacidade e monitoramento

Registrar login e falhas, ativação, recuperação, alteração de senha, logout, reutilização de token, bloqueios, mudanças sensíveis, bootstrap e recuperação administrativa. Registrar tipo, instante UTC, ator, alvo, resultado, motivo não sensível, identificador da operação e trace ID. Para mudanças de estado, persistir auditoria local na mesma transação da alteração; encaminhamento externo pode ser assíncrono. Restringir acesso e alteração dos registros.

Não registrar senhas, hashes de senhas, tokens completos, cookies, cabeçalhos Authorization, segredos ou dados pessoais desnecessários. Evitar identificadores pessoais em labels de métricas. Configurar alertas para falhas de segurança, reutilização de refresh, operações de saga pendentes, falhas de e-mail, indisponibilidade de validação e abuso de endpoints. Política inicial de retenção de auditoria de 180 dias, configurável e sujeita à avaliação de finalidade, LGPD e requisitos institucionais antes de produção.

## 15. Testes de segurança obrigatórios

Utilizar Spring Security Test, JUnit, Mockito, MockMvc/WebTestClient, Testcontainers (PostgreSQL, Kafka, Redis) e WireMock conforme a natureza do teste.

- Login válido/inválido, conta pendente/inativa/bloqueada, respostas genéricas e limites de abuso.
- JWT inválido, expirado, assinatura incorreta, `iss`/`aud` incorretos, claims ausentes, troca indevida de tokens de serviço e usuário.
- RBAC e acesso a recursos alheios; tentativa de contornar o Gateway; scopes internos insuficientes.
- Refresh simultâneo, reutilização, expiração absoluta/deslizante, logout individual/global e corridas entre login/refresh e revogação.
- Ativação/recuperação de uso único sob concorrência e revogação após troca de senha.
- Saga interrompida em cada etapa, timeout com commit remoto, repetição de comandos e eventos antigos/duplicados, reativação com bloqueio independente, provisionamento concorrente com inativação.
- Inativação concorrente de gerentes, último gerente apto, bootstrap repetido e recuperação excepcional autorizada.
- Falha de Redis e do serviço de identidade, invalidação de cache cadastral, CSRF/CORS/cookies e rotas internas inacessíveis externamente.
- Rotação de chaves, isolamento de ambientes, ausência de segredos em logs, imagens e respostas.

## 16. Referências e implementação incremental

- Requisitos: `02-REQUISITOS.md`, RF-001 a RF-021.
- Arquitetura: `03-ARQUITETURA.md` (atualizar para refletir frontend, Redis, Authorization Server e AWS).
- Spring Security: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html
- Spring Boot OAuth2: https://docs.spring.io/spring-boot/reference/security/oauth2.html
- OWASP Password Storage: https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- OWASP Session Management: https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html
- AWS EKS Security: https://docs.aws.amazon.com/eks/latest/best-practices/security.html

Implementar somente os mecanismos exigidos pelo incremento correspondente. Definir contratos REST/Kafka e testes de aceite antes do código que os utiliza. Registrar ADRs de decisões significativas. Validar versões compatíveis das dependências, parâmetros de desempenho, configurações definitivas de infraestrutura e custos antes de cada entrega aplicável. Este documento não indica que mecanismos já foram implementados ou testados.

## Proteção de dados nos logs JDBC — M02.03

No runtime, as categorias org.hibernate.orm.jdbc.error/warn/batch e as categorias
de valores bind/extract ficam OFF. As duas primeiras emitem mensagens SQL brutas;
batch pode incluir exceção/registro e bind/extract expõem parâmetros/valores em
nível detalhado. Não é desativação global do Hibernate: inicialização, ORM,
transações e diagnósticos não sensíveis permanecem. PessoaService emite somente
códigos estáveis de conflito ou ERRO_PERSISTENCIA_PESSOA, sem DTOs, valores ou
throwables. A correlação trace/span é a nativa já existente quando há contexto real.

Teste de regressão escrito captura eventos Logback, mensagens, throwable e MDC
durante três violações reais de unicidade concorrente. Execução pendente no CI;
não representa auditoria integral de todos os logs ou controles do PostgreSQL.
Antes da publicação, revisar separadamente logs de erro/statement/parâmetros do
servidor PostgreSQL, retenção, acesso, coletores e infraestrutura. Não transportar
SQL bruto ao logging da aplicação nem habilitar bind/extract com dados pessoais.

## Resultados idempotentes — M02.04

Respostas persistidas podem conter CPF/telefone e exigem controles de acesso e
retenção equivalentes aos cadastros. Hash de entrada não é anonimização nem deve
ser logado. Não guardar entrada bruta, credenciais, tokens ou provas. A allowlist
de DTOs impede incluir esses campos no hash. Ator é contexto interno agora; API
futura exige autenticação e autorização atual antes de qualquer replay, sem ator
arbitrário no corpo. Recursos equivalentes resolvem o mesmo UUID lógico.

Logs de parâmetros JdbcTemplate também são restringidos na categoria
StatementCreatorUtils; não reduzir o controle a apenas logs Hibernate. Payload,
hash, resultado e SQL bruto não devem entrar em logs. Snapshot Kafka expõe apenas
e-mail/papel/situação, sem demais dados pessoais. Testes de regressão escritos;
execução integrada e controles do servidor PostgreSQL continuam pendentes.

## Preparação HTTP isolada — M02.05

Controllers administrativos fora do scan e sem feature flag/profile de bypass.
Testes importam os tipos e política de papel exclusivamente no classpath de teste,
usando Spring Security Test e CSRF padrão; não é autenticação JWT/sessão real.
Ator UUID vem apenas do Principal; body/header não pode substituí-lo. Cadastros
passam pela orquestração idempotente/Outbox. Pessoas usam no-store e não expõem
CPF/telefone em resumo; erros seguem mensagens fixas sem dados pessoais/SQL.
M04 deverá implementar controles reais antes de qualquer importação produtiva.
A ausência de endpoints é testada no contexto normal; não declara isolamento de
rede ou autorização implantada. Logs PostgreSQL e divergência de formatos de
e-mail antes do produtor Kafka permanecem pendências explícitas.

### Kafka Producer e proteção de dados — M03.01

Outbox contém somente envelope/snapshot mínimo permitido. Schema oficial validado
antes de gravar e enviar. Erros de entrada/estrutura não expõem mensagens do
validador. Eventos legados inválidos não são editados ou descartados automaticamente.
Listener do produtor usa código fixo, sem chave/payload/Throwable; KafkaTemplate
em INFO evita DEBUG/TRACE com record. Métricas sem labels de IDs/PII. W3C vem da
observação real de publicação, não de cabeçalhos HTTP copiados ou contexto histórico
fabricado; sem persistência de Bearer, cookies ou baggage arbitrário. Exportação
externa permanece desabilitada. TLS/SASL/ACL, segurança dos consumidores e logs
PostgreSQL/infraestrutura exigem configuração antes da publicação. APIs continuam
fora do scan e não há autenticação/autorização produtiva nova.

### Identidade M03.02 — limites de segurança

Conta PENDENTE não autentica. Ativação, snapshot e restrições são independentes;
eventos não removem fences nem concedem acesso. SHA-256 da Inbox vincula campos
conhecidos sem copiar payload pessoal, com acesso/retencão sujeitos aos controles
operacionais e horizonte mínimo90dias. Processamento transacional e parada fail-closed
preservam registro com erro até recuperação autorizada. Logs recebem códigos, sem
mensagem SQL/corpo/exceção encadeada; métricas sem labels pessoais. Banco/usuário
isolados, sem FK/acesso a cadastro. Proteção dos logs PostgreSQL, autenticação,
autorização/TLS/ACL, credenciais/sessões e fluxos de convite/ativação permanecem
pendentes das respectivas etapas; não foram simulados em produção.

### M03.03 — quarentena e material de recuperação

Quarentena durável por pessoa bloqueia efeitos/eligibilidade sob a mesma âncora de
provisionamento e recuperação; não remove restrições/fences independentes. Material
mínimo do contrato, imutável, até64KiB, sem headers/campos arbitrários, armazenado no
banco de identidade com PUBLIC sem privilégios; não é log/artifact. Material inseguro
não libera offset. DLT carrega apenas metadados sanitizados, sem payload/pilha/SQL.
Categorias específicas que emitem valores foram restringidas (incluindo
FailedRecordTracker); diagnóstico próprio por códigos, métricas sem IDs e traces
reais preservado. Não desabilitado indiscriminadamente todo o logging.

Profile de recuperação é exclusivo/sem web e depende de autorização externa IAM/OS
e acesso temporário ao ambiente. Responsável informado serve somente à auditoria,
não prova autorização. Argumentos malformados e rejeições recebem mensagens/códigos
seguros; auditoria registra responsável/motivo/UTC/resultado sem credenciais. Nunca
editar evento, regenerar eventId ou retirar fence para forçar sucesso. Mantidos Inbox
mínimo90dias e pendências sem descarte automático; auditoria referência180dias e
revisão LGPD/retencão terminal antes de produção. Criptografia/backup, IAM/ACLs reais
e proteção dos logs do servidor PostgreSQL/infraestrutura continuam pendentes;
validação de logs da aplicação não comprova esses controles. Não há autenticação,
autorização pública, convite ou ativação implementados por este incremento.

### Implementação M03.04 — credenciais e material de convite

BCrypt12 (configurável10–14 nesta fase), prefixo{bcrypt}, salt nativo;15 pontos de códigoUnicode/72bytesUTF-8, sem normalização. Lista local100mil hashes SecLists/MIT, commit/checksums em src/main/resources/security/README.md; não equivale a cobertura universal de senhas comprometidas. Nunca consultar senha externamente. Argon2id permanece alternativa documentada; futura mudança exige encoder/constraint compatíveis, não atualização automática no login agora.

Token32bytes CSPRNG/Base64URL43chars canônicos, SHA-256, finalidadeATIVACAO/24h/estados explícitos; índice único ativo semNOW(). AES-256-GCM nativo protege somente o token temporário (cifra59bytes, nonce12bytes, tag128bits). AAD vincula notificação/conta/token/finalidade/versão. Chave externa, versões antigas somente para leitura. Material limpo logicamente após envio/expiração/revogação/consumo/falha terminal; WAL/backups podem conter versões antigas cifradas e exigem retenção/criptografia/controlos externos antes da publicação.

Auditoria de alterações é atômica com efeitos; rejeições após rollback têm auditoria separada ordinária com conta nula e código seguro, sem token/hash/senha ou identidade presumida. Falha nessa auditoria não concede acesso e gera alerta sanitizado. Métricas sem IDs/dados pessoais, logs estruturados e Observation real; SMTPdebug proibido, Angus/SpringMail emWARN e categorias JDBC/Hibernate sensíveis preservadas. Não registrar MailSendException ou SimpleMailMessage brutos, pois podem conter corpo/destinatário.

Serviços internos apenas. Ativação não remove restrições/fences, não muda cadastro/papel, não emite sessão/JWT. Reenvio não retorna token e não revela elegibilidade. Rate limiting, autenticação/autorização pública, frontend, SES e proteção de logs do servidorPostgreSQL continuam pendentes nos marcos próprios.

### M03.05 — limites operacionais e continuidade

Bootstrap depende de autorização externa do executor (SO e futuroIAM/RBAC), não da identificação declarada do operador. Dados pessoais entram exclusivamente por arquivo0400/0440 montado read-only; nenhum segredo/papel/situação arbitrário em CLI. HMAC-SHA256 com chave aleatória externa protege comparação de entrada canônica de baixa entropia; não é anonimização e sua chave deve ser preservada/versionada para replay. Sem reset/adotar gerente legado ou recuperar acesso por novo bootstrap.

Guarda administrativa aplica restrição e verifica último gerente apto na mesma transação, sob organização→pessoa; não aceitar consulta booleana anterior como autorização. Apto exige GERENTE/ATIVA/cadastroATIVO/credencial e ausência de restrições/quarentena não resolvida; sessão e igualdade de versões não participam. Contenção técnica e isolamento Kafka não são impedidos pela guarda. Entrada administrativa ainda é interna, sem autenticação/autorização pública implementada. LogsPostgreSQL e controlesIAM/Kubernetes produtivos continuam pendentes.

### Bloco 10B — Identidade interna para Spring Security

Somente `spring-security-core` foi adicionado, sem versão explícita: BOM Spring Boot4.1.3 resolve Core/Crypto7.1.3. Sem starter-security/web, filtros, login padrão ou credencial gerada. APIs verificadas no JAR efetivo e no [código oficial7.1.3](https://github.com/spring-projects/spring-security/tree/7.1.3/core/src/main/java/org/springframework/security/authentication/dao).

UserDetailsService consulta o banco primário por e-mail normalizado em uma única instrução, com credencial e estados/restrições/quarentena. Principal não é entidade JPA, não guarda e-mail e usa pessoaId como username; authorities vêm exclusivamente do papel persistido. Hash é transitório, ignorado pelo Jackson, excluído do toString e apagável via CredentialsContainer. Ausência de conta ou credencial usa a mesma exceção sanitizada; falha de dados permanece erro interno distinto e fail-closed.

A V12 adiciona versão da credencial porque criada_em não identifica, sozinha, uma mudança concorrente de hash. O banco incrementa a versão somente quando o hash muda; não implementa rehash. A futura criação da sessão deverá bloquear/reler conta, credencial e proteções, comparar versões e revalidar elegibilidade. Mutações futuras devem atualizar a credencial existente condicionalmente, preservando sua revisão; exclusão/recriação não é fluxo suportado para troca de senha. Este snapshot não é autorização definitiva para emitir tokens.

#### Núcleo interno de autenticação — Bloco 10B

`ConfiguracaoAutenticacao` publica AuthenticationManager/ProviderManager/DaoAuthenticationProvider usando a mesma instância DelegatingPasswordEncoder de `Senhas`, sem duplicar parâmetros de BCrypt. UserCache é nulo, credenciais são apagadas no sucesso e UserDetailsPasswordService permanece no NOOP nativo: nenhum rehash ou alteração de credencial ocorre neste incremento.

A implementação 7.1.3 executa comparação de senha mesmo quando as verificações de estado falham (`alwaysPerformAdditionalChecksOnUser=true`) e usa hash BCrypt substituto para conta/credencial inexistente. A aplicação traduz desconhecido, senha incorreta, pendência, inatividade, restrição e quarentena para `AUTENTICACAO_INVALIDA`, sem causa original. Falha de infraestrutura resulta em `AUTENTICACAO_INDISPONIVEL`, sem autorizar acesso. Isso reduz diferenças observáveis; não promete tempo constante, sobretudo durante inicialização do hash substituto, custos históricos diferentes ou latência de banco. Não há sleep artificial.

Somente e-mail é normalizado (trim/Locale.ROOT). A senha mantém espaços e Unicode, com mínimo de15 pontos de código, máximo de72bytes UTF-8 e rejeição de sequências inválidas antes do encoder. A lista de senhas proibidas continua na criação/alteração, sem reaplicá-la arbitrariamente à comparação de credencial já persistida. A cópia de senha pertencente ao serviço é apagada; o chamador deve descartar sua própria entrada após uso. Request interno possui toString sanitizado, campos sensíveis ignorados pelo Jackson e serialização Java proibida. Principal não expõe hash em Jackson/serialização Java; ProviderManager apaga o hash em memória após sucesso. Logging das categorias DaoAuthenticationProvider e ProviderManager fica emINFO porque DEBUG/TRACE nativo pode incluir o identificador de entrada ou detalhes de falhas; não habilitar esses níveis em produção.

O serviço retorna somente contaId, pessoaId, papel e versões de conta/credencial. Authorities de papel são `ROLE_GERENTE` ou `ROLE_COLABORADOR`; o Authentication nativo pode incluir `FACTOR_PASSWORD`, metadado do mecanismo que não cria outro papel de negócio. Não há cache positivo, sessão, token ou SecurityContext HTTP persistente. O snapshot é preliminar: mudança concorrente durante BCrypt exige releitura transacional futura antes de criar sessão. Atualização futura de hash deve usar locks/versão e escrita condicional, sem sobrescrever alteração concorrente; não está implementada aqui.

### Bloco10C–F — implementação em validação

ADR-025 é a referência do desenho implementado; o núcleo transacional passou nos testes PostgreSQL focados e a validação final integrada foi aprovada localmente. A migrationV13 aditiva preserva e revoga sessões legadas sem revalidação, adiciona revisão da credencial por sessão e índice único de refresh não consumido/não revogado. Revisões de credencial passam a usar sequência monotônica global para impedir restauração de um snapshot antigo após exclusão/reinserção da credencial; V12 e scripts anteriores não são alterados. A revisão é marcador interno, não segredo nem autorização.

Ordem implementada: pessoa→conta→credencial→sessão→refresh→auditoria; não adquirir organização depois da pessoa. Revogação global avança fence da conta, incluindo quando não houver sessão ativa, para invalidar provas anteriores à operação; repetir não restaura sessões nem modifica revogação original. Contenção técnica/quarentena revoga na própria transação; recuperação não restaura sessões. Métricas são pós-commit e falha nelas é diagnosticada sem transformar commit de segurança já confirmado em erro de emissão. Não há limpeza do histórico. Os testes reais verificam locks, rollback, concorrência e preservação de restrições. Relatórios finais e alcance da validação integrada estão no progresso; CI novo continua obrigatório.


A consulta interna de sessão verifica conta, pessoa, papel vigente, ativação, situação, credencial/revisão, restrições e quarentena no primário; não usa cache positivo. Mudanças que tornem a conta inelegível impedem criação e renovação. Contenções existentes de restrição/quarentena revogam sessões na mesma transação; recuperação não as restaura. A invalidação imediata dos access tokens perante APIs depende da validação autoritativa e segurança HTTP da M04.02/M04.03. Não há endpoint de login/refresh/logout/JWKS neste incremento.


### Fundação de clientes de serviço — Bloco11A

V14/ClientesServico persistem registro oficial com hash BCrypt e cliente inicialmente bloqueado; somente Client Credentials/client_secret_basic, sem redirects, wildcard ou grants de usuário/refresh. Scopes são subconjunto explícito da seção9 dos contratos; não há emissão de tokens ou endpoints neste incremento. As propriedades padrão de refresh do modelo TokenSettings não habilitam o grant, que é proibido por validação e constraint. TTL de acesso1s–5min, inicial5min. O operador autorizado externamente deve gerar material forte exclusivo por aplicação e encaminhar somente hash ao registro; original apenas no gestor externo de segredos do cliente. Nunca usar RegisteredClient como DTO/log, pois contém hash acessível ao framework.

Habilitação/bloqueio são persistentes e não são alterados por atualização de secret. Rotação futura usa client_secret_expires_at e gravação nativa; invalidação efetiva de tokens emitidos, auditoria/procedimento produtivo e autenticação/autorização HTTP ficam pendentes para a continuidade da M04.02. Não há clientes padrão, credenciais conhecidas, endpoint administrativo ou bypass de configuração. [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md).


### Componentes internos de autenticação de aplicações — Bloco11B.1

ClientSecretAuthenticationProvider/ProviderManager nativos privados usam o repositoryV14 e PasswordEncoder existente, sem rehash automático, contexto HTTP ou sessão de usuário. Somente Basic/Client Credentials; validação oficial de scopes, erros sanitizados e negação em falha de persistência. Snapshot de cliente não é autorização de emissão: bloqueio/rotação concorrentes exigem revalidação no próximo bloco. AuthorizationServerSettings só prepara issuerHTTPS explícito e paths, sem registrar endpoints. Nenhum token é emitido antes da audiência/claims/assinatura e demais controles11B.2. [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md).

### M04.02 — Controles implementados e limites

JWT de serviço tem typ at+jwt, token_use=service, client_id/sub da aplicação, client_rev, issuer fixo, audience interna específica, iat/nbf/exp/jti e scopes autorizados; RS256/kid, validade máxima5min. Não contém sid, roles de usuário ou dados pessoais. JWT de usuário não passa pelo decoder de serviço, mesmo com chaves compartilhadas. Endpoint interno exige também subject do cliente autorizado, não somente scope. Sem cache positivo: bloqueio, rotação ou retirada de permissão invalidam tokens já assinados pelo epoch PostgreSQL; reabilitação não os restaura.

CSRF permanece habilitado, com exceções gerenciadas pelos configurers oficiais. Basic exige ainda admissão servidor-servidor (marcador não simples e recusa de navegador), conforme a correção residual abaixo. Issuer não deriva de Host/Forwarded. Em prod/staging as cadeias específicas exigem transporte realmente seguro, sem confiar em X-Forwarded-Proto arbitrário. TLS/CA/hostname do cliente não são relaxados; HTTP exige loopback, dev/test e permissão externa explícita. Não há login interativo, sessão HTTP, refresh de serviço, introspecção, consentimento ou registro público de clientes.

Falha de banco na validação não significa sessão inválida: retorna503. Aplicação não autorizada recebe401/403. Cliente cadastral não converte essas falhas em credenciais inválidas do usuário e jamais usa fallback positivo. Corpo, secrets e tokens não entram em logs, métricas ou auditoria. Material privado permanece exclusivo da identidade; fixtures e chaves descartáveis do harness não integram o artefato produtivo. Controles de logs PostgreSQL/infraestrutura, gestão externa de segredos, IAM/RBAC, políticas de rede e TLS produtivo permanecem requisitos de publicação. M04.03 ainda deverá verificar JWT de usuário e consultar o estado autoritativo em todas as rotas protegidas.

### Correção residual M04.02 — CSRF e chamadas servidor-servidor

As exceções manuais de CSRF foram removidas. Os configurers oficiais do Spring Security7.1.3 gerenciam suas exceções: Authorization Server para seus endpoints; Resource Server para requisições reconhecidas pelo conversor Bearer. O CsrfFilter padrão permanece nas duas cadeias restritas. Isso não equivale a validar token CSRF no endpoint de Client Credentials: HTTP Basic pode ser enviado automaticamente por navegadores e STATELESS, isoladamente, não o protege.

O POST /oauth2/token exige adicionalmente um único `X-Portal-Service-Request: 1`. É um marcador público, não simples para CORS, sem valor de autenticação ou identidade. Navegador cross-origin não pode adicioná-lo em formulário simples; preflight não recebe permissões CORS. Ambos os POSTs rejeitam qualquer Origin (inclusive literal null), Referer ou header Sec-Fetch-*. Esses controles residem na aplicação, antes dos filtros de autenticação, preservando a exigência TLS de prod/staging. Não dependem do futuro Gateway. GET JWKS continua público e não concede CORS de navegador.

O endpoint interno lê Bearer exclusivamente de Authorization pelo DefaultBearerTokenResolver oficial, com parâmetros de URL e formulário explicitamente desautorizados. Cookies não recuperam SecurityContext nem autenticam. Guarda antecipada usa o mesmo conversor oficial apenas para rejeitar ausência/sintaxe inválida com401 antes do CsrfFilter, evitando criação de sessão pela rejeição CSRF padrão. Essa guarda não autentica: assinatura, perfil, revisão do cliente e autorização continuam exclusivamente no Resource Server. Bearer inválido401, permissão insuficiente403, falha de infraestrutura503. Não há desativação global, matcher artificial ou alteração da política futura de endpoints com cookies.

Referências: [CSRF 7.1](https://docs.spring.io/spring-security/reference/7.1/servlet/exploits/csrf.html), [AuthorizationServerConfigurer 7.1.3](https://github.com/spring-projects/spring-security/blob/7.1.3/config/src/main/java/org/springframework/security/config/annotation/web/configurers/oauth2/server/authorization/OAuth2AuthorizationServerConfigurer.java), [ResourceServerConfigurer 7.1.3](https://github.com/spring-projects/spring-security/blob/7.1.3/config/src/main/java/org/springframework/security/config/annotation/web/configurers/oauth2/server/resource/OAuth2ResourceServerConfigurer.java). Código-fonte e bytecode das dependências locais conferidos; nova aprovação do Sonar permanece pendente.

### Fundação de JWT de usuário — Bloco12A

Decoders específicos e qualificados validam RS256/kid/at+jwt, issuer, audiência exclusiva, UUIDs canônicos sub/sid/jti, iat/exp obrigatórios, coerência temporal e nbf opcional. Tolerância30s; duração máxima acompanha o emissor (default5min, configurável até o limite já aprovado15min). Roles continuam lista com exatamente GERENTE ou COLABORADOR; claims de serviço não são compatíveis. Authorities são ROLE_GERENTE/COLABORADOR; scopes nunca viram papel. O decoder de serviço mantém seu perfil e sua verificação autoritativa de cliente.

Identidade usa apenas publicSource local. Cadastro usa JWKS externo validado, sem chave privada, discovery por claims ou redirects, com TLS/CA/hostname padrão e timeouts. Cache contém somente chaves públicas. portal.jwt-usuario.kids-bloqueados impede confiar em kid comprometido; aplicar configuração e reiniciar/substituir todas as réplicas, sem aguardar TTL do cache. Retirar a chave do conjunto local confiado na identidade (dos dois perfis), não apenas do JWKS HTTP, e seguir rotação/invalidação de sessões autorizada. Ver ADR-027 e operação.

A assinatura ainda não autoriza requisições: a composição autoritativa do12B está implementada, mas sua conexão às cadeias HTTP, RBAC e titularidade dependem dos próximos incrementos. Nenhuma cadeia geral, endpoint ou política CSRF pública foi criada.

### Composição autoritativa da autenticação — Bloco12B

AutenticacaoJwtUsuario usa JwtAuthenticationProvider/ProviderManager e consulta a sessão no JwtAuthenticationConverter, após criptografia e antes de construir o principal autenticado. authoritiesUsuario exige a mesma verificação; não há manager/provider global adicional ou fallback. Sub/sid/jti/papel derivam exclusivamente das claims verificadas. Autoridades de usuário não derivam de scopes; a cadeia de serviço mantém seu converter explícito.

Identidade reutiliza FluxoSessoes no primário e comparação compartilhada do papel com o endpoint interno. Cadastro reutiliza ClienteIdentidade/ValidadorSessaoInterna, token OAuth2 de aplicação e resiliência existentes. Cada autenticação consulta novamente; sem cache positivo, criação/renovação de sessão ou escrita em SecurityContext. Transação já aberta é rejeitada antes de qualquer comunicação JWKS/HTTP. Revogação commitada impede autenticação na consulta posterior, sem promessa de cancelar requisições já autorizadas.

JWT/sessão inválidos usam rejeição genérica InvalidBearerTokenException; indisponibilidade usa AuthenticationServiceException tipada, motivo de baixa cardinalidade e nenhuma causa sensível. Inclui falha criptográfica de infraestrutura, banco, comunicação, aplicação401/403, contrato, timeout, circuito aberto e saturação. O12C deverá configurar explicitamente failure handler/entry point para503 de indisponibilidade e401 de credencial inválida; não converter AuthenticationServiceException em401 ou500 por comportamento padrão.403 continua pertencendo à autorização. Nenhuma rota de usuário foi liberada no12B.

### Integração HTTP e fechamento das rotas — Bloco12C

A composição autoritativa12B está conectada ao BearerTokenAuthenticationFilter oficial pela DSL Resource Server e AuthenticationManagerResolver exclusivo. Não há JwtAuthenticationProvider alternativo configurado nas cadeias de usuário. O principal só é construído depois da assinatura/claims e da consulta autoritativa. A cadeia de serviço preserva decoder/manager e converter próprios. A classificação das rotas e ordens1–5 está em contratos§Classificação e exposição HTTP; somente contratos funcionais M04.02 e healthchecks técnicos anteriores continuam habilitados.

A cadeia final cobre qualquer rota restante com autorização deny-all; gerente autenticado ainda recebe403 nos negócios. Login, refresh, logout, ativação, reenvio, consulta própria, controllers administrativos e documentação não foram disponibilizados. GET/.well-known/** é bloqueado antes do filtro nativo de metadados de Resource Server7.1.3. Novas cadeias desabilitam explicitamente login/formulário, Basic de usuário e logout automáticos. Não existem credenciais padrão ou autenticação por sessão HTTP.

STATELESS, NullSecurityContextRepository e NullRequestCache garantem contexto transitório administrado pelo framework. Bearer somente pelo header Authorization, com rejeição de múltiplos headers; cookies, formulário e URL não autenticam. Uma guarda reutiliza o conversor nativo apenas para presença/sintaxe antes de CSRF e não autentica. CsrfFilter permanece ativo e o configurer aplica sua exceção nativa Bearer, sem disable/ignoringRequestMatchers manuais. Não se aplicam os controles Origin/marcador servidor-servidor às futuras APIs Angular; CORS/cookies públicos continuam pendentes.

O failure handler oficial não relança AuthenticationServiceException: indisponibilidade retorna503 genérico; credencial/sessão inválida401 com WWW-Authenticate Bearer; falta de permissão403. Problem Details sanitizado com no-store usa as representações existentes. OAuth2 mantém respostas próprias. Nenhum token, SQL, secret ou motivo privado de bloqueio é devolvido. A consulta posterior ao commit de revogação rejeita o mesmo JWT, sem cache positivo; não há garantia de cancelar retroativamente requisição já autorizada. Configuração condicional servlet preserva processos operacionais não web. RBAC, titularidade e liberação dos handlers permanecem para12D/12E.


### 12C.1 — mecanismos compartilhados

Decisão revisada em 16/12/2026 (12C.1): a biblioteca Maven `portal-security-common` reúne perfil JWT, composição do provider, cadeias HTTP de usuário e representação técnica de erros. Não é aplicação, não contém segredos, bancos, regras de negócio, consulta de sessão, emissão de token nem acesso HTTP a identidade. A configuração local injeta explicitamente a política de erros e os adaptadores autoritativos existentes; `permissoesUsuario` permanece deny-all. A biblioteca é JAR comum instalado antes dos builds dos serviços; imagens continuam separadas, com contexto Docker na raiz e allowlist de arquivos. Cobertura JaCoCo da biblioteca usa dados de execução das duas suítes; módulo incluído no Sonar sem exclusões. A decisão de duplicar os mecanismos técnicos em 12A–12C fica superada; não se compartilham entidades/domínio/estado. Risco: acoplamento de versão do JAR, mitigado por versão explícita e testes/CI de ambos os consumidores. Sem mudança de contrato ou gates. Validação remota pendente.


### 12D — RBAC e Method Security

12D implementa `@EnableMethodSecurity` e `@PreAuthorize` na fronteira `AdministracaoCadastral`, única entrada usada pelos três controllers administrativos preparados. A fachada exige GERENTE autenticado; os comandos de cadastro conferem ator do contexto idempotente com a identidade do SecurityContext. Serviços transacionais internos, bootstrap e Outbox continuam sem dependência de usuário HTTP. A política candidata `PoliticaAdministrativa` usa matchers de método/path e autorização nativa por role, limitando-se aos onze handlers existentes (cinco de setor, três de colaborador e três de gerente). Não liberar mutações de pessoa, consulta própria ou saga. Em conformidade com M05.01/M05.02, controllers permanecem fora do scan produtivo e a política produtiva continua deny-all. A política candidata e os handlers são exercitados por importação explícita/TestBean exclusivamente em testes, com autenticação real e PostgreSQL; a ativação será controlada na M05. Não há flag produtiva de bypass. AccessDeniedException na fronteira MVC mapeia403 sanitizado. Sem alteração de contrato, dependências, migrations ou gates.


### 12E — titularidade e consulta própria

A consulta própria preparada no12E exige GERENTE ou COLABORADOR, JWT autenticado e sessão vigente; o titular deriva exclusivamente do sub validado. ConsultaPropria não recebe ID e reaproveita busca por UUID/papel. Rejeita cadastro inativo e divergência de papel; não permite selecionar terceiro por URL, query ou headers. Retorna DTO funcional MeusDadosResponse, ETag forte e no-store. GET /api/v1/pessoas/me entra na política candidata, sem registro produtivo até M05.02; alterações de pessoa e operações de saga continuam negadas.


### 12F — validação distribuída

12F amplia a jornada distribuída de bootstrap existente, preservando as duas execuções do harness e todas as assertions anteriores. AtivacaoFixture entrega access JWT emitido pelo núcleo real após ativação, autenticação e registro do cliente OAuth2, por arquivo efêmero 0600 em diretório 0700 do harness, sem imprimir token. ComunicacaoInternaFixture inicializa o cadastro em modo servlet, loopback e porta aleatória, sem registrar handlers de negócio; usa o provider real com JWKS da identidade, Client Credentials e sessão PostgreSQL autoritativa. Confere principal e titularidade pelo proxy real ConsultaPropria sob contexto de segurança de teste explicitamente limpo. Requisições HTTP reais nos dois serviços comprovam401 para Bearer ausente/inválido,403 para JWT válido enquanto negócios estão fechados e401 para o mesmo JWT após revogação commitada. Cadastro retorna503 quando cliente de serviço está bloqueado; verificações diretas existentes de indisponibilidade, reinício e recuperação permanecem. O harness confere marcador de sucesso, permissões do arquivo e ausência do JWT nos logs, e remove diretório temporário no finally. Sem novos endpoints, dependências, migrations, mudanças de gates ou aumento de processos concorrentes. A jornada HTTP completa de APIs publicadas permanece para M04.05/M04.06/M05. A compilação e execução deste incremento ainda dependem do CI; não houve compilação local.
