# ADR-021 — Estados independentes, proteção por pessoa e Inbox

**Status:** Aceita no Bloco06; implementação aguardando CI.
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
