# ADR-021 — Estados independentes, proteção por pessoa e Inbox

**Status:** Aceita e validada no estado integrado `16032bc`, run `49150730669`, tentativa1 (evidência do mentor). O tratamento intermediário de falhas foi substituído pelo ADR-022 na M03.03, aprovado no estado integrado d7dcda0/run49183866657 conforme mentor.
**Data:** 2026-12-12
**Marco:** M03.02

## Decisão

Conta local UUID, pessoaId imutável/único e sem FK externa, e-mail único normalizado,
papel imutável, snapshot cadastral e ativação independentes. Toda conta nasce
PENDENTE_ATIVACAO; ATIVO recebido não concede acesso. Restrições CADASTRAL/SEGURANCA
são registros independentes por pessoa/fence, inclusive sem conta. Versão observada
do snapshot não é versão de transição de segurança efetivada nem @Version local.
Nenhum evento remove restrições, ativa conta ou implementa saga/sessão/credencial.

Âncora protecoes_pessoa é adquirida por INSERT ON CONFLICT DO NOTHING e SELECT FOR
UPDATE, na mesma transação READ_COMMITTED, antes de conta/Inbox/restrições. Isso
serializa pessoa inexistente sem advisory hash/colisão. Ordem global: âncora pessoa →
Inbox → conta; restrições também começam pela âncora. Future operações com várias
pessoas devem ordenar UUIDs antes dos locks; não implementadas agora. Erro de UNIQUE
não é capturado para continuar transação PostgreSQL abortada. Email é UNIQUE como
última garantia entre pessoas distintas, cujo conflito desfaz a transação inteira.

## Alternativas e consequências

Bloquear só conta inexistente não serializa; enum único de acesso perderia
independência de ativação e bloqueios. Âncora custa uma linha persistente por pessoa,
que não deve ser apagada removendo fences. Sem acesso a banco cadastral nem classes
Java compartilhadas. Regras de elegibilidade não substituem autorização futura.

## Inbox e equivalência

PK eventId e UNIQUE pessoa/versão; ON CONFLICT DO NOTHING seguido de leitura bloqueada
em READ_COMMITTED. Comparar eventId, pessoa, versão, tipo e SHA-256 dos campos conhecidos
normalizados por tipos (UUID/Instant/enums), ordem fixa e null explícito; versão de
canonicalização1. Campos adicionais compatíveis ignorados inclusive no hash; mudança
em campo conhecido diverge. EventId diferente para mesma pessoa/versão também diverge,
mesmo com snapshot igual. Hash inclui envelope e snapshot, sem armazenar payload pessoal.
Reserva e efeito de conta são a mesma transação; a linha só se torna visível ao commit.
Nenhuma limpeza agora; horizonte mínimo90dias e futuras limpezas preservam versões/fences.
Mudança de canonicalização exige estratégia compatível antes de migrar registros.

## Confirmação e operação intermediária

Descrição histórica da M03.02; tratamento de falhas substituído pelo [ADR-022](ADR-022-kafka-quarentena-e-recuperacao.md), preservadas atomicidade/Inbox/fences.

Listener não é transacional; chama serviço proxy com commit local antes de retornar.
AckMode.RECORD/autoCommitfalse confirmam somente após sucesso. CommonContainerStoppingErrorHandler
para consumo sem recuperar ficticiamente ou descartar registro; reinício após causa
corrigida reentrega. Pode bloquear o container inteiro até M03.03; não equivale a
retry/DLT/quarentena completos. Exceção lançada ao framework não inclui causa SQL ou
payload; métricas têm contadores sem labels pessoais. Observação W3C é nativa.

Schema único normativo, cópia física no segundo Docker context e comparação cmp
obrigatória em CI. Harness separado inicia aplicações em JVMs/bancos distintos,
com fixture test-only sem HTTP; somente classes do launcher e dependências são
usadas, evitando escanear outras fixtures. Nenhuma dependência produtiva cruzada.
O CI executa todos os gates; nenhuma aprovação é atribuída antes do runner.
