# ADR-001 — Microsserviços por domínio e persistência isolada

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M01–M07

## Contexto

RF-001 a RF-021 exigem gestão cadastral e ciclo de identidade com responsabilidades distintas. O projeto também precisa demonstrar integração e consistência distribuída, sem transformar cada entidade em serviço.

## Decisão

- Dois serviços de negócio: `colaborador-service` (pessoas, setores, situação funcional) e `identidade-service` (contas, credenciais, sessões, autorização e bloqueios); `api-gateway` para entrada pública, `frontend` para interface.
- Monorepo com builds e deploys independentes, sem módulo Maven compartilhado inicialmente. PostgreSQL com `colaborador_db` e `identidade_db`, usuários exclusivos, Flyway e `ddl-auto=validate`. Sem acesso cruzado, FKs ou entidades JPA compartilhadas.
- Comunicação HTTP para confirmação imediata e Kafka para fatos de negócio. RDS físico compartilhado inicialmente é admissível se isolamento lógico e capacidade forem comprovados; a propriedade dos dados continua separada.

## Alternativas consideradas

- Monólito modular: menor custo e complexidade operacional, alternativa válida para um produto pequeno, mas não demonstra os objetivos distribuídos deste projeto.
- Um serviço por entidade ou banco compartilhado: aumenta fragmentação ou acoplamento, sem benefício proporcional.

## Consequências e validação

- Autonomia de evolução e propriedade clara; exige contratos, integração, testes de falhas e observabilidade distribuída.
- Unicidade global de CPF, matrícula e e-mail permanece no domínio cadastral, independentemente de papel; identidade tem suas próprias restrições de conta.
- Validar isolamento, transações, migrações e dependências antes de considerar os incrementos concluídos.

## Referências normativas

- [02-REQUISITOS.md §§2–6](../02-REQUISITOS.md)
- [03-ARQUITETURA.md §§3–8](../03-ARQUITETURA.md)
- [09-OPERACAO.md §6](../09-OPERACAO.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
