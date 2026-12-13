# ADR-022 — Retry, quarentena durável, DLT e recuperação

**Status:** Aceita para implementação no Bloco07; validação integrada pendente.
**Data:** 2026-12-13
**Marco:** M03.03

## Contexto e decisão

O ADR-021 entregou atomicidade Conta/Inbox e parada intermediária do consumidor.
Substituir essa parada por DefaultErrorHandler com classificação sanitizada: falhas
transitórias identificadas por tipos/SQLSTATE, tentativa inicial +3 retries (1/2/4s,
teto5s); permanentes seguem diretamente para recuperação durável. Desconhecidas não
são descartadas: isolamento conservador. Nenhuma causa SQL/payload passa ao logging
Kafka. Cada chamada ao proxy transacional constitui nova transação READ_COMMITTED.

Quarentena PostgreSQL por pessoa e ocorrência imutável por tópico/partição/offset.
A mesma âncora protecoes_pessoa serializa consumo, abertura de quarentena, retenção
e recuperação: âncora → quarentena/ocorrências → Inbox → Conta. Não remover restrições
ou fences independentes. Quarentena também impede elegibilidade de ativação.

Persistir e confirmar quarentena antes da DLT; enviar novo ProducerRecord com somente
metadados allowlisted, nunca payload/headers originais. Esperar ACK fora da transação,
confirmar estado DLT em nova transação, só então liberar offset. Falha entre ACK e
confirmação permite duplicata DLT com mesmo identificador durável. Sem exactly-once.
Eventos seguintes do agregado são retidos transacionalmente sem efeitos; outros
agregados podem prosseguir. Chave ambígua/ilegível suspende partição persistentemente;
seek/pause nativos e guarda durável impedem ultrapassagem após redistribuição/reinício.
Falha de infraestrutura que impeça esse isolamento mantém comportamento fail-closed.

## Material, segurança e retenção

Somente material de envelope conhecido, tamanho máximo64KiB, sem headers ou campos
arbitrários, pode ser guardado para recuperação. Payload original é imutável e acessível
somente ao serviço/operadores autorizados no banco de identidade; PUBLIC sem privilégios.
Material inseguro/incompleto não libera offset: registro/alerta sanitizado e suspensão.
Não há descarte automático de pendências, Inbox ou fences. Inbox mínimo90dias;
material pessoal pendente permanece até reconciliação e revisão de retenção autorizada.
Resultados resolvidos e auditoria devem ser revisados antes da publicação (referência
operacional180dias para auditoria), sem limpeza automática neste incremento. Criptografia,
controle de acesso operacional e proteção dos logs PostgreSQL/backup são requisitos
produtivos de infraestrutura, não garantias já implementadas pelo código local.

## Recuperação e alternativas

Recuperação interna, profile exclusivo sem web e listener parado, executada apenas sob
autorização externa IAM/OS; responsável informado é metadado de auditoria, não prova
de autenticação. Operação UUID, motivo controlado e resultado sanitizado persistidos.
Sob o lock do agregado, revalidar e aplicar material original em ordem, pela mesma
transação/Inbox. Repetição/interrupção não repete efeitos nem remove fences; liberar
quarentena somente após reconciliação de todas pendências. V1 não resolve conflito de
identidade/papel/versão por edição de payload ou novo eventId: rejeitar e preservar.
Partição só pode ser retomada com validação do registro original e reinício/rebalance
controlado, sem avançar offsets, purgar tópicos ou apagar material.

Retry topics foram rejeitados pelo risco de ultrapassagem; DLT padrão com payload e
headers foi rejeitada por privacidade; estado só em memória/Redis não sobrevive a
reinícios. PostgreSQL/Kafka não têm transação distribuída; confirmações e reentregas
são idempotentes e deliberadamente at-least-once. O custo é armazenamento protegido,
operação de recuperação restrita e retenção potencialmente longa de incidentes.
