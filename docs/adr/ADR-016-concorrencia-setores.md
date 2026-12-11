# ADR-016 — Versão cadastral e bloqueio de escrita de setores

**Status:** Aceita por decisão do mentor; implementação aguardando CI.
**Data:** 2026-12-11
**Marco:** M02.02

## Contexto

Atualizações e alterações de situação precisam comparar a versão recebida com
um estado estável e preservar a futura regra de associação somente a setor ativo.
A constraint UNIQUE continua sendo a garantia definitiva da sigla entre setores.

## Decisão

Manter `@Version` e adquirir `PESSIMISTIC_WRITE` por JPQL parametrizado somente
na consulta `SetorRepository.findByIdForUpdate`, dentro da transação de mutação.
Comparar a versão esperada antes de qualquer alteração, inclusive em operações
sem mudança. A versão não negativa é obrigatória; divergência gera
`VersaoDesatualizadaException`, futura associação HTTP 412/VERSAO_DESATUALIZADA.
Consultas comuns permanecem sem bloqueio pessimista.

A entidade gerenciada é atualizada via MapStruct e Dirty Checking, sem save
redundante. Flush anterior ao mapeamento devolve a versão efetiva. Atribuir os
mesmos valores não força incremento. Apenas a constraint uk_setores_sigla com
SQLSTATE 23505 é traduzida em sigla duplicada; conflitos otimistas reconhecidos
pelo Spring são traduzidos em versão desatualizada. Falhas encerram a transação
com rollback, sem recuperação dentro dela.

## Alternativas e consequências

Somente otimista detectaria disputa no flush, mas não estabelece o protocolo de
serialização com futuras associações. O bloqueio escolhido dura até commit ou
rollback e adiciona espera/contenção; manter transações curtas e monitorar locks,
sem introduzir configuração de timeout produtivo neste incremento. `@Version`
continua verificando a pré-condição do cliente e protegendo outros escritores JPA.
Não usar bloqueios nas listagens nem incremento forçado para operações sem efeito.
Testes PostgreSQL escritos devem ser executados pelo CI; revisão local é estática.
