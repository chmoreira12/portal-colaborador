# Portal do Colaborador — Operação, infraestrutura e entrega contínua

**Versão-alvo:** 1.0  
**Status:** Diretrizes e runbooks planejados; infraestrutura, pipelines e procedimentos ainda não implementados ou validados.  
**Referências normativas:** `../AGENTS.md`, `02-REQUISITOS.md`, `03-ARQUITETURA.md`, `04-SEGURANCA.md`, `05-CONTRATOS.md`, `06-TESTES.md`, `07-ROADMAP.md`.  
**Controle de execução:** `08-PROGRESSO.md`.

## 1. Objetivos e responsabilidades

Garantir execução reproduzível localmente, homologação e produção, implantação rastreável, segurança operacional, diagnóstico de falhas e recuperação sem violar integridade cadastral ou segurança distribuída. Automatizar atividades repetíveis, sem conceder privilégios desnecessários nem ocultar falhas.

O mentor define procedimentos e orienta o usuário; Codex implementa somente o incremento autorizado; o usuário controla commits, pushes, provisionamento, custos e deploy. Definir papéis operacionais de responsável pelo ambiente, aprovador de release, operador de recuperação e responsável por incidente antes da produção. No portfólio uma pessoa poderá exercer mais de um papel, sem alegar segregação humana inexistente; manter permissões técnicas separadas, registro de aprovação e trilha de auditoria. Não usar conta de aplicação como administrador de infraestrutura.

Nenhum procedimento descrito constitui autorização para execução. Não criar recursos pagos, destruir dados, alterar offsets, revogar credenciais em produção ou executar operações excepcionais sem autorização aplicável e identificação inequívoca do ambiente. Valores iniciais abaixo são parâmetros planejados, sujeitos a ensaios e orçamento; não constituem SLA, certificação, capacidade medida nem garantia de recuperação.

## 2. Ambientes, configuração e topologia

| Ambiente | Profile | Infraestrutura | Finalidade |
|---|---|---|---|
| Desenvolvimento | `dev` | Docker Compose, aplicações locais ou conteinerizadas | Desenvolvimento e depuração |
| Testes automatizados | Configuração de teste isolada | Testcontainers / ambiente efêmero | Testes determinísticos sem dados reais |
| Laboratório Kubernetes | `dev` com configuração externa própria | kind, Helm, dependências locais | Exercitar manifests, DNS, probes, políticas, rollout e falhas |
| Homologação | `staging` | AWS EKS e dependências gerenciadas | Validar release candidata, integração e recuperação |
| Produção | `prod` | AWS EKS e dependências gerenciadas | Executar versão 1.0 autorizada |

Isolar staging e prod por contas AWS preferencialmente distintas, VPC, clusters, bancos, tópicos, caches, segredos, identidades, state Terraform e observabilidade. Não compartilhar dados ou credenciais produtivas com ambientes inferiores. Se conta separada não estiver disponível, registrar restrição e validar isolamento efetivo antes de produção; não alegar equivalência ao isolamento por conta. Um ambiente desligado ou destruído não está disponível para homologação automática. Usar dados sintéticos e endereços controlados para testes. Não tornar produção dependente de serviços de desenvolvimento.

Topologia-alvo:

```mermaid
flowchart LR
    U[Browser] -->|HTTPS| A[ALB / ACM]
    A -->|HTTPS /| F[Angular / Nginx]
    A -->|HTTPS /api/v1| G[API Gateway]
    G -->|TLS| C[colaborador-service]
    G -->|TLS| I[identidade-service]
    C -->|TLS / OAuth2 interno| I
    C -->|TLS| P1[(PostgreSQL colaborador_db)]
    I -->|TLS| P2[(PostgreSQL identidade_db)]
    C -->|Outbox / TLS| K[MSK / Kafka]
    K -->|TLS| I
    C --> R[ElastiCache / cache]
    G --> L[ElastiCache / limites]
    I --> L
    I -->|SMTP TLS| S[Amazon SES]
```

A topologia lógica não exige duas instâncias RDS inicialmente; cada domínio tem banco, usuário e permissões exclusivos. Os caches de dados e limitadores devem possuir isolamento de recursos/eviction conforme seção 6. Em produção, dependências de dados ficam em sub-redes privadas, workloads em sub-redes privadas, ALB público apenas na entrada HTTPS autorizada. DNS do portal resolve para ALB; `/api/v1` direciona ao Gateway e demais rotas de interface ao frontend, sem fallback SPA para caminhos `/internal`, `/actuator`, emissão de token de serviço ou outras rotas técnicas. Bloquear explicitamente rotas técnicas externas. O Gateway também usa allowlist de rotas, sem roteamento automático de serviços. Não publicar consoles administrativos.

Configuração: defaults seguros em `application.yml`, overrides via Spring Profiles e configuração externa tipada/validada na inicialização; ConfigMap para dados não sensíveis; secrets por arquivos montados ou mecanismo protegido. `frontend` não contém segredos; consumir API por URL relativa, permitindo promover o mesmo build entre ambientes. Centralizar UTC, nomes DNS, audiences, issuer, origens permitidas, timeouts e limites por ambiente. Falta de configuração crítica em staging/prod deve impedir readiness/inicialização, não habilitar defaults de desenvolvimento.

## 3. Operação local e estrutura de infraestrutura

`compose.yml` na raiz e arquivos auxiliares em `infrastructure/docker/`. Fixar tags/versões verificadas, healthchecks, redes privadas e volumes nomeados. Usar PostgreSQL com bancos `colaborador_db` e `identidade_db`, usuários próprios; Kafka em KRaft quando suportado pela versão adotada, com listeners internos e externos coerentes; Redis e Mailpit. Portas de administração e dependências expostas ao host devem bindar apenas em loopback quando necessárias. Não usar senha de produção nem imagens `latest`. `.env.example` contém placeholders e valores exclusivos de laboratório; `.env` real e chaves locais ficam fora do Git. Testcontainers não usa os volumes ou serviços do Compose.

Sequência planejada, depois que os arquivos existirem:

```bash
# Na raiz do repositório, verificar configuração antes de iniciar.
docker compose config --quiet
docker compose up -d
docker compose ps
# Em cada projeto backend existente:
./mvnw -B verify
```

Os nomes dos serviços, profiles Compose, comandos de execução e URLs reais deverão ser registrados no README em M01 e incrementos seguintes. Verificar logs apenas com sanitização; diagnosticar portas, DNS, healthchecks, migrações e permissões antes de alterar configuração. `docker compose down` encerra o laboratório preservando volumes nomeados; remoção de volumes ou reset de banco somente para ambiente descartável confirmado pelo usuário. Não utilizar dados reais ou transportar dump de produção para o laboratório.

Cada aplicação possui Dockerfile multi-stage, usuário não root, build reproduzível por Maven Wrapper/npm lockfile, base suportada e fixada, `.dockerignore`, encerramento gracioso e recursos suficientes. Não incluir chaves, tokens, caches de build sensíveis ou configurações de ambiente na imagem. Verificar arquitetura de CPU e compatibilidade da JVM; não presumir tamanho de heap sem medir. Nginx serve Angular com fallback apenas para rotas SPA; cache de assets com hash e revalidação de index.html; respostas de autenticação e dados pessoais não cacheáveis. Configuração TLS externa ao build.

Estrutura planejada, criar somente quando usada:

```text
infrastructure/
  docker/
  helm/
    charts/                     # aplicações e componentes operacionais
    environments/               # values local, staging e prod, sem segredos
  terraform/
    bootstrap/                  # state, identidades iniciais e orçamento
    modules/                    # componentes reutilizáveis
    environments/staging/       # roots por ambiente e responsabilidade
    environments/prod/
.github/workflows/              # CI, imagens, deploy e IaC separados
tests/performance/              # k6
docs/contracts/                 # contratos executáveis
```

## 4. Kubernetes e Helm

Em M10, utilizar kind para laboratório. Instalar CNI que efetivamente aplique NetworkPolicy antes de declarar isolamento validado. Em EKS, validar suporte/configuração do VPC CNI e políticas, inclusive tráfego de Pods, DNS, dependências e controladores. Não presumir que a presença de manifesto garanta enforcement.

- `Deployment` por aplicação, `Service` ClusterIP, nomes DNS estáveis, `ServiceAccount` próprio, labels padronizadas, ConfigMaps e referências externas a secrets. Sem Eureka, NodePort público ou hostNetwork como atalho.
- Charts independentes por aplicação, values versionados por ambiente, dependências e versões fixadas. Renderizar e validar manifests no CI. Não armazenar credenciais em values, releases Helm ou output de template.
- Em produção, usar ao menos duas réplicas por aplicação, distribuídas entre zonas/nós quando capacidade permitir, e PodDisruptionBudget coerente (não bloquear manutenção em cluster insuficiente). Staging/laboratório podem começar com uma réplica, explicitando limitações. Dimensionamento final por M09–M11, não por promessa de HA.
- Definir CPU/memória requests e limites com base em testes de inicialização, JVM, Nginx, throughput e latência. Começar ensaios com recursos conservadores e registrar valores efetivos. HPA com Metrics Server e requests válidos após baseline; não usar CPU como única evidência de capacidade, considerar DB, Kafka e Redis. Limitar pool Hikari por réplica de forma que o total não esgote o PostgreSQL; reservar conexões administrativas.
- `startupProbe` concede janela realista para inicialização; `livenessProbe` avalia capacidade de execução local (não testar DB/Kafka/Redis remotos); `readinessProbe` avalia aptidão para receber tráfego e dependências estritamente necessárias àquele workload. Falha de Redis cache não torna todo cadastro indisponível; proteção crítica continua fail closed. Kafka indisponível não deve impedir cadastro com Outbox durável se dependências síncronas estiverem saudáveis. Definir checks por função, testar evitando cascatas.
- RollingUpdate com `maxUnavailable: 0`, `maxSurge: 1` como ponto de partida, capacidade extra prevista; graceful shutdown e timeout de termination adequados, parar aceite de requisições, concluir trabalho seguro ou permitir retomada de leases/consumo. Não perder mensagens por encerramento prematuro. Probes e timeouts ajustados com medição.
- `runAsNonRoot`, `allowPrivilegeEscalation: false`, capabilities drop ALL, seccomp RuntimeDefault, filesystem somente leitura quando compatível e volumes temporários mínimos; limitar token de ServiceAccount quando não necessário. Aplicar Pod Security Admission restricted aos workloads compatíveis e isolar exceções justificadas de controladores.
- NetworkPolicy default deny ingress/egress, liberar somente fluxos necessários: ALB→Gateway/frontend, Gateway→serviços, colaborador→identidade, dependências próprias, DNS, telemetria e saídas AWS autorizadas. Security Groups complementam políticas de rede. Actuator e observabilidade somente operacional. Testar fluxos permitidos e negados.
- Jobs dedicados para migração, bootstrap e recuperação, sem servidor web, com timeout, backoff limitado, execução idempotente, logs sanitizados e retenção controlada; não executar bootstrap automaticamente a cada deploy.

Comandos de verificação após criação dos charts e cluster: `kubectl config current-context`, `kubectl get nodes`, `helm lint <chart>`, `helm template <release> <chart> -f <values>`, `kubectl -n <namespace> get pods,svc,deploy,job`, `kubectl -n <namespace> rollout status deployment/<nome>`. Placeholders não são comandos finais; selecionar contexto e namespace autorizados, não exibir secrets. Aplicação e rollback via pipeline controlado, conforme seção 9. Usar flags compatíveis com versão Helm adotada, verificar resultado de Jobs/migrações separadamente; rollback automático de manifests não desfaz efeitos persistentes.

## 5. AWS, rede, IAM e segredos

### 5.1. Serviços e escolhas operacionais

| Serviço | Diretriz |
|---|---|
| VPC | Sub-redes em múltiplas AZs, públicas para ALB, privadas para nós e dados, rotas e Security Groups mínimos |
| EKS | Kubernetes em versão suportada, managed node groups EC2 inicialmente, add-ons compatíveis, logs de control plane e API privada |
| ECR | Repositório por aplicação, tags imutáveis, deploy por digest, scan Trivy e lifecycle que preserve releases/rollback |
| RDS PostgreSQL | Criptografia, backups/PITR, TLS com verificação CA/hostname, acesso privado, Multi-AZ na produção-alvo conforme orçamento aprovado |
| MSK | Kafka provisionado compatível com contratos: 3 brokers em 3 AZs na produção-alvo, RF=3, min ISR=2, TLS e SASL/SCRAM, ACLs restritas |
| ElastiCache | Engine compatível com Redis OSS, TLS, RBAC/autenticação, isolamento cache/limitadores, failover produtivo conforme orçamento |
| SES | Identidade/domínio verificados, DKIM/SPF/DMARC apropriados, saída SMTP TLS, tratar sandbox e quotas, bounces e reclamações |
| ALB / ACM | Entrada HTTPS com certificado público gerenciado, redirecionamento HTTP, AWS Load Balancer Controller com IAM mínimo |
| IAM / Secrets Manager / KMS | Papéis temporários, identidade de workload e gestão externa de credenciais, criptografia |
| S3 | State remoto Terraform, artefatos/armazenamento operacional necessário com acesso privado e lifecycle |
| AWS Budgets / Cost Explorer | Acompanhamento de custo real e previsto, alertas e revisão antes de novos recursos |
| CloudTrail / CloudWatch | Auditoria de ações AWS e logs/alertas da infraestrutura, complementando stack de observabilidade da aplicação |

Região, domínio, versão EKS, tipos/quantidades de nós e instâncias, tamanho de volumes, classes de storage e serviços disponíveis serão definidos em M11.01 com preços/quotas reais. Não adotar região ou dimensionamento sem validar orçamento, latência, residência de dados e disponibilidade de serviços. Preferir serviços gerenciados previstos na arquitetura; não substituir MSK por serviço diferente ou desativar segurança silenciosamente para baratear. Staging pode ser criado para janela de validação e destruído mediante aprovação, preservando evidências; não tratar como produção HA. Produção só é declarada pronta se requisitos e ensaios forem atendidos.

### 5.2. Rede e deploy privado

Preferir endpoint privado da API EKS. Usar runner de deploy efêmero e dedicado dentro da VPC, com conectividade controlada ao GitHub e APIs AWS; CI não privilegiado em runners hospedados. Não executar PRs não confiáveis no runner de deploy. Validar custo e modelo de acesso em M11; se indisponível, registrar bloqueio e não abrir API a `0.0.0.0/0`. Acesso operacional humano por canal aprovado (por exemplo, Systems Manager Session Manager em host autorizado), sem SSH público. DNS privado, saída por NAT ou VPC endpoints necessários, considerando custo por AZ e tráfego; não presumir que endpoint privado substitua toda saída externa. Autorizar somente comunicação necessária com ECR, S3, STS, Secrets Manager, serviços de identidade EKS, SES e telemetria conforme uso. Validar resolução DNS e conectividade real.

ALB usa targets HTTPS para frontend/Gateway. O ALB não valida certificados dos targets como um cliente HTTPS comum; não tratar esse salto como autenticação mútua. Restringir targets por Security Groups e políticas de rede; clientes HTTP entre microsserviços devem validar cadeia e hostname com CA confiável. Provisionar certificados internos com CA privada e gestão de emissão/renovação (avaliar cert-manager com CA aprovada; custo de AWS Private CA não autorizado por padrão). Proteger chave da CA e distribuir trust bundle; não desativar verificação TLS em produção. Definir terminação, SANs DNS, renovação e teste antes de M11. A identidade de aplicação é validada por OAuth2 e scopes; TLS não substitui autorização. Validar `X-Forwarded-*` somente de proxies confiáveis, sem confiar em headers externos de ator.

### 5.3. Identidade, credenciais e rotação

Habilitar MFA e acesso humano federado/temporário, evitar root no uso diário, revisar IAM e RBAC. Roles distintas para CI de publicação, deploy staging, deploy prod, Terraform plan/apply, workloads e Jobs operacionais. GitHub Actions usa OIDC com `aud` STS e `sub` limitado a repositório/ambiente ou branch autorizada, environments protegidos, `id-token: write` apenas jobs necessários, `contents: read` por padrão; actions fixadas por SHA revisado. Acesso EKS via access entries/RBAC restrito, sem cluster-admin indiscriminado. Separar autorizações de deploy e mudança de infraestrutura.

EKS Pod Identity por ServiceAccount (agent e associações validados), Secrets Store CSI Driver + AWS Secrets and Configuration Provider para montar apenas segredos necessários. Spring pode carregar configuração por arquivos montados/configtree quando aplicável. Não sincronizar para Secret Kubernetes sem necessidade; se utilizado, criptografia em repouso, RBAC e ciclo de vida controlados. Não registrar conteúdo de secret em logs, manifests, state, pipeline ou output do shell. Terraform cria referências/políticas; preferir geração/atualização de valores fora do state, inclusive segredos de aplicação e chaves privadas. Quando provedor armazenar dados sensíveis no state, restringir e tratar state como segredo.

Inventário por ambiente: credenciais DB (usuários runtime/migração distintos), Kafka, Redis, SMTP, secrets OAuth2 por cliente, chave RSA de assinatura, chave de criptografia da fila de e-mail, material TLS, credenciais operacionais. Usar MSK SCRAM com secrets compatíveis e chave KMS gerenciada pelo cliente conforme exigência do serviço; ACLs Kafka por produtor/consumidor/grupo, proibir acesso anônimo e criação automática de tópico. Identidade OAuth2 não substitui autenticação Kafka. SES SMTP usa credenciais próprias, não token OIDC de deploy; Secrets Manager e TLS.

Planejar rotação com versão nova e período de sobreposição somente quando seguro. Testar conectividade, atualização de pools, renovação CSI e reload/rollout; montagem atualizada não garante aplicação recarregada. JWT: publicar chave pública nova, assinar com novo `kid`, manter chave antiga apenas pelo horizonte de validade/tolerância; compartilhar chave privada entre réplicas autorizadas do identidade-service, não reinicializar por Pod. Em comprometimento, retirar confiança imediatamente via procedimento testado, revogar sessões afetadas e garantir atualização efetiva de validadores; não aguardar cache JWKS. Rotação de chave de conteúdo de e-mail preserva decriptação de pendências legítimas até descarte; em incidente invalidar/reemitir tokens afetados. Registrar datas e resultados sem material secreto. Auditar alterações AWS, acesso a secrets, deploys e Jobs operacionais.

## 6. Dados, mensageria e cache

### PostgreSQL

Manter propriedade de dados por serviço, usuários e grants separados, schemas e migrações próprias. RDS compartilhado fisicamente é permitido inicialmente se isolamento lógico e capacidade forem comprovados; avaliar instâncias dedicadas para reduzir blast radius quando necessário. Nenhuma query ou FK entre domínios. Usuário runtime tem somente permissões necessárias; Flyway usa role de migração distinta. Configurar TLS com CA e hostname, Hikari, timeouts, limites de conexões, monitorar locks, transações longas, storage e replicação. Validação de sessão e decisões críticas na primária.

No ambiente local/teste Flyway pode executar no startup; em staging/prod, preferir Job de migração por serviço, mesma versão de release, antes do rollout, credencial restrita. Executar somente uma migração por banco/ambiente de cada vez; runtime valida schema (`ddl-auto=validate`), não executa DDL. Pipeline verifica Job concluído antes de continuar. Usar expand-contract para compatibilidade entre réplicas antigas/novas e rollback: adição compatível, backfill auditável, migração de leitores/escritores, remoção em release posterior após evidência. Se não houver compatibilidade, janela de manutenção autorizada e plano explícito; nunca editar migração já aplicada ou realizar Flyway repair para esconder erro. Backup não substitui teste de migração.

### Kafka

Provisionar tópicos, partições, retenção e ACLs declarativamente por etapa operacional versionada. `portal.pessoas.cadastro.v1`, DLT correspondente, grupo `identidade-service-pessoas-v1`, chave pessoaId e parâmetros de `05-CONTRATOS.md`. Não alterar número de partições sem avaliar reordenação; não reduzir ISR para contornar indisponibilidade sem decisão explícita. Monitorar lag por grupo/partição, erros, ISR, armazenamento e idade do Outbox. Retentativas e quarentena obedecem ao contrato; não resetar offset ou purgar DLT como resposta padrão. Kafka não é substituto do PostgreSQL nem de backup; retenção precisa cobrir recuperação, respeitando minimização de dados.

### Redis

Cache de setores e rate limiting têm criticidade distinta: usar instâncias/replication groups separados em produção, ou isolamento de recursos comprovado que impeça eviction do cache de apagar contadores de segurança. Preferir separação física lógica de deployments Redis também no laboratório quando exercitar falhas. Prefixos por ambiente e função, ACLs, TLS. Cache: TTL 60 s, invalidação após commit, fallback DB, limite de memória e política de eviction adequada. Limitadores: operações atômicas/TTL, política noeviction e monitoramento de memória; falha de escrita, leitura ou perda não confirmada do estado de proteção exige fail closed nas rotas críticas, até recuperação segura conforme segurança. Validar comportamento de failover, perda de contadores e recuperação; não restaurar sessões ou permissões de Redis. Não usar `FLUSHALL`, nem compartilhar dados de sessão. Ajustar capacidade por métricas e teste.

### E-mail

Mailpit apenas local/teste. SES: verificar identidade de envio e restrições sandbox por região, domínio/DKIM e autorização de produção antes de enviar destinatários reais. Monitorar fila persistente de notificações, idade, retries, falhas SMTP, bounces e complaints; não logar tokens ou corpo. Reenvio controlado conforme segurança, sem gerar token por tentativa SMTP; impedir entrega de convites expirados e limpar payload criptografado após envio/expiração. Erro de entrega não é prova de falha de provisionamento nem deve criar nova conta.

## 7. Terraform e governança de infraestrutura

Separar bootstrap do state e acesso inicial dos roots de staging/prod. Módulos reutilizáveis de rede, identidade, EKS, dados, registry, e-mail e monitoramento; states separados por ambiente e responsabilidade, com dependências explícitas. Terraform gerencia AWS e pré-requisitos do cluster; Helm gerencia workloads e configurações Kubernetes, sem dois mecanismos concorrentes sobre o mesmo recurso. Definir claramente proprietário de cada recurso; controladores Kubernetes podem criar ALB/targets conforme Ingress e Terraform não deve disputar seu estado.

Backend S3: bucket privado com bloqueio de acesso público, criptografia SSE-KMS, versionamento, acesso mínimo ao prefixo de state, proteção contra remoção e TLS. Usar locking nativo `use_lockfile = true` em Terraform compatível (não iniciar novo mecanismo de locking DynamoDB depreciado). Bootstrap autorizado cria bucket/chave/identidade antes de migrar state local para remoto; proteger cópias temporárias e confirmar migração. Nunca adicionar `*.tfstate`, planos binários, arquivos com valores reais de segredos ou credenciais ao Git. Versionar `.terraform.lock.hcl`, constraints de Terraform/providers e módulos. Não executar `force-unlock` sem confirmar que não existe execução ativa e autorização operacional.

Fluxo de mudança:

1. Revisar ambiente, conta AWS (`aws sts get-caller-identity`), região, identidade e root corretos. Verificar orçamento e impacto.
2. Executar `terraform fmt -check -recursive`, `terraform init -backend=false` e `terraform validate` no CI de validação, além de Trivy config. Em ambiente autorizado, inicializar backend real e executar `terraform plan -out=<arquivo-protegido>`; plano pode conter segredos, não publicar em PR ou artefato aberto.
3. Revisar criação/substituição/destruição, IAM, rede, criptografia, custo e impacto em dados. Obter aprovação explícita antes de aplicar plano correspondente ao código/ambiente revisado; se plano expirar, state mudar ou houver drift relevante, gerar novo plano e revisar. Não aplicar automaticamente em PR ou a partir de código não revisado.
4. Após apply autorizado, validar outputs não sensíveis, conectividade, saúde, auditoria, configuração, custo e evidências. Registrar referência de commit e execução. Não tratar sucesso Terraform como prova de disponibilidade da aplicação.
5. Verificar drift periodicamente durante uso do ambiente. Mudança emergencial autorizada fora do Terraform deve ser registrada e reconciliada com IaC sem sobrescrever recursos cegamente. Upgrades de providers, EKS, engines e add-ons exigem plano, compatibilidade, ensaio em staging e janela adequada. Manter versões dentro do suporte padrão, evitando custo de suporte estendido não planejado.

## 8. CI/CD e governança de releases

Usar GitHub Actions conforme `06-TESTES.md`; dividir workflows de validação, publicação, deploy e Terraform. Iniciar CI no M01 sem depender de AWS; habilitar CD apenas quando ambientes estiverem provisionados e autorizados. Commits Conventional Commits em inglês, revisões de diff e verificações obrigatórias em main; uso de branches/PR para implementação e mudanças de alto risco conforme fluxo do projeto. Não exigir aprovação humana inexistente; documentar limitações de plano e proteção de branch. Não desabilitar gate por conveniência.

| Etapa | Gatilho e controle |
|---|---|
| CI | PR/push; detectar apps afetadas e impactos transitivos; build, testes reais, contratos, cobertura, Sonar, Trivy, validação IaC conforme aplicabilidade |
| Imagens | main aprovada; construir uma vez por versão/app, scan final, publicar ECR via OIDC, capturar digest, SBOM quando ferramenta compatível, metadados de commit e execução |
| Homologação | automática após gates, somente ambiente autorizado e ativo; executar migrações, Helm, smoke e suites afetadas; registrar resultado |
| Produção | workflow protegido e aprovação manual explícita; promover manifesto de release homologado com mesmos digests, nunca rebuild |
| Infraestrutura | workflow próprio; plan revisado, apply autorizado por ambiente; não executar automaticamente como consequência de deploy de app |

A detecção de mudanças deve considerar alterações comuns de contratos, configurações, infraestrutura e workflows, inclusive dependências entre serviços; não pular verificações obrigatórias quando filtro de paths for inconclusivo. Gerar status agregado que falha quando job aplicável falha ou não executa indevidamente. Validar workflows e segredos em PRs não confiáveis sem credenciais de produção. OIDC somente em jobs privilegiados com trust policy limitada a origem autorizada. Usar concurrency por ambiente para impedir dois rollouts ou migrações simultâneos; não cancelar deployment em progresso de forma que deixe estado desconhecido. Usar checkout de SHA específico e proteger definição de workflows.

Manifesto de release registra commit, digests de todas as aplicações (incluindo as não alteradas), versões de charts/values, versões de migrações, schema de contratos e evidências de gate. Imagens podem estar em contas ECR distintas mediante replicação/cópia com verificação do digest, sem reconstrução. Usar tags imutáveis de commit/release e pin por digest; não usar `latest` para deploy. Preservar imagens de releases ativas e anterior conhecida boa; lifecycle não pode excluir digests necessários ao rollback. Conservar relatórios sanitizados conforme testes; não publicar dumps, tokens, planos sensíveis ou logs integrais de credenciais.

## 9. Runbook de implantação e rollback

### 9.1. Pré-deploy

- Identificar ambiente, release/digests, responsável, aprovação, alterações de infraestrutura e janela; conferir gates obrigatórios e compatibilidade de contratos/versões.
- Verificar disponibilidade/capacidade, certificados e segredos, conectividade, backups recentes e restauração ensaiada para mudanças persistentes. Conferir mudanças Flyway e compatibilidade antiga/nova, lag, Outbox, DLT e sagas pendentes; não iniciar migração incompatível com operações em trânsito sem plano.
- Confirmar que dashboards, alertas e contatos operacionais estão ativos. Definir rollback e critério de interrupção. Registrar estado anterior e manifesto de release conhecido bom.

### 9.2. Implantação

1. Aplicar mudanças de infraestrutura previamente autorizadas e verificar seus efeitos. Não acoplar apply irrestrito ao Helm.
2. Executar Jobs de migração necessários e verificar término/resultado. Interromper em falha, sem liberar novas réplicas incompatíveis.
3. Implantar charts por dependência e compatibilidade de contrato; alterações aditivas do consumidor antes do produtor quando pertinente. Manter compatibilidade rolling entre versões. Para primeira implantação, validar identidade e dependências antes de expor rotas protegidas; Gateway e frontend após serviços necessários. Aplicar via Helm com timeout/wait conforme versão suportada, verificar status e condições de deployments e Jobs, incluindo falhas pós-hook. Não executar bootstrap como hook recorrente.
4. Executar smoke: DNS/HTTPS, frontend, API, health autorizado, acesso protegido/negado, usuário sintético autorizado quando disponível, integração Kafka controlada e telemetria. Em produção, somente verificações de baixo impacto previamente aprovadas; não criar registros, enviar mensagens a terceiros ou executar carga indiscriminadamente. Primeiro gerente segue seção 12.
5. Monitorar latência, erros, readiness, consumo de recursos, falhas de validação de sessão, Outbox, consumer lag, DLT e sagas. Janela inicial de observação 15 minutos em staging e 30 minutos em produção, ajustável com tráfego/evidência. Registrar resultado, digests, horário UTC e eventual incidente. Se gate de staging falhar, bloquear produção.

### 9.3. Interrupção e rollback

Interromper promoção em falha de migração, indisponibilidade persistente, erro de segurança, aumento anômalo de 5xx, backlog crescente sem recuperação, perda de dados ou quebra de contrato. Em incidente de acesso indevido, conter primeiro; rollback não pode reabilitar credenciais revogadas.

Confirmar se versão anterior é compatível com schema, contratos Kafka, dados e estado de segurança atuais. Quando compatível, promover o manifesto anterior por digest via pipeline ou rollback Helm autorizado, confirmar réplicas, smoke e métricas. Não reexecutar Job bootstrap, não restaurar segredos antigos comprometidos nem alterar offsets por consequência do rollback. Se migração ou evento incompatível já tiver efeito, escolher correção forward ou procedimento de recuperação planejado em vez de rollback cego. Não executar down migration destrutiva, restauração de DB sobre produção ou `terraform destroy` como rollback de aplicação. Registrar causa, ações, validações, estado final e correção posterior.

## 10. Observabilidade e objetivos operacionais

Usar Actuator, Micrometer, Prometheus, Grafana, Loki, OpenTelemetry e Tempo conforme arquitetura. Implementar métricas e logs desde o primeiro incremento, consolidar stack em M09. Collector OpenTelemetry quando necessário, exportação OTLP e propagação W3C Trace Context HTTP/Kafka, incluindo correlação Outbox; não propagar credenciais. Logs JSON estruturados com UTC, serviço, versão, ambiente, nível, traceId/spanId e código de erro; eventId/operationId somente em logs restritos quando necessário, nunca labels de métricas. Configurar sampling de traces ajustável sem ocultar incidentes críticos; não coletar corpos, headers de autorização, CPF, e-mail, senhas ou tokens. Loki/Tempo podem usar armazenamento de objetos S3 quando compatível, com acesso privado e lifecycle coerente. Prometheus com persistência dimensionada e alertas via Alertmanager ou Grafana Alerting, escolher uma rota principal para evitar notificações duplicadas. CloudWatch e CloudTrail complementam sinais AWS. Interfaces de observabilidade autenticadas e não públicas.

Dashboards: visão geral dos quatro workloads, golden signals (latência, tráfego, erros, saturação), Hikari/PostgreSQL, Kafka/Outbox/Inbox/DLT, Redis cache/limites, identidade e segurança, e-mail, sagas e infraestrutura. Medir contagens/idade das pendências e resultado de comandos sem expor dados pessoais. Usar métricas de baixa cardinalidade e histogramas para p95. Retenção inicial de logs operacionais 14 dias, métricas 15 dias, traces 7 dias; revisar custo, finalidade, capacidade e investigação. Auditoria de segurança persistente 180 dias conforme segurança, separada de logs e sujeita a revisão LGPD. Alertas não substituem trilha de auditoria.

| Sinal | Condição inicial de alerta (ajustar em M09/M11) |
|---|---|
| Disponibilidade | réplicas prontas abaixo do necessário por 5 min ou nenhuma pronta: urgente |
| Erros HTTP | 5xx inesperados >= 1% por 5 min com amostra mínima útil; alertar zero disponibilidade independentemente de volume |
| Latência | leitura p95 > 500 ms ou mutação síncrona/login > 1 s por 10 min sob tráfego representativo |
| PostgreSQL | pool saturado, conexões/storage próximos do limite, locks prolongados, falha de backup; avisar a 80% de capacidade inicial |
| Kafka / Outbox | lag crescente por 5 min, evento pendente > 60 s em condição normal, erro persistente de publicação, ISR insuficiente |
| DLT / quarentena | novo registro ou partição suspensa; investigar imediatamente |
| Saga | operação pendente > 60 s em condição normal; intervenção necessária: alerta urgente |
| Sessões / Redis | falhas de validação, rate limiter indisponível, perda de contadores, reutilização de refresh, eventos anômalos de abuso |
| E-mail | falhas repetidas, fila antiga, bounces/complaints acima de baseline, segredo/certificado próximo de expiração |
| Infraestrutura | restart anômalo, OOM, CPU/memória saturados, certificados próximos de expiração (30/7 dias), mudanças de IAM não esperadas |

Valores são hipóteses iniciais para alertas, não SLAs. Avaliar volume mínimo, janelas, severidade e responsáveis, testar entrega e recuperação do alerta; ajustar após testes e uso real. Correlacionar sinais antes de agir, evitar alertas que disparem para rejeições esperadas de autenticação sem evidência de abuso. Metas de carga de `06-TESTES.md` mantidas: 20 usuários virtuais, aquecimento 1 min/5 min estáveis, p95 e erros inesperados conforme documento, provisionamento p95 <= 10 s sem entrega externa; saga medida separadamente. Ensaios somente em ambiente autorizado. Antes de produção, registrar SLI de disponibilidade/latência, baseline de tráfego e dimensionamento; alvo inicial de disponibilidade 99,5% mensal para jornadas elegíveis como objetivo de engenharia a validar, não compromisso contratual. Definir medição, exclusões justificadas e orçamento de erro a partir da operação; não alegar SLO atingido sem dados.

## 11. Backups, restauração e continuidade

RDS com backup automatizado e PITR habilitados, retenção inicial de 7 dias (reavaliar antes de produção), snapshots criptografados antes de mudanças de alto risco, política de lifecycle e proteção contra exclusão acidental. Proteger ambos os bancos, audit trail, Outbox/Inbox, fences, estados de saga e configuração necessária. Se bancos estiverem na mesma instância, restauração física é da instância, não de um banco isolado; se separados, alinhar ponto de recuperação e reconciliar diferenças. Não depender de exportação ad hoc. Proteger acesso e inventário de backups, verificar recuperação de chaves KMS/segredos necessários sem exportar material secreto em texto puro. Kafka não é backup; retenção 7 dias, DLT 30 dias, Outbox publicado 7 dias, Inbox pelo menos 90 dias e fences conforme contratos. Nunca apagar pendentes por idade. Revisar janelas conjuntamente para incidentes que excedam retenção. Backups e dados pessoais seguem revisão de finalidade e política de descarte.

Objetivos iniciais de recuperação do laboratório/staging para validar: RPO de até 15 min para dados PostgreSQL e RTO de até 4 h para restauração coordenada do serviço; não garantidos, não abrangem automaticamente e-mails já enviados nem eventos externos. Confirmar valores atingíveis com restore e reconciliar antes de usar como meta produtiva. Restauração em ambiente isolado, TLS/credenciais novas quando necessário, sem enviar e-mail ou consumir/publicar tópicos de produção. Verificar checks de integridade, schema, constraints, versões, estados pendentes, backups e auditoria; testar jornada de usuário e segurança com dados autorizados. Ensaiar antes de produção e após mudança material, com frequência inicial trimestral enquanto ambiente ativo; registrar tempo real, ponto restaurado e resultado.

Restauração produtiva é operação de incidente autorizada, não rollback comum. Isolar tráfego e workers, conservar evidências, escolher ponto consistente, restaurar em recurso separado e validar antes de troca de conexão. Invalidação de sessões é obrigatória após recuperação de identidade que possa ressuscitar sessões revogadas: revogar todas as sessões restauradas, invalidar convites e provas/tokens de recuperação pendentes, rotacionar chaves quando necessário, preservar/recuperar restrições atuais de segurança e credenciais alteradas após o ponto restaurado (se não for possível comprová-las, manter contas afetadas bloqueadas e exigir recuperação controlada). Não restaurar credenciais antigas como acesso válido. Reconciliar cadastro/identidade, versões, Outbox/Inbox, fences, comandos pendentes, offsets e eventos posteriores a partir de evidência autoritativa; não usar reset global de offset sem plano. Não aumentar elegibilidade nem remover bloqueio por snapshot antigo. Reabrir acesso apenas após confirmação segura. Falha de reconciliação mantém fail closed e intervenção auditada. Cache Redis é reconstruível; rate limiting exige recuperação segura antes de liberar operações críticas, sem confiar em contadores perdidos. Registrar perda de dados efetiva, tempo de recuperação e ações corretivas.

## 12. Runbooks de segurança e integração

Todos os runbooks abaixo descrevem procedimentos a implementar e ensaiar, não comandos já existentes. Operações excepcionais serão rotinas administrativas/Jobs com acesso restrito, identificador de operação, parâmetros explícitos validados, resultado persistido, auditoria e modo de inspeção sem efeito quando aplicável. Não criar endpoints públicos de administração de identidade; não alterar tabelas manualmente como solução padrão.

### 12.1. Bootstrap do primeiro gerente

Pré-condições: ambiente confirmado, autorização do operador, bancos/migrações/Outbox/Kafka/identidade/e-mail saudáveis, nenhum bootstrap prévio válido; dados cadastrais aprovados por canal seguro. Configuração protegida de uso único, sem senha padrão ou CPF/e-mail reais em Git, command line, logs ou valores Helm. Job do colaborador-service com profile bootstrap exclusivo, `ApplicationRunner`, sem servidor web, mesma lógica de domínio e transação Outbox. Aplicar trava/registro único e idempotência; impedir bootstrap indevido após inicialização. A rotina local usa o mesmo código via Compose.

Executar Job autorizado, verificar resultado e `pessoaId`/eventId sem expor dados pessoais, acompanhar publicação e consumo, confirmar conta única pendente e convite elegível. Titular recebe e-mail, ativa por fluxo normal, autentica e verifica acesso autorizado. Se Job falhar ou resultado for incerto, consultar registro persistido e retomar a mesma operação, não gerar segundo gerente; se convite expirar, usar reenvio controlado. Remover configuração temporária e acesso do Job após conclusão. Registrar auditoria e evidências sanitizadas, nunca token ou senha. Somente então habilitar operação administrativa normal.

### 12.2. Recuperação excepcional de administração

Abrir incidente quando não existir gerente apto por causa excepcional, após verificar identidade, situação funcional, bloqueios, pendências e evidências de comprometimento; não confundir falta de sessão com falta de gerente apto. Conter credenciais comprometidas ainda que isso temporariamente reduza contagem de gerentes a zero. Verificar identidade e legitimidade do titular por procedimento independente autorizado pelo responsável da organização; escolher gerente cadastrado e funcionalmente elegível, não criar papel/gerente arbitrário. Se não houver cadastro elegível, manter indisponibilidade administrativa e encaminhar decisão de negócio formal, não contornar bootstrap ou promover colaborador. Aprovação explícita e revisão por outro responsável quando disponível; no laboratório registrar que operador e aprovador podem coincidir.

Job/rotina do identidade-service separado do bootstrap, sem web, IAM/RBAC e identidade operacional específicos, ticket, pessoaId, motivo, operationId e autorização de execução limitada. Em transação, revalidar elegibilidade administrativa e estado, locks/fences, preservar restrições independentes e revogar sessões e tokens anteriores. Não remover bloqueio cadastral, jurídico ou de segurança por simples solicitação de recuperação; somente retirar restrição operacional explicitamente autorizada após causa tratada, nunca restaurar credencial comprometida. Emitir convite/recuperação seguro de uso único para canal corporativo verificado, sem senha fixa, não devolver token ao operador. Aplicar regras de finalidade de `04-SEGURANCA.md`: conta pendente usa ativação; ativada usa recuperação após elegibilidade e tratamento do bloqueio. Se critérios não forem comprovados, abortar com auditoria e manter fail closed. Confirmar ativação/recuperação, login e pelo menos um gerente apto; revisar sessões, acesso temporário e alertas. Reexecução idempotente não multiplica contas/convites; reenvio segue fluxo controlado. Registrar encerramento e causa.

### 12.3. Outbox atrasado, Kafka indisponível e DLT

1. Verificar health, conectividade/TLS/ACLs, broker/ISR, lag por partição, espaço, DB e leases do Outbox. Correlacionar eventId, pessoaId, versão, operação e timestamps em acesso restrito. Não logar payload sensível.
2. Corrigir dependência/capacidade/configuração sem relaxar acks, ISR, idempotência ou autenticação. Eventos pendentes continuam duráveis; retomar leases expiradas com controle de concorrência, preservar ordem por pessoa. ACK incerto: republicar mesmo eventId, consumidor deduplica; nunca marcar publicado manualmente por suposição.
3. Se DLT/quarentena, identificar causa e corrigir contrato/código/dados pelo domínio responsável. Confirmar quarentena durável e mensagens posteriores retidas. Se chave ilegível, manter partição suspensa até reconciliação. Não resetar offset, purgar tópico ou gerar novo eventId para forçar processamento.
4. Reprocessar autorizado com eventId original, schema e versão; validar estado atual, fences e resultado síncrono da saga. Processar pendências em ordem ou reconstruir snapshot somente quando comprovadamente suficiente, conforme `05-CONTRATOS.md`. Não liberar bloqueios por evento isolado. Se divergência de payload para mesma versão, tratar como incidente de integridade, não editar evento histórico para ocultar erro.
5. Remover quarentena somente após reconciliação transacional comprovada; confirmar offsets, lag, inbox, ausência de efeitos duplicados e situação de segurança. Registrar causa, registros afetados, resultado e alerta resolvido. Preservar DLT conforme retenção; nenhuma exclusão destrutiva sem autorização.

### 12.4. Saga pendente ou resposta HTTP incerta

Identificar operationId, tipo, versão reservada, ator autorizado e estado local/remoto. Consultar estado pelo endpoint interno autenticado definido em contratos, não inferir falha por timeout/404 em dependência indisponível. Retomar somente mesmo comando/operationId/parâmetros idempotentes com prova de autorização anterior durável. Se autorização inicial não ocorreu e token expirou, exigir nova autorização conforme contrato; nunca persistir JWT do ator para replay. Se identidade já aplicou bloqueio/revogação, manter bloqueio e reservas; concluir cadastro e comando de conclusão apenas conforme etapas válidas. Para reativação, confirmar commit cadastral ativo antes de retirar restrição correspondente, preservando outras. E-mail só muda login após commit e confirmação; tokens anteriores não são restaurados. Se efeito parcial incompatível, marcar INTERVENCAO_NECESSARIA e preservar estado seguro; não compensar desbloqueando automaticamente. Rejeição terminal somente quando ausência de efeito parcial inseguro for comprovada. Verificar último gerente apto sob controle transacional, estado final, eventos e auditoria antes de encerrar. Não permitir acesso pela manipulação de versão ou flags no banco.

### 12.5. Incidente de credencial, sessão ou Redis

Conter escopo afetado com revogação/bloqueio, remover confiança em chave comprometida e rotacionar secrets conforme seção 5.3; garantir que validadores realmente apliquem revogação. Falha de identidade ou DB primário: serviços protegidos não autorizam (503 quando impossível verificar), não usar cache positivo ou ignorar filtro; restaurar disponibilidade e verificar sessões válidas/revogadas. Redis cache indisponível: fallback DB, observar saturação e limitar carga sem desabilitar autorização. Redis limitador crítico indisponível ou com estado perdido: manter rotas sensíveis fail closed até recuperação testada; restaurar controles, considerar cooldown de maior janela de limite quando contadores se perderem, sem apagar contadores arbitrariamente. Recuperação do último gerente por 12.2 se necessário. Em e-mail comprometido, invalidar convites/recuperações afetados e reemitir via fluxo autorizado após contenção. Auditar e verificar login, refresh, revogação e acesso interno após recuperação; nunca registrar tokens brutos.

## 13. Gestão de incidentes e manutenção

Classificar impacto: P1 (acesso indevido, comprometimento, perda de dados, indisponibilidade ampla), P2 (degradação importante, integrações pendentes sem perda confirmada), P3 (falha localizada/sem impacto crítico). Definir contatos e responsáveis por ambiente antes de produção, sem prometer plantão 24/7 não contratado. Abrir registro com início UTC, ambiente, versão, sintomas, alcance e responsável. Conter risco primeiro, preservar evidências sanitizadas, investigar métricas/logs/traces, identificar última mudança e dependências, escolher runbook, obter autorização necessária, executar e verificar. Comunicar impacto e recuperação de forma objetiva. Em incidente com dados pessoais, avaliar deveres de comunicação aplicáveis com responsável pela proteção de dados; não alegar conformidade LGPD automática. Elaborar pós-incidente com linha do tempo, causa, fatores contribuintes, ações preventivas, responsável e prazo; registrar decisões/progresso sem expor segredos. Corrigir código via fluxo normal após mitigação emergencial, com testes de regressão.

Manutenção planejada: revisar alertas e custo durante cada período ativo, patches e versões suportadas mensalmente e antes de release relevante, credenciais e certificados conforme inventário/expiração, acessos operacionais e IAM periodicamente, backups e testes de restore conforme seção 11. Revisar retenção/limpeza de sessões, tokens consumidos, Outbox, DLT, Inbox e auditoria sem excluir fences ou registros necessários à segurança. Validar tarefas de limpeza concorrentes e recuperação em staging. Operações que apagam dados, alteram retenção ou versões exigem análise e autorização conforme impacto.

## 14. Custos AWS, autorização e encerramento

Nenhuma conta, região, domínio, orçamento ou recurso AWS é presumido configurado. Antes de M11, preferir Compose/kind. Antes de qualquer provisionamento pago, elaborar estimativa no AWS Pricing Calculator para região e horas de uso reais, incluir EKS/control plane e nós, EBS, RDS e backups, MSK brokers/storage, ElastiCache (incluindo isolamento de limitadores), ALB/LCU, NAT por AZ e tráfego, endpoints privados, ECR, logs/telemetria, S3, KMS, Secrets Manager, SES, DNS, transferência de dados, runner de deploy e impostos/câmbio aplicáveis. Comparar staging temporário e produção contínua, custo mensal e por janela de laboratório, inclusive backups, IPs e armazenamento que permanecem após desligamento. Não afirmar que Free Tier cobre a arquitetura.

Criar orçamento/alertas antes dos recursos principais, após autorização do bootstrap necessário. Limites iniciais de notificação: 50%, 80% e 100% do orçamento aprovado e previsão de ultrapassagem, destinatário confirmado. AWS Budgets tem atraso de atualização e alertas não são teto rígido. Usar tags Project, Environment, Owner, CostCenter (quando aplicável), ManagedBy e Expiration quando temporário; verificar Cost Explorer e cobranças diariamente durante laboratório ativo, revisar serviços não usados e lifecycle. Não desligar automaticamente serviços de segurança/dados ao atingir orçamento. Interromper novos gastos não autorizados e decidir com usuário redução planejada ou encerramento.

Encerramento autorizado: registrar ambiente, custo e dependências, congelar alterações, preservar evidências, backups/snapshots necessários, state e chaves de recuperação, desativar tráfego/CI/CD correspondente, revisar plano de destruição e impactos. Remover recursos Kubernetes/Ingress antes de remover controladores/cluster para limpar ALB e dependências; destruir roots Terraform em ordem de dependências somente após plano revisado e confirmação explícita. Não contornar deletion protection de dados sem autorização específica. Verificar recursos residuais (EBS/snapshots, ALB, NAT, EIPs, endpoints, clusters, RDS, MSK, Redis, ECR, logs, buckets, chaves e backups), custo posterior e retenção planejada. State/backend protegido por padrão, não apagar chaves necessárias a backups. Não prometer custo zero após destroy; confirmar fatura e inventário. Registrar estado de homologação/produção como indisponível/encerrado quando aplicável.

## 15. Checklist de prontidão e evidências

Antes de M12, validar e registrar em `08-PROGRESSO.md` e evidências sanitizadas:

- RF-001 a RF-021 aceitos, jornadas backend/frontend completas, segurança e falhas concorrentes comprovadas, gates de `06-TESTES.md` aprovados.
- Ambiente correto, custo/região/domínio autorizados, quotas e dimensionamento medidos, rede privada, IAM/RBAC, policies, TLS interno/externo, gestão/rotação de segredos, ausência de endpoints técnicos públicos.
- ECR digests e charts/values versionados, pipeline OIDC e aprovação de produção testados, promoção idêntica a staging, migrações compatíveis e rollback ensaiado.
- Backup/PITR e restore ensaiados, RPO/RTO medidos, runbooks de bootstrap, recuperação administrativa, Outbox/DLT, saga, incidente e Redis testados; responsáveis e canais definidos.
- Observabilidade/alertas e limites de abuso verificados, proteção de dados/retencão revisada, SES verificado e autorizado, custos monitorados, smoke de produção aprovado.
- README reproduzível, ADRs, diagramas, contratos executáveis, comandos operacionais reais e histórico de release atualizados. Não criar tag `v1.0.0` nem afirmar produção pronta antes dos critérios de M12. Se bloqueio de orçamento/infraestrutura, registrar D4 ou homologação efetivamente validada e pendência de produção; não falsificar evidências.

### Evidências por execução operacional

Registrar ambiente, conta/cluster (identificador não sensível), responsável/aprovação, commit e digests, versão de configuração, timestamps UTC, tipo de operação, verificações/resultados, impacto, rollback ou recuperação quando aplicável e próxima ação. Referenciar execução CI/artefato sanitizado. Não registrar material secreto ou dados pessoais desnecessários. Atualizar documentação e progresso no mesmo incremento; o roteiro só se torna runbook validado após implementação e ensaio observado.

## 16. Referências técnicas e decisões complementares

- AWS EKS — segurança: https://docs.aws.amazon.com/eks/latest/best-practices/security.html
- AWS EKS — IAM: https://docs.aws.amazon.com/eks/latest/best-practices/identity-and-access-management.html
- AWS EKS — Pod Identity: https://docs.aws.amazon.com/eks/latest/userguide/pod-identities.html
- AWS Secrets Manager — CSI e Pod Identity: https://docs.aws.amazon.com/secretsmanager/latest/userguide/ascp-pod-identity-integration.html
- AWS EKS — NetworkPolicy: https://docs.aws.amazon.com/eks/latest/userguide/cni-network-policy.html
- Terraform — backend S3: https://developer.hashicorp.com/terraform/language/backend/s3
- GitHub Actions — OIDC AWS: https://docs.github.com/en/actions/how-tos/secure-your-work/security-harden-deployments/oidc-in-aws
- GitHub Actions — environments: https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/manage-environments
- AWS Budgets — práticas: https://docs.aws.amazon.com/cost-management/latest/userguide/budgets-best-practices.html
- Kubernetes: https://kubernetes.io/docs/
- Helm: https://helm.sh/docs/
- AWS Pricing Calculator: https://calculator.aws/

Escolhas operacionais complementares (runner privado, managed node groups, SCRAM/ACL, isolamento de limitadores, locking S3, migração por Job, métricas/retencões iniciais e objetivos de recuperação) foram definidas no escopo delegado, não alteram requisitos funcionais. Ferramentas auxiliares, versões exatas, custos, disponibilidade de serviços e parâmetros definitivos devem ser validados nos marcos correspondentes. Não presumir infraestrutura existente ou suporte sem teste. Se houver incompatibilidade com decisões anteriores, registrar e resolver conforme `AGENTS.md` antes de implementar. Este documento encerra a definição principal de operação em M00.03; ADRs e verificação final de prontidão permanecem em M00.04/M00.05.

## Pendência de operação — logs do banco e dados pessoais

M02.03 restringe categorias JDBC sensíveis na aplicação e mantém códigos seguros
no PessoaService. Isso não muda o logging do servidor PostgreSQL. Antes da
publicação, conferir log_error_verbosity, log_min_error_statement, log_statement,
log_parameter_max_length e log_parameter_max_length_on_error conforme a versão,
bem como auditoria, acesso, retenção e coleta. Detalhes de violações de UNIQUE/CHECK
podem conter linhas/valores mesmo sem logs de parâmetros. Não copiar logs brutos
de produção para artifacts do CI ou dashboards. A configuração desses controles
não foi realizada neste bloco; não se declara isolamento de logs da infraestrutura.

## Retenção local de comandos — M02.04

LimpezaIdempotencia.limparLote é operação interna explícita, limitada a 1000,
sem scheduler/endpoints. Configuração portal.idempotencia.retencao (7d por padrão).
Limpeza protege reservas pendentes, resultados não expirados/em uso (SKIP LOCKED)
e resultados de pessoa com Outbox pendente. Não remover eventos não publicados.
Antes da produção, definir agendamento autorizado, acesso, capacidade e descarte
LGPD; a pendência de publicação pode prolongar retenção além da janela inicial.
Não exportar snapshots, hashes ou tabelas pessoais para artifacts/logs. Controle
dos logs de erro/statement/parâmetros PostgreSQL continua requisito pré-publicação.

### Produtor Kafka — M03.01

Definir KAFKA_BOOTSTRAP_SERVERS (ou SPRING_KAFKA_BOOTSTRAP_SERVERS); somente dev assume 127.0.0.1:9092. staging/prod exigem conexão e segurança externas por spring.kafka.security.protocol, spring.kafka.ssl.* e spring.kafka.properties.* (SASL/JAAS em segredo externo), sem valores produtivos no Git. O padrão PLAINTEXT do cliente atende somente o laboratório; produção exige TLS/autenticação/ACL antes de publicação. KafkaTemplate é auto-configurado; sem NewTopic/KafkaAdmin provisioning, preservando Compose e kafka-init. Não há health indicator Kafka que afete a liveness. Indisponibilidade não impede transações cadastrais com Outbox.

BOM Boot 4.1.3 declara Spring Kafka 4.1.3, kafka-clients 4.2.2 e Testcontainers 2.0.5; resolução efetiva será confirmada no CI. Bibliotecas Apache 2.0/MIT conforme projetos oficiais. Fontes: https://docs.spring.io/spring-boot/reference/messaging/kafka.html , https://docs.spring.io/spring-kafka/reference/4.1/kafka/micrometer.html , https://java.testcontainers.org/modules/kafka/ , https://kafka.apache.org/42/configuration/producer-configs/ .

StringSerializer envia chave UUID/pessoaId e JSON UTF-8, sem type headers. acks=all, idempotence=true, retries=2147483647 e max.in.flight=5; retries são limitados por delivery.timeout=15s, request.timeout=5s, max.block=3s. Observação nativa habilitada. Listener de erro substitui a saída padrão com payload por código fixo, sem throwable. Nenhuma exportação externa nova.

### Polling, recuperação e retenção — ADR-020

portal.outbox externaliza polling=1s, lote=100, lease=45s, ack-timeout=20s, janela=30s, backoff-inicial=1s, backoff-maximo=60s, retencao=7d, limpeza=1h e alerta=5m. Configuração validada; lease deve exceder espera de ACK em mais de 10s. Ao alterar timeouts Kafka, manter max.block + espera + confirmação abaixo do lease. Cada aquisição ocorre imediatamente antes de enviar, não no início do lote inteiro. Um ciclo para no lote/janela/interrupção/encerramento e em falha de broker; próximo fixedDelay impede sobreposição local. Entre réplicas, SKIP LOCKED/token fazem exclusão. Encerramento do scheduler aguarda até 60s; crash mantém lease recuperável.

Backoff exponencial com jitter entre metade do teto e o teto, máximo 60s, sem máximo de tentativas. Elegibilidade/lease/retenção usam relógio do PostgreSQL. Limpeza horária em lotes remove só PUBLICADO confirmado fora da retenção e chama limpeza idempotente existente; resultados com qualquer evento não publicado ficam protegidos. Não há exclusão de pendências nem edição automática de histórico. Para evento inválido: interromper ação manual não autorizada, investigar com acesso restrito e schema oficial, preservar payload e aprovar recuperação auditada; não alterar tabelas para mascarar falhas.

Métricas: portal.outbox.pendentes, portal.outbox.idade.segundos, portal.outbox.confirmadas, portal.outbox.falhas, portal.outbox.retentativas e portal.outbox.leases.recuperados, sem labels de IDs/PII. Códigos fixos de alerta, limitados ao intervalo configurado, sinalizam pendência prolongada/contrato/processamento/limpeza. Nenhum endpoint Actuator novo. Logs PostgreSQL/infraestrutura continuam exigindo proteção antes da publicação. Scheduler desligado somente no profile test para fixtures determinísticas; testes chamam polling explicitamente.

Revisão de limites: admin.operation-timeout/close-timeout=3s e admin.properties
request.timeout.ms/default.api.timeout.ms=3000 limitam metadados da observação.
Validação de startup exige ACK timeout >= delivery.timeout e lease > max.block
+ ACK timeout + admin timeout +5s. KafkaTemplate e KafkaProducer ficam em INFO,
pois DEBUG/TRACE do template inclui record; listener seguro registra código fixo.
Não habilitar logs de parâmetros/payload para investigar falhas. Retenção e
métricas aguardam execução dos testes reais no CI.

### CI dos dois microsserviços — Bloco06

Um job Build and Test executa os dois clean verify independentes, builds Docker com tags/scopes de cache distintos e gates Trivy completos para source e ambas imagens. Análise única Sonar pelo agregador após ambos relatórios; cada POM informa caminho absoluto próprio de JaCoCo via project.basedir, sem associação cruzada. Timeout60min cobre downloads frios/duas imagens; não significa tempo observado. Cache Maven compartilhado de artefatos imutáveis com chave portal-backend/hash dos dois wrappers/POMs, prefixo restrito ao mesmo OS/arquitetura/JDK; migração de chave pode gerar cache frio. PR restaura, main bem-sucedida grava; Docker exporta somente main. Artifacts de14dias incluem ambos relatórios, mesmo com falha, sem credenciais/settings/caches. OIDC/Sonar somente main ou PR do próprio repositório; PR de fork mantém demais gates sem autenticação Sonar. Actions/SHAs e scanners/gates preservados; sem análise concorrente ou novo projeto pago.

### Consumo identidade-service — limitação intermediária M03.02

**Registro histórico:** substituído na M03.03 pelo ADR-022 e runbook de recuperação
abaixo. A parada do container não é mais a política normal de falhas conhecidas.

KAFKA_BOOTSTRAP_SERVERS externo (dev127.0.0.1:9092), group identidade-service-pessoas-v1,
StringDeserializer/UTF-8, enable.auto.commit=false e AckMode.RECORD. Serviço transacional
retorna após commit de conta+Inbox, só então listener retorna e container confirma offset
sincronamente pelo padrão nativo. max.poll.records1, max.poll.interval60s, poll1s,
request/defaultAPI15s e transaçãoDB10s. Sem criação automática de tópicos.

CommonContainerStoppingErrorHandler interrompe o container em falha; não há recoverer
que descarte, commit após esgotamento ou DLT improvisada. Pendência preservada no broker.
Até M03.03, um poison pill pode interromper todo o container (incluindo outras partições);
a limitação é deliberada fail-closed, não retry/quarentena completos. Operador deve investigar
com acesso restrito, corrigir causa autorizada e reiniciar serviço/container consumidor;
registro pendente será reentregue. Não avançar offsets manualmente, apagar Inbox ou fabricar
recuperação. Não há endpoint operacional novo ou mecanismo automático provisório.

Listener emite somente código estável e sem causa bruta; SQL/param/payload não são logados.
Observação Micrometer/W3C nativa; métricas processados/duplicados/falhas sem labels pessoais.
Nenhuma autenticação Kafka fictícia: TLS/SASL/ACL externos antes de publicação produtiva.
Referências: https://docs.spring.io/spring-kafka/reference/4.1/kafka/annotation-error-handling.html
 e https://docs.spring.io/spring-kafka/reference/4.1/kafka/receiving-messages/message-listener-container.html .

### Execução do harness entre serviços (somente CI)

Depois dos dois clean verify, gerar target/integration-classpath.txt do colaborador
com dependency-plugin3.10.0:build-classpath (scope=test, não repete testes). Executar
./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify na raiz.
O harness exige Docker Testcontainers, inicia dois PostgreSQL18.7 com bancos/usuários
exclusivos e credenciais fictícias geradas, Kafka4.2.2/script de tópicos original e
as duas JVMs. Não usa Compose, não acessa volumes locais nem controllers preparados.
Filhos recebem somente variáveis necessárias à conexão e execução, sem tokens/credenciais
do CI herdados. Logs são efêmeros, conferidos quanto a PII e removidos; artifacts
incluem apenas relatórios de teste/qualidade/segurança autorizados. Processos de
teste têm timeouts e encerramento próprio. Nenhum servidor/serviço externo criado.

CI inclui harness test-only na análise Sonar única após os dois módulos, mantendo
relatórios de cobertura por aplicação. Maven cache também considera seu POM.
A ferramenta actionlint não estava disponível; API oficial respondeu403/rate limit
na tentativa de obter release, sem repetição. YAML/XML, bash -n e revisão semântica
substituem somente a checagem estática local; pipeline real permanece pendente.

### Recuperação Kafka M03.03 — execução restrita

O profile `recuperacao` é exclusivo, sem servidor web, sem listener e sem execução
Flyway. Executar somente após autorização operacional externa registrada (IAM/OS,
acesso temporário ao ambiente/banco e aprovação do incidente); o parâmetro
`responsavel` é metadado auditável, **não autenticação ou autorização**. O processo
não fornece credencial padrão nem endpoint de bypass. Não executar esse profile
em paralelo com a aplicação no mesmo processo; consumo normal pode continuar em
outras réplicas sob a mesma âncora transacional por pessoa.

Pré-requisitos: migrations implantadas por processo aprovado, credenciais externas
do identidade-service e Kafka, registro durável/ACK DLT confirmado e causa corrigida.
Inspecionar apenas metadados necessários com acesso autorizado; payloads pessoais
não são logs nem artifacts. Não editar payload/eventId, remover fences ou fabricar
snapshot para forçar sucesso. Motivos aceitos: INFRAESTRUTURA_RESTAURADA,
CONTRATO_CORRIGIDO, ANALISE_CONCLUIDA. Identificar o responsável pelo principal da
sessão operacional autorizada; não aceitar identidade enviada por cliente HTTP.

```bash
java -jar identidade-service/target/identidade-service-0.0.1-SNAPSHOT.jar \
  --spring.profiles.active=recuperacao --alvo=pessoa \
  --pessoa-id='<UUID da quarentena>' --operacao-id='<UUID da operação autorizada>' \
  --responsavel='<principal operacional autorizado>' --motivo=INFRAESTRUTURA_RESTAURADA
```

A operação revalida o material original e reutiliza ProvisionamentoContas/Inbox em
READ_COMMITTED sob a âncora pessoa. Processa até100 pendências por operação na ordem
partição/offset; múltiplas partições para o mesmo agregado exigem reconciliação e são
rejeitadas. Resultado PARCIAL mantém quarentena; nova operação autorizada continua o
lote seguinte. Repetir a mesma operação reproduz seu resultado durável; operação
interrompida antes do commit pode ser repetida. Falha desfaz todo o lote, preserva
quarentena e registra REJEITADA em transação independente; nova tentativa após causa
corrigida recebe outro UUID auditável. V1 não resolve versões/papéis/identidades
incompatíveis: manter quarentena e escalar ao domínio responsável. Nunca liberar
por mera chegada de evento posterior. Restrições independentes permanecem.

Para partição suspensa, usar os mesmos metadados e `--alvo=particao --particao=N`
(no lugar de pessoa-id). O procedimento lê o registro original no offset bloqueado,
sem commit de consumer operacional, e exige chave/schema/identidade válidos. Se
material expirou no Kafka, chave continua inválida ou identidade é ambígua, rejeita
sem liberar. Não há reset/avanço de offset. Após liberação durável e revisão do
resultado, reiniciar controladamente a aplicação consumidora normal conforme
procedimento de operação autorizado; ele relê o offset não confirmado. Não purgar
DLT/tópico nem apagar suspensão para contornar a verificação.

A retomada verifica também identidade/hash do transporte e material durável disponível.
Schema válido sozinho não libera material inseguro. Rejeições registram códigos
REJEITADA_<CODIGO>, informados sem SQL/dados pessoais. Um rebalance isolado pode
preservar flags locais de pausa; usar reinício controlado após liberação durável.

Resultados, responsável, motivo, recurso, operação e UTC estão em recuperacoes_kafka
/auditoria_recuperacao. Exit0 indica CONCLUIDA/SEM_PENDENCIAS; exit2 indica
PARCIAL/REJEITADA. Logs mostram apenas código/resultado fixo. Conservar auditoria
(referência180dias), Inbox mínimo90dias e material pendente até reconciliação/revisão
LGPD autorizada. Não há limpeza automática desses dados; revisão de retenção,
criptografia/backup, ACLs operacionais e logs PostgreSQL são obrigações antes da
publicação, não controles de infraestrutura já validados por este incremento.

### Encerramento do Consumer de recuperação — correção do item111

`RecuperacaoOperacional.particao` usa try-with-resources e `Consumer.close()` nativo.
O prazo de leitura permanece15s; limpeza admite até30s (antes5s), sem transação de
negócio aberta e sem auto-commit. Reservar essa margem ao timeout do processo operacional;
falha no fechamento impede a liberação transacional e segue para auditoria sanitizada.
Nos consumidores auxiliares de teste, CloseOptions.timeout(5s) mantém encerramento curto.
[API oficial Kafka4.2](https://kafka.apache.org/42/javadoc/org/apache/kafka/clients/consumer/KafkaConsumer.html#close())
confirma o limite nativo e a depreciação de close(Duration) desde4.1.

## M03.04 — Operação de convites e SMTP

Runtime exige chave externaBase64 de32bytes e versão (PORTAL_CONVITES_CHAVE/PORTAL_CONVITES_VERSAOCHAVE), remetente válido e origem do frontend sem path/query/fragmento/usuário. HTTPS é obrigatório fora de dev/test locais explícitos. Chave nunca no banco ou Git; gerar com CSPRNG em local protegido/gestor de segredos. Exemplo de geração local, sem imprimir o segredo: `umask 077; openssl rand -base64 32 > /caminho/protegido/convites.key`. Não executar em diretório versionado. GestãoAWS/SecretsManager/KMS permanece futura, sem provisionamento neste marco.

SMTP_HOST/PORT/USERNAME/PASSWORD e SMTP_AUTH/SMTP_STARTTLS/SMTP_STARTTLS_REQUIRED/SMTP_SSL configuram o transporte nativo. Defaults seguros:587, autenticação eSTARTTLS obrigatórios. Produção exige credenciais eTLS; nenhuma senha padrão. Mailpit local: profiledev, hostloopback/serviçoDocker controlado, porta1025, flagsAUTH/STARTTLS/STARTTLS_REQUIRED=false, PORTAL_CONVITES_LOCAL=true e origemHTTP sóloopback. Não usar destinatários reais nos ensaios. Defaultdebug=false é validado; não habilitar protocolo/headers/corpos em logs. Mailpit de desenvolvimento não é usado pelas suítes, que criam instância efêmera1.34.1.

Parâmetros portal.convites: custo12 (10–14), polling1000ms (mínimo1000), lote20 (máximo100), lease60s (30–300, validado em relação ao timeout), timeout-smtp3000ms (100–5000 por operaçãoI/O), backoff5s (1–60, progressão exponencial/teto60s). Ajustar lease com margem para SMTP e confirmaçãoDB; timeoutsI/O não são garantia de duração total exata do protocolo. Cada item é adquirido imediatamente antes de preparar/enviar; lote/janela30s limita novos inícios, não corta envio iniciado. Scheduler nativo sem sobreposição local, encerramento aguarda até60s; entre réplicas, SKIP LOCKED/fencing.

### Rotação e recuperação

1. Inventariar notificaçõesPENDENTE/ENVIANDO por versao_chave, sem selecionar cifra/token em saídas. Disponibilizar chave atual e anteriores necessárias via portal.convites.chaves-anteriores no secret/config externo; só atual escreve. Preferir IDs de versão simples em minúsculas.
2. Reiniciar de modo controlado após configuração verificada; não remover chave antiga enquanto existir material pendente correspondente. Nonces96bits aleatórios, chave exclusiva desta finalidade; rotação e volume devem manter margem aos limitesGCM (não se aproximar de2^32 criptografias por chave). Não implementar rotação própria automática.
3. Se chave se perder/for comprometida ou GCM falhar, não editar ciphertext/AAD/token/hash nem armazenar em claro. Falha terminal limpa material. Após correção autorizada, solicitar reenvio pelo serviço interno, que revoga anteriores e emite novo convite; nenhuma API pública está liberada. Contas legadas sem convite também dependem de reenvio interno autorizado.
4. Transientes repetem até4 tentativas totais; backoff inicial5/10/20s, teto60s. Destinatário comprovadamente inválido/autenticação/material são permanentes; desconhecidos conservadores têm código distinto e limite. FALHA exige diagnóstico/configuração/reemissão, não edição de estado para contornar expiração/consumo. Lease expirado é recuperável, worker antigo não confirma.
5. Se houve aceitaçãoSMTP antes de falhaDB, repetição física do mesmo convite é possível; não gerar token em cada tentativa. Um e-mail pode chegar após revogação concorrente, mas seu token é rejeitado. ENVIADO significa aceitaçãoSMTP persistida, não leitura/entrega final.
6. Falha interna de integridade ao registrar convite desfaz provisionamento e suspende partição sem offset. Corrigir a causa e usar o runbookADR022 de retomada do registro original, sem reset/purge. Recuperação parcial não emite convite; só reconciliação completa e elegibilidade permitem uma emissão idempotente. Não remover restrições independentes.

Credencial/token/Conta/auditoria de sucesso atômicos; hashBCrypt fora dos locks. Rejeições de ativação são auditadas separadamente após rollback, sem conta presumida/dados de entrada. Se banco impedir registrar rejeição, estado continua rejeitado e alerta seguro é emitido. Contadores de sucesso só após commit. Métricas portal.convites.gerados, portal.ativacoes.concluidas/rejeitadas, portal.notificacoes.pendentes/idade.segundos/confirmadas/retentativas/falhas.definitivas; nenhum ID pessoal em labels. Alertas de envio/agenda limitados a30s.

### Retenção e publicação futura

Material cifrado/nonce é limpo logicamente no envio, cancelamento, expiração, consumo e falha terminal. Após parada prolongada, limpeza de expirados retoma em lotes; não há limpeza sem processo ativo. WAL, MVCC e backups exigem política externa de retenção/criptografia e acesso, não promessa de apagamento físico instantâneo. Política inicial de metadados terminais/tokens encerrados:90dias; auditoria180dias, revisáveis por finalidade/LGPD antes de produção. Automação de purge desses metadados não implementada; não apagar pendências, Inbox(min90dias) ou fences.

Antes da publicação: proteger chaves/SMTP/DB/logsPostgreSQL, definir backup/retenção e gestão externa de segredos, concluir HTTPS/frontend/ReferrerPolicy e controlesM04 de autenticação/abuso. SES e envio a destinatários reais não foram implementados ou executados. Login/JWT/sessões/recuperação de senha/bootstrap não pertencem a esta entrega.

### Bootstrap cadastral explícito — M03.05

Pré-condições: V6 aplicada pelo processo de migração autorizado, imagem aprovada, banco cadastral e rede existentes; operador autorizado externamente pelo SO/IAM. Não utilizar bootstrap para recuperar acesso após inicialização. Bases legadas com gerente exigem procedimento específico, sem adoção/reset automático.

Preparar fora do Git (por exemplo `.bootstrap-private/`) JSON UTF-8 limitado a16KiB com `operacaoId` UUID, `responsavel` identificador operacional controlado, `nome`, `cpf`, `emailCorporativo`, `matricula`, `cargo`, `dataAdmissao` ISO; `setorId` e `telefone` opcionais. Não aceitar `papel`, `situacao`, senha/hash ou campos desconhecidos. Configurar allowlist corporativa externa. PapelGERENTE e situaçãoATIVO são definidos no código. Responsável declarado não autentica o executor.

Gerar chave HMAC aleatória de32bytes, Base64 em arquivo separado, distinta da chave de convites. Arquivos0400 (UID10001) ou0440 com grupo10001, sem permissões de escrita/executar/outros; montagem somente leitura. Preservar chave/versionamento e entrada em armazenamento operacional protegido para replay, sem duplicar dados pessoais em auditoria. Não imprimir conteúdo ou passá-lo como argumentos.

Exportar somente caminhos `BOOTSTRAP_CONFIG_FILE`, `BOOTSTRAP_KEY_FILE`, `BOOTSTRAP_KEY_VERSION`, imagem `COLABORADOR_BOOTSTRAP_IMAGE` e configuração não pessoal `BOOTSTRAP_APPLICATION_JSON`; DataSource/credencial devem vir do mecanismo protegido operacional. Executar explicitamente `docker compose -f compose.yml -f compose.bootstrap.yml --profile bootstrap run --rm bootstrap`. O `up` convencional não inicia o serviço operacional; nenhuma porta é publicada. A imagem usa usuário10001. Profilebootstrap é exclusivo, modoNONE e workers desabilitados; sobrescrita para modo web é rejeitada antes de servidor. Flyway fica desabilitado no Job por padrão: migrar previamente, não contornar validaçãoHibernate.

Resultado: saída0 paraCONCLUIDO/REPLAY,2 para rejeição operacional; falhas anteriores ao runner também saem com código não zero. Processo encerra e fecha contexto/conexões; não aguarda Kafka/SMTP. Verificar metadados de `controle_bootstrap`/`auditoria_bootstrap` e Outbox pendente sem selecionar payload pessoal. Worker normal publica o evento; identidade provisiona conta/convite posteriormente. Acompanhar métricas, Inbox, Mailpit exclusivamente em testes, e ativação pelo mecanismo autorizado. Replay exige mesma operação/responsável/entrada normalizada/chave e não recria efeitos. Operação diferente/divergente ou gerente preexistente são rejeitados.

Remover a cópia temporária protegida somente após garantir retenção operacional segura da configuração/chave; revogar acesso ao material de execução. Indisponibilidade de banco exige corrigir infraestrutura e repetir a mesma operação, sem SQL manual de cadastro, reset de controle ou nova identidade. Validação Compose é estática nesta etapa; execução containerizada ponta a ponta e IAM/RBAC/secrets/KubernetesJob produtivos permanecem pendentes.

### Continuidade administrativa — controles internos

`ContinuidadeAdministrativa.restringirAdministrativamente` adquire a linha única da organização, depois a âncora da pessoa, consulta aptidão no banco primário e aplica restrição/auditoria na mesma transação. A futura entrada autenticada deve utilizar essa composição, não consultar quantidade e decidir depois. `ProtecaoPessoa.restringir` permanece contenção técnica interna: comprometimento/quarentena não pode ser impedido pela guarda; incidente pode deixar zero aptos e exige procedimento excepcional futuro, nunca novo bootstrap. Ativação adquire organização somente após BCrypt; recuperação de quarentena segue organização→pessoa. Fluxos que começam pela pessoa não adquirem organização posteriormente.

Métrica `identidade.gerentes.aptos` não é fonte de decisão: consulta indisponível produzNaN, não zero. Planejar alerta de zero aptos após inicialização/ativação inicial, correlacionando contexto operacional sem consulta cruzada direta aos bancos. Não há sessão como requisito de aptidão. Pendem autorizaçãoHTTP/M04, sagas/M07 e recuperação administrativa excepcional. Não usar atualizaçãoSQL de restrições/contas para contornar os fluxos.

Alternativa local com JDK21 e dependências isoladas: depois de exportar caminhos/configuração protegidos e DataSource externo, executar `SPRING_PROFILES_ACTIVE=bootstrap java -jar colaborador-service/target/colaborador-service-0.0.1-SNAPSHOT.jar`. Não transportar dados pessoais em argumentos. Diretório protegido deve ter acesso restrito (por exemplo0700). A execução real desta forma foi validada nos testes de processo e no harness com bancos efêmeros; não equivale à validação de Compose/Kubernetes produtivo.

### Chaves de assinatura da identidade — Bloco10 (integração ainda pendente)

A identidade exige `portal.autenticacao.emissor`, `audiencia`, `kid-ativo` e `arquivo-chaves`. Valores de acesso/refresh/absoluta têm defaults5min/7dias/30dias e aceitam durações inteiras coerentes: acesso1s–15min, refresh até30dias e absoluta até90dias, sempre acesso≤refresh≤absoluta. Nenhuma chave é gerada pela aplicação produtiva. Emissor é identificadorHTTPS; seu carregamento não consulta DNS ou endpoint remoto. Falta de configuração, arquivo, permissão ou par válido impede inicialização. Recuperação operacional também precisa da configuração porque usa a aplicação da identidade.

Para desenvolvimento **exclusivamente local**, o operador pode gerar manualmente chave descartável com JDK21/Nimbus já resolvido, sem imprimir material privado. Não executar isto para produção nem reutilizar chave local em ambiente publicado. Da raiz, preparar diretório0700; dentro de identidade-service, preparar classpath e executar o bloco JShell. CREATE_NEW impede sobrescrever uma chave já existente:

```bash
umask 077
mkdir -p .segredos-locais
chmod 700 .segredos-locais
cd identidade-service
./mvnw -B org.apache.maven.plugins:maven-dependency-plugin:3.10.0:build-classpath -Dmdep.outputFile=target/crypto-classpath.txt
export PORTAL_CHAVES_JWT="$(pwd)/../.segredos-locais/jwks-dev.json"
jshell --class-path "$(cat target/crypto-classpath.txt)" <<'JAVA'
{
    var generator = java.security.KeyPairGenerator.getInstance("RSA");
    generator.initialize(3072);
    var pair = generator.generateKeyPair();
    var jwk = new com.nimbusds.jose.jwk.RSAKey.Builder((java.security.interfaces.RSAPublicKey) pair.getPublic())
        .privateKey((java.security.interfaces.RSAPrivateKey) pair.getPrivate()).keyID("dev-1")
        .keyUse(com.nimbusds.jose.jwk.KeyUse.SIGNATURE).algorithm(com.nimbusds.jose.JWSAlgorithm.RS256).build();
    var file = java.nio.file.Path.of(System.getenv("PORTAL_CHAVES_JWT"));
    java.nio.file.Files.writeString(file, new com.nimbusds.jose.jwk.JWKSet(jwk).toString(false), java.nio.file.StandardOpenOption.CREATE_NEW);
    java.nio.file.Files.setPosixFilePermissions(file, java.nio.file.attribute.PosixFilePermissions.fromString("r--------"));
}
/exit
JAVA
export PORTAL_AUTENTICACAO_EMISSOR=https://identidade.example.com
export PORTAL_AUTENTICACAO_AUDIENCIA=portal-api
export PORTAL_AUTENTICACAO_KIDATIVO=dev-1
export PORTAL_AUTENTICACAO_ARQUIVOCHAVES="$PORTAL_CHAVES_JWT"
```

O bloco é procedimento documentado, não foi executado para gerar chave produtiva pelo agente. O arquivo privado requer0400 ou0440, diretório confiável e montagemread-only **somente** na identidade, com UID/GID autorizado (imagem usa10001). Nunca transportar o conteúdo em CLI, log, secretversionado ou Dockerfile. Caminhos POSIX são exigidos; para Windows usar ambienteLinux/WSL adequado. Preservar material de produção externamente entre reinícios/réplicas. ConfiguraçãoSMTP/DB permanece externa e separada. Não há endpointJWKS neste marco.

Rotação: provisionar nova chave fora da aplicação; primeiro distribuir arquivo com a privada atualmente ativa e a **nova pública** a todas réplicas; depois substituir por nova privada ativa e públicas nova/anterior, alterando kid-ativo. Confirmar distribuição pública antes de iniciar nova assinatura. Manter pública anterior pela maior validade dos tokens emitidos+tolerância30s, considerando réplicas/relógios e verificadores. Só então removê-la. Não apagar chaves ou regenerar a ativa silenciosamente na inicialização. A retirada por comprometimento é excepcional: interromper assinatura/confiança, invalidar sessões afetadas e atualizar todos os validadores; não aguardar apenas cacheJWKS ou expiração. IAM/RBAC/KMS/secrets e endpoints futuros não estão implementados aqui.

Criação de sessão/renovação/revogação são serviços internos em desenvolvimento neste ponto. A futura camada pública deve usar `FluxoSessoes`, derivar conta/pessoa da identidade autenticada e aplicar os controlesHTTP dos marcos correspondentes; não aceitar snapshot/owner arbitrário do cliente. Repetição de refresh de resultado incerto não é segura: pode revogar a sessão por reutilização. Nenhum cookie ou endpointHTTP novo foi ativado. Revogação imediata nos recursos depende da consulta autoritativa futura da M04.02/M04.03, não apenas da assinaturaJWT. Não resetar revisão de credencial ou excluir histórico de tokens para contornar controles.


#### Operação das sessões internas — M04.01

Sessões e refresh são duráveis no banco da identidade; reinício exige o mesmo conjunto autorizado de chaves externas. Não limpar tokens consumidos antes da expiração absoluta: sustentam detecção de reutilização. Nenhuma limpeza desse histórico foi implementada. V13 revoga sessões legadas sem prova da revisão de credencial e mantém seu histórico. A sequência de revisões de credencial é monotônica global e deve ser preservada nos backups/restaurações.

Renovação sem resultado confirmado exige novo login; não implementar retry automático de refresh. Revogação global cria fence contra provas de autenticação anteriores; restrição/quarentena revoga na mesma transação e recuperação não restaura sessões. Não há comando público de administração de sessões neste incremento. Métricas `portal.autenticacao.*` e `portal.sessoes.*` usam somente resultados de cardinalidade limitada; não são fonte de autorização. Auditoria contém IDs internos e códigos, não material de autenticação. Falha de sink de métrica após commit não desfaz nem mascara o estado de segurança já confirmado. Aplicar controle de acesso, backup e retenção à auditoria antes da publicação. Segurança HTTP e verificação de sessão nos serviços consumidores continuam pendentes.


### Fundação de clientes OAuth2 — Bloco11A

Ainda não há endpoint/CLI de provisionamento nem cliente produtivo automático. Registro interno usa JdbcRegisteredClientRepository e V14; novo cliente é bloqueado. Futuro procedimento autorizado deve gerar secret forte exclusivo por aplicação em contexto protegido, entregar original somente ao gestor de segredos do cliente e usar encoderBCrypt existente (inicial12) para persistir somente hash. Definir client ID exclusivo, subconjunto mínimo de scopes contratuais e TTL de até5min; conferir dados antes de habilitação explícita. Não colocar secret/hash em argumentos, arquivos versionados ou logs; identificação de operador não substitui autorização externa.

Atualizar hash/client_secret_expires_at não remove bloqueio. Bloquear o registro impede sua recuperação pelo repository usado pelo emissor futuro; não comprova invalidação de tokens já emitidos. Procedimento produtivo de rotação/revogação, auditoria, invalidação efetiva e autenticação/autorização HTTP serão consolidados na continuidade da M04.02. Bibliotecas transitivas Web/Resource Server não são filtros ativos. Não habilitar starter/configuração HTTP para experimentar esse registro. Ver [ADR-026](adr/ADR-026-authorization-server-e-clientes-de-servico.md).

### M04.02 — Configuração e operação da comunicação interna

Identidade: preservar `portal.autenticacao.emissor` HTTPS fixo e arquivo protegido de chaves RSA/ativo da M04.01. Configurar `portal.oauth2.audiencia-interna` (default portal-internal) e `portal.oauth2.cliente-validacao` (default colaborador-service). Provisionar HTTPS real da aplicação em prod/staging; header Forwarded não substitui TLS. Somente POST /oauth2/token, GET /oauth2/jwks e POST /internal/v1/sessoes/validacao integram esta entrega HTTP. Não publicar rotas internas no Gateway/ALB público.

Cadastro: fornecer IDENTIDADE_BASE_URL, IDENTIDADE_TOKEN_URL (mesma origem, caminho /oauth2/token), IDENTIDADE_CLIENT_ID e IDENTIDADE_CLIENT_SECRET por gestão externa protegida; IDENTIDADE_SCOPE aceita somente sessoes:validar neste incremento. Não colocar segredo em command line, URL ou logs. Em dev/test isolado, IDENTIDADE_PERMITIR_HTTP_LOCAL=true permite somente loopback. Em prod/staging, nunca. Configuração ausente/inválida falha na inicialização normal; bootstrap não instancia a integração.

Propriedades `portal.identidade`: conexao300ms, resposta700ms, token-timeout1s, espera-token200ms, margem-token30s, orcamento3s (máximo10s). Em `portal.identidade.resiliencia`: concorrentes8, espera50ms, janela10, minimo5, percentual50, aberto30s, half-open2, tentativas2 e atraso100ms. Ajustes devem respeitar validações e ser acompanhados de testes/capacidade; nenhum fallback autoriza. O orçamento inclui fila/lock/OAuth/rede/retry; saturação e circuito aberto resultam em indisponibilidade. Monitorar métricas portal.identidade.* e resilience4j.*, sem labels pessoais. False não significa indisponibilidade; indisponibilidade nunca pode ser usada como true pela futura camadaHTTP.

Provisionamento autorizado: sob controle externo de execução/IAM, gerar secret forte exclusivo por aplicação (material aleatório de256bits), entregar original somente ao gestor de segredos do cliente, codificar via PasswordEncoder existente e chamar ClientesServico.save em contexto operacional restrito. Conferir clientId, scopes mínimos e TTL; registro inicia bloqueado. Habilitar explicitamente via definirHabilitado após a distribuição segura. Essas APIs internas não são endpoints ou ferramenta produtiva de administração; não usar fixtures de teste em produção. Registrar aprovação/auditoria operacional externa conforme controles do ambiente.

Bloqueio/comprometimento: definirHabilitado(false) confirma nova revisão e invalida tokens antigos. Rotação: bloquear, gerar/distribuir novo material, gravar somente hash/client_secret_expires_at pelo registro oficial, conferir consumidores e habilitar explicitamente. V15 cria revisão por sequência/trigger para mudanças relevantes, inclusive permissões; nunca resetar sequência/revisão para reativar token antigo. Reabilitar não restaura Bearers anteriores. Não persistir Bearers para auditoria ou exportá-los em relatórios. Nenhuma limpeza da revisão do cliente acompanha retenção de sessão/Outbox.

Na falha de401/403 o cadastro elimina seu token local sem repetir a chamada; verificar credencial/scopes/estado externamente. Em503, timeout ou circuito aberto, manter fail-closed e recuperar infraestrutura. Não fazer retry de refresh de usuário ou comando mutável de resultado incerto. Rotação RSA segue procedimento anterior: JWKS público pode coexistir com chaves anteriores; chave privada permanece na identidade. Não há dependência de DNS externo para contratos Kafka.

Validação executada somente em ambientes efêmeros locais (PostgreSQL/Kafka/Mailpit e aplicações independentes), sem Docker Build, scans ou provisionamento externo. Gestão produtiva de secrets, TLS/CA, IAM/RBAC, NetworkPolicy/Security Groups, logs PostgreSQL e deployment continuam pendentes; nenhuma implantação produtiva foi validada nesta entrega.

### Fundação12A — JWKS de usuário

No cadastro normal configurar JWT_USUARIO_EMISSOR (HTTPS fixo), JWT_USUARIO_AUDIENCIA (mesma audiência de usuário do emissor) e JWT_USUARIO_JWKS_URI (base autorizada da identidade + /oauth2/jwks). Não derivar de tokens, Host ou outros headers. HTTP somente loopback/dev/test com IDENTIDADE_PERMITIR_HTTP_LOCAL já explícito; prod/staging exigem TLS real e certificados válidos. Conexão/leitura reutilizam portal.identidade.conexao/resposta. Não há contato JWKS ao iniciar nem autenticação OAuth2 para buscar chaves públicas. Profile bootstrap não inicializa o novo decoder.

Em comprometimento: suspender assinatura com a chave, provisionar nova ativa, remover chave comprometida dos conjuntos confiados/publicados, configurar portal.jwt-usuario.kids-bloqueados em cada serviço e substituir/reiniciar todas as réplicas de validação, confirmando configuração aplicada. Atualizar também o conjunto local do decoder de serviço da identidade, que possui política separada. Não esperar apenas a expiração do cache JWKS. Invalidar sessões afetadas por operação autorizada existente. O12A não implementa recarga distribuída, endpoint de chaves ou infraestrutura produtiva.

Falha para obter material necessário gera ChavesPublicasIndisponiveisException, distinta de BadJwtException por token inválido; futura camada12B deve responder fail-closed e distinguir503 de401. Chave pública em cache não representa sessão válida. Integração completa e infraestrutura produtiva permanecem pendentes.


### 12C.1 — build da biblioteca técnica

Antes de compilar qualquer serviço, executar da raiz `./colaborador-service/mvnw -B -f portal-security-common/pom.xml clean install` com JDK21. Os builds dos serviços continuam separados, usando o JAR instalado e os wrappers existentes. Para imagens, a partir da raiz, usar `docker build --progress=plain -f colaborador-service/Dockerfile -t colaborador-service:local .` ou `docker build --progress=plain -f identidade-service/Dockerfile -t identidade-service:local .`. Os contextos antigos por diretório registrados historicamente foram substituídos em12C.1. A allowlist `.dockerignore` na raiz exclui segredos, saídas de build e arquivos externos ao código necessário. A imagem final contém somente o JAR da aplicação com sua dependência; UID/GID, digests e remediação glibc preservados. CI instala a biblioteca e mede cobertura comum antes da análise Sonar. Sem deploy autorizado.


### 12F — execução de segurança distribuída

O harness mantém o comando existente `./colaborador-service/mvnw -B -f integration-tests/pom.xml clean verify` após builds dos serviços e geração da classpath do launcher, conforme CI. Usa diretório temporário privado com arquivo access.jwt de permissão0600, jamais artefato publicado, e remove arquivos no encerramento. Cadastro em servlet somente no loopback e porta aleatória, com política produtiva deny-all e sem handlers de negócio. A fixture verifica titularidade em chamada de aplicação sob autenticação real, e HTTP real401/403/503. Não substituir essa verificação por endpoints provisórios nem reutilizar token/chaves de teste em produção.


### Remediação temporária CVE-2026-150246 (17/12/2026)

Os três Dockerfiles atualizam login/passwd a partir dos repositórios Ubuntu Noble oficiais e exigem versão >= 1:4.13+dfsg1-4ubuntu3.4 conforme USN-9867-1. Manter fixação de digests e remediação glibc; retirar a atualização temporária somente após adoção de bases corrigidas e confirmação integral no Trivy. Não ignorar CVE nem aceitar pacote antigo quando mirror estiver atrasado.
