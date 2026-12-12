# ADR-019 — Preparação HTTP isolada e contratos executáveis

**Status:** Aceita; Bloco 04 aprovado integradamente em 057733d/run 48928116944, conforme mentor.
**Data:** 2026-12-12
**Marco:** M02.05

## Contexto e decisão

Núcleo aprovado não autoriza publicar administração sem segurança. Controllers
ficam em br.com.portalcolaborador.http, irmão da raiz de scan
br.com.portalcolaborador.colaborador; nenhuma configuração principal os importa.
Testes importam explicitamente os tipos, sem profile/feature flag que habilite
rotas desprotegidas. M04 deverá implementar segurança real antes de ativá-los.

Cadastros chamam somente ComandosCadastrais com ator UUID do Principal autenticado
e chave validada. Não aceitar ator no corpo/header. Consultas e demais mutações
de setores usam núcleo existente; concorrência e locks não são decididos no HTTP.
Location é caminho relativo constante + UUID, sem confiança em Host/forwarded.
Versão cadastral forma ETag; sem integraçãoVersion, DTOs JPA ou exclusão física.

Springdoc é dependência de teste sem UI; geração e comparação com OpenAPI 3.1
acontecem no contexto isolado, nunca no runtime. Testes usam Spring Security Test
com política de GERENTE e Principal oficial; isso não valida JWT, sessão ou
segurança produtiva. Testes reais de banco e regressão de não exposição permanecem.

## Alternativas e consequências

Profile/propriedade de bypass poderia ser habilitado inadvertidamente; rejeitado.
Publicar controller e prometer proteção futura também foi rejeitado. Separação
explícita exige importação deliberada posterior e teste que impeça registro acidental.
A especificação normativa e a gerada têm conferência executável, com diferenças
de normalização/nomenclatura declaradas, sem carregar o normativo como geração.

As bibliotecas spring-security-config/web/test são dependências apenas de teste,
sem starter de segurança ou auto-configuração produtiva. CSRF permanece nativo no
contexto isolado. A geração Springdoc parte dos tipos reais e recebe somente
metadados HTTP de teste; a especificação normativa é lida apenas na comparação.
Divergências intencionais e limites estão em docs/contracts/README.md.

### Encerramento M02 — evidência integrada

M02.05 e M02 CONCLUÍDAS no estado 057733d, run 48928116944 aprovado na primeira tentativa conforme mentor: 319 testes (201 unitários/MVC e 118 integração), sem falhas/erros/ignorados, Maven/Docker/Trivy/JaCoCo/Quality Gate aprovados. A aprovação integrada supera a pendência de CI do Bloco 04; não comprova execução separada de cada commit. Controllers continuam fora do component scan. Autenticação, autorização, alterações sensíveis e proteção dos logs PostgreSQL seguem pendentes. Próxima implementação: M03.01 Kafka Producer e Polling Publisher, ainda em andamento.
