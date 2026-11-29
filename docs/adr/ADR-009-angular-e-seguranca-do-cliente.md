# ADR-009 — Angular SPA e armazenamento de credenciais

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M04, M08

## Contexto

A interface corporativa precisa consumir os contratos REST, oferecer jornadas administrativas e de titularidade, e manter segurança no navegador.

## Decisão

- Angular, TypeScript, Angular Material, RxJS, npm e Nginx. Componentes standalone, Reactive Forms, Router, interceptors e guards. Mesma origem HTTPS da API em produção; acesso somente ao Gateway para APIs públicas.
- Access Token em memória; Refresh Token exclusivamente cookie HttpOnly, Secure em produção, SameSite=Strict, sem Domain, Path definido no contrato. CSRF e verificação de origem nas operações por cookie; renovar com coordenação single-flight inclusive entre abas quando suportado.
- Não armazenar tokens em localStorage/sessionStorage; CSP, CORS restrito, tratamento de Problem Details e autorização efetiva no backend.

## Alternativas consideradas

- React: ecossistema relevante e alternativa viável; Angular escolhido pela estrutura integrada e aderência ao objetivo corporativo Java do projeto, sem afirmar predominância universal.
- SSR ou BFF: válidos conforme requisitos, mas SPA e fluxo próprio de identidade foram aprovados para a versão 1.0; BFF poderia reduzir exposição de access token no navegador, com outra arquitetura de sessão.
- Guard de frontend como autorização: insuficiente, pois chamadas diretas continuam possíveis.

## Consequências e validação

- Organização de frontend consistente e experiência de ponta a ponta. Exige tratamento cuidadoso de XSS, CSRF, múltiplas abas e expiração; token em memória não elimina risco de XSS.
- Validar comportamento real dos cookies, interceptors, erros, autorização, rotas e renovação com testes E2E. Não relaxar controles para facilitar desenvolvimento.

## Referências normativas

- [03-ARQUITETURA.md §3.4](../03-ARQUITETURA.md)
- [04-SEGURANCA.md §8](../04-SEGURANCA.md)
- [05-CONTRATOS.md §§5–8](../05-CONTRATOS.md)
- [06-TESTES.md §10](../06-TESTES.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
