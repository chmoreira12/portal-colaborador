# ADR-013 — CI/CD e promoção imutável de releases

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M01, M09–M12

## Contexto

O monorepo contém aplicações independentes e contratos compartilhados. A entrega precisa reproduzir exatamente o artefato homologado e limitar privilégios de publicação e deploy.

## Decisão

- GitHub Actions com detecção de aplicações afetadas e dependências transversais. CI sem privilégios roda build/testes/análise/Trivy/gates; publicação e deploy separados, jobs privilegiados via OIDC para AWS, sem chaves permanentes.
- Construir imagens uma vez por versão/aplicação, publicar ECR, registrar digest e manifesto de release. Homologação automática apenas quando ambiente autorizado e provisionado; produção com aprovação manual e promoção dos mesmos digests, sem recompilação.
- Runner de deploy efêmero dedicado na VPC quando necessário para API privada; não executar PRs não confiáveis nele. Migrações, smoke/E2E, observabilidade e rollback conforme operação; Terraform apply e custos exigem autorização.

## Alternativas consideradas

- Deploy manual por SSH/console: pouca rastreabilidade e risco de divergência; acesso excepcional apenas por procedimento autorizado.
- Rebuild em produção ou tags mutáveis: artefato pode divergir do homologado.
- GitOps com Argo CD: alternativa profissional, mas pipeline GitHub Actions + Helm atende ao escopo atual sem mais um controlador.

## Consequências e validação

- Entrega rastreável e rollback de imagem reproduzível quando dados/schema forem compatíveis. Exige manutenção de workflows, permissões, registry, evidências e estado de release.
- Rollback de aplicação não é rollback de banco; mudanças incompatíveis exigem procedimento explícito e possível correção forward. Preservar digests anteriores e controles de segurança.
- Validar ambientes protegidos e planos disponíveis; nenhuma publicação/deploy é considerada realizada nesta fase documental.

## Referências normativas

- [03-ARQUITETURA.md §14](../03-ARQUITETURA.md)
- [06-TESTES.md §12](../06-TESTES.md)
- [09-OPERACAO.md §§7–9,15](../09-OPERACAO.md)
- [AGENTS.md §12](../../AGENTS.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
