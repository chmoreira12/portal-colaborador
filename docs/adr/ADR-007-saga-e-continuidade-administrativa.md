# ADR-007 — Saga Orquestrada e proteção do último gerente

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M03, M07

## Contexto

Inativar, reativar ou trocar e-mail exige coordenação entre cadastro e identidade, evitando janelas de acesso indevido. RF-010 protege o último gerente efetivamente apto.

## Decisão

- Saga Orquestrada persistente no colaborador-service, sem framework externo inicial; intenção, operationId, versões, comandos HTTP idempotentes de preparação/conclusão, Outbox e reconciliação. Não manter transação de banco aberta durante HTTP.
- Inativação: bloquear/revogar na identidade antes de concluir cadastro. Reativação: commit cadastral antes de remover exclusivamente o bloqueio cadastral. E-mail: reservar unicidade, bloquear temporariamente e revogar antes do commit; concluir com novo endereço e preservar bloqueios independentes. Nunca responder sucesso final antes de confirmação; 202 e consulta de operação quando pendente.
- Identidade serializa alterações que reduzam elegibilidade administrativa por lock transacional comum; proibir autoalteração de situação, proteger último gerente apto e tratar incidentes excepcionais de forma auditada. Bootstrap via Job/ApplicationRunner exclusivo, sem servidor web ou senha fixa; recuperação operacional separada e autorizada.

## Alternativas consideradas

- Coreografia puramente assíncrona: não fornece por si só confirmação imediata do bloqueio exigido e dificulta controle do estado da saga.
- 2PC ou framework de workflow externo: maior complexidade inicial; não necessário para as transições aprovadas.
- Compensação automática por desbloqueio: pode reabrir acesso inseguro; preferir recuperação para frente com estado seguro.

## Consequências e validação

- Rastreabilidade e recuperação de falhas parciais, à custa de estados intermediários, reservas e procedimentos operacionais.
- Testar falhas após cada commit, respostas perdidas, eventos antigos, concorrência, inativação pré-provisionamento e último gerente. Não confundir falta de gerente apto por incidente externo com autorização para desbloqueio indevido.
- Alteração sensível exige prova de reautenticação conforme contrato.

## Referências normativas

- [02-REQUISITOS.md RF-008,010,012,013,020](../02-REQUISITOS.md)
- [04-SEGURANCA.md §§10–11](../04-SEGURANCA.md)
- [05-CONTRATOS.md §§7–10](../05-CONTRATOS.md)
- [09-OPERACAO.md §12](../09-OPERACAO.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
