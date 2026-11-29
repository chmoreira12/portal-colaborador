# ADR-012 — Docker, Kubernetes, Helm e AWS com Terraform

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M01, M10–M12

## Contexto

O projeto deve demonstrar o ciclo do código à produção com ambiente local reproduzível e serviços gerenciados na AWS, preservando isolamento, segurança e controle de custos.

## Decisão

- Docker Compose local, kind para laboratório Kubernetes, Helm para workloads. Produção-alvo EKS com managed node groups, ECR, RDS PostgreSQL, MSK, ElastiCache compatível Redis OSS, SES, VPC, ALB/ACM, IAM, Secrets Manager/KMS, S3 e Budgets.
- Terraform versionado para infraestrutura AWS; state S3 privado, criptografado, versionado e locking nativo `use_lockfile`; states e ambientes isolados. Helm gerencia workloads sem disputar recursos com Terraform.
- Rede privada, EKS API privada como preferência, IAM mínimo, Pod Identity e CSI para secrets, TLS, NetworkPolicy aplicada por CNI compatível, workloads não root. Migrações Flyway por Jobs em staging/prod e estratégia expand-contract conforme operação.

## Alternativas consideradas

- Apenas VM/Docker Compose ou ECS: menor complexidade em alguns cenários, mas não atende integralmente ao objetivo de praticar Kubernetes/EKS.
- Autogerenciar todos os bancos/brokers no EKS: maior carga operacional; serviços gerenciados são o alvo, não obrigação de provisionar sem orçamento.
- Criar recursos manualmente no console ou usar Helm para tudo: reduz reprodutibilidade ou mistura ownership de recursos.

## Consequências e validação

- Infraestrutura reproduzível e experiência em orquestração/cloud; custo contínuo, IAM, rede e recuperação mais complexos. EKS/MSK e componentes auxiliares podem ter custos significativos.
- Região, domínio, quotas, versão, orçamento e dimensionamento precisam de validação/autorização em M11; laboratório local não comprova produção.
- Ensaiar backup, restauração, migração, rollback e destruição autorizada; não reduzir segurança para economizar.

## Referências normativas

- [03-ARQUITETURA.md §§11,14](../03-ARQUITETURA.md)
- [04-SEGURANCA.md §13](../04-SEGURANCA.md)
- [07-ROADMAP.md §§13–15](../07-ROADMAP.md)
- [09-OPERACAO.md §§2–7,11,14](../09-OPERACAO.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
