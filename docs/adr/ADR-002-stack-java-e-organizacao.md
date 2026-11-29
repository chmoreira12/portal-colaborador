# ADR-002 — Java 21, Spring Boot 4 e arquitetura interna

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M01

## Contexto

Precisamos de uma base profissional, compatível com o ecossistema Java e que permita aprender persistência, testes, segurança e integração sem complexidade estrutural artificial.

## Decisão

- Java 21 LTS, Spring Boot 4.x, Maven Wrapper por aplicação e gerenciamento de dependências por BOMs compatíveis. Spring MVC nos serviços de negócio, Gateway reativo, Spring Data JPA/Hibernate e Flyway.
- Package by Feature com controller, service, repository, entity, DTO e mapper conforme necessidade. Injeção por construtor; regras de negócio e limites transacionais nos services; DTOs explícitos, sem exposição direta de entidades.
- Versões exatas estáveis, compatibilidade do Spring Cloud, ferramentas de teste e bibliotecas serão verificadas nas fontes oficiais e fixadas nos builds nos incrementos correspondentes.

## Alternativas consideradas

- Java de LTS mais recente: possível, mas Java 21 é a base já escolhida; atualizar exige avaliação de compatibilidade e benefício.
- Spring Boot 3.x: amplo legado instalado; não é a versão-alvo aprovada. Eventual impedimento material de Boot 4 deve ser documentado, não contornado silenciosamente.
- Arquitetura hexagonal completa desde o início: útil quando as fronteiras justificam, mas a organização em camadas por funcionalidade atende à complexidade atual.

## Consequências e validação

- Boa integração de ferramentas e separação de responsabilidades. O Boot 4 traz mudanças de dependências e APIs; experiência com 3.x não garante compatibilidade automática.
- Validar Java/Maven, compilação, testes, dependências, starters, plugins e versões antes de iniciar o código afetado. Não atribuir predominância de mercado ao Boot 4 sem evidência.

## Referências normativas

- [03-ARQUITETURA.md §§2,4–6,13](../03-ARQUITETURA.md)
- [06-TESTES.md §2](../06-TESTES.md)
- [07-ROADMAP.md §4](../07-ROADMAP.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
