# ADR-010 — Testes automatizados e Quality Gates

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M01–M12

## Contexto

Os requisitos exigem evidências de comportamento real, concorrência, segurança e recuperação. Testes exclusivamente unitários ou manuais não cobrem as fronteiras distribuídas.

## Decisão

- JUnit Jupiter gerenciado pelo Boot, Mockito, AssertJ, Spring Security Test, MockMvc/WebTestClient, Testcontainers com infraestrutura real, WireMock para HTTP e Surefire/Failsafe. Sem H2 como substituto do PostgreSQL. Vitest/Angular TestBed, Playwright e k6 OSS.
- Testar por risco e por camada, com matriz RF-001 a RF-021, contratos OpenAPI/JSON Schema, casos de falha e regressão; suites isoladas e reproduzíveis, sem AWS para testes locais.
- JaCoCo/LCOV, SonarQube Cloud e Trivy em GitHub Actions, gates conforme 06: meta de 80% de cobertura de código novo, critérios complementares de linhas/branches e bloqueio de vulnerabilidades conforme política. TDD recomendado para regras e correções.

## Alternativas consideradas

- Apenas E2E: execução mais lenta, difícil isolamento e diagnóstico. Apenas mocks: não evidencia semântica PostgreSQL/Kafka/Redis.
- Cobertura 100% como objetivo exclusivo: incentiva testes artificiais; não substitui aceite e segurança.
- Testes manuais sem automação: não garantem regressão reproduzível.

## Consequências e validação

- Feedback precoce e confiança nas mudanças; custo de manutenção, execução e ambientes de teste. Controle de flaky tests e tempo de CI.
- Validar compatibilidade das bibliotecas e disponibilidade do plano Sonar. Gates não podem ser ocultados ou desativados; registrar bloqueios. Não afirmar cobertura/testes sem execução real.

## Referências normativas

- [06-TESTES.md §§1–13](../06-TESTES.md)
- [03-ARQUITETURA.md §13](../03-ARQUITETURA.md)
- [07-ROADMAP.md §§4,12](../07-ROADMAP.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
