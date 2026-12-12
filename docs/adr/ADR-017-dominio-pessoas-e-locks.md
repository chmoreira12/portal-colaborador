# ADR-017 — Núcleo interno de pessoas e ordem de locks

**Status:** Aceita dentro do Bloco 02 autorizado; implementação integrada aprovada em 30685ef/run 48912978570 conforme mentor.
**Data:** 2026-12-11
**Marco:** M02.03

## Contexto e decisão

Cadastros definem papel no servidor e validam entrada semanticamente; invariantes
de armazenamento e migrations permanecem. DTOs internos não sensíveis não são o
contrato HTTP completo e não permitem CPF, matrícula, e-mail ou situação editáveis.
Nenhum cadastro público, conta provisionada, saga ou Outbox é entregue aqui.

Para atualização, adquirir PESSIMISTIC_WRITE de uma única Pessoa (ID e papel),
comparar versão esperada antes de qualquer mudança e preservar @Version. Isso
protege inclusive no-op: um concorrente aguarda e verifica a versão após commit.
Se setor mudar para não nulo, adquirir então o lock da única linha de Setor de
destino, verificar ATIVO e manter até commit. Não bloquear origem nem consultar
atividade se o ID do setor não mudar, preservando vínculos históricos inativos.
Gerente pode remover vínculo; colaborador mantém setor obrigatório pelo DTO.

Ordem global neste núcleo: Pessoa antes de Setor de destino; cadastro só bloqueia
Setor; SetorService não bloqueia Pessoa. Não há duas linhas de setor adquiridas
pela aplicação numa operação, nem iteração por vários cadastros. Não introduzir
fluxos que adquiram Pessoa depois de Setor; operações em lote futuras precisarão
revisar a ordem antes da implementação. Manter transações curtas, sem chamadas
remotas. Locks internos necessários às constraints/FKs continuam a cargo do banco.

## Alternativas e consequências

Somente @Version detectaria alterações no flush, mas no-op não produz UPDATE e
não garante uma comparação estável. A trava serializa mutações por pessoa, com
contenção deliberada e sem bloquear consultas comuns. Dirty Checking, allowlist
MapStruct e flush retornam metadados efetivos sem save redundante ou incremento
forçado. Falhas fazem rollback, sem reaproveitar transações inválidas.

A configuração corporativa vazia rejeita cadastro, com comparação de domínio
completo. Validações semânticas não são impostas às fixtures de armazenamento.
Logs devem conter códigos estáveis, nunca valores pessoais ou mensagens SQL.
Referências: ADR-014/015/016, contratos §4.2 e requisitos RF-005–RF-012.

**Evidência integrada M02.03:** 30685ef/run 48912978570 aprovado conforme mentor, 226 testes/gates. Protocolo de bloqueio aplicado e testado no PessoaService; não implica aceite público ou de identidade. Logs do PostgreSQL permanecem pendência antes da publicação.
