# ADR-016 — Versão cadastral e bloqueio de escrita de setores

**Status:** Aceita; domínio de setores aprovado de forma integrada em f26581f/run 48847502838 conforme mentor. Aplicação funcional do protocolo a pessoas pertence à M02.03.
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

### Protocolo de situação e futura associação de pessoas

SetorService.alterarSituacao usa a mesma consulta bloqueante e pré-condição de
versão da atualização, alterando somente situação. Inativação é permitida com
pessoas vinculadas e não remove vínculos. Reativação é permitida. Estado igual
retorna sem flush explícito ou incremento forçado, mas exige versão válida.

Na M02.03, criação ou transferência de pessoa deverá adquirir o mesmo bloqueio
de escrita da linha do **setor de destino**, verificar ATIVO sob o bloqueio e
mantê-lo até o commit da associação. Vínculo confirmado antes da inativação é
preservado; tentativa posterior encontra INATIVO e deve ser rejeitada. Uma leitura
sem bloqueio seguida de insert não cumpre o protocolo. PessoaService e seu fluxo
funcional ainda não existem; este registro é uma obrigação da etapa futura.

**Evidência integrada M02.03:** 30685ef/run 48912978570 aprovado conforme mentor, 226 testes/gates. Protocolo de bloqueio aplicado e testado no PessoaService; não implica aceite público ou de identidade. Logs do PostgreSQL permanecem pendência antes da publicação.
