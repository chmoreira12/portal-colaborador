# ADR-022 — Retry, quarentena durável, DLT e recuperação

**Status:** Aceita, implementada e validada no estado integrado d7dcda0/run49183866657, tentativa1 SUCCESS, conforme mentor.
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
Partição só pode ser retomada com validação do registro original e reinício controlado da aplicação consumidora, sem avançar offsets, purgar tópicos ou apagar material.

Retry topics foram rejeitados pelo risco de ultrapassagem; DLT padrão com payload e
headers foi rejeitada por privacidade; estado só em memória/Redis não sobrevive a
reinícios. PostgreSQL/Kafka não têm transação distribuída; confirmações e reentregas
são idempotentes e deliberadamente at-least-once. O custo é armazenamento protegido,
operação de recuperação restrita e retenção potencialmente longa de incidentes.

## Detalhes verificados durante a implementação

FluxoCadastroKafka usa TransactionTemplate nativo por entrega, timeout10s e
READ_COMMITTED; ProvisionamentoContas continua REQUIRED e participa da mesma transação.
Classificação segura é capturada dentro do callback antes do rollback. Perda real
de conexão demonstrou que um rollback JPA também pode falhar e substituir a exceção
original por SQLException sem SQLSTATE; nessa janela mantém-se somente tipo/código
seguros, sem transportar causa. Falha de commit sem classificação conhecida permanece
conservadora. Não continuar numa transação abortada: o callback termina e a próxima
entrega abre outra. TransactionSystemException.getOriginalException é considerado
quando disponível. Tipos sanitizados distintos para transitória/permanente permitem
interromper imediatamente o retry quando a natureza da falha muda.

Timeout de rede pgJDBC10s, conexão3s e cancelamento3s (configuráveis externamente),
DLT delivery15s/get20s e max.poll.interval180s dão margem ao processamento individual,
quatro tentativas e persistência. Reavaliar com carga/infraestrutura produtivas.
Recuperação de DLT indisponível tem backoff nativo5s, sem loop agressivo. Se o banco
impedir verificar/persistir isolamento, pausar conservadoramente e recuperar sob
procedimento operacional; não há confirmação de offset ou promessa de disponibilidade
nesse estado. Após liberação de partição, reiniciar a aplicação consumidora de modo
controlado; não avançar offset para eliminar o registro problemático.

V5 preserva histórico de cada incidente de partição (backfill do estado anterior).
Nova suspensão após liberação começa no novo offset; somente uma suspensão ainda
ativa usa o menor offset bloqueado. Auditoria é append-only pela aplicação em V4;
reserva/resultados idempotentes e histórico de tentativas são distintos. Ordem de
recuperação: âncora pessoa → operação/auditoria → quarentena/ocorrências → Inbox/Conta.
Somente o estado RECUPERANDO na transação que detém a âncora autoriza aplicar o
material original; concorrentes normais aguardam o mesmo lock. Lotes100 e transação30s
limitam recursos; PARCIAL mantém quarentena e exige próxima operação autorizada.

## Observabilidade e retomada segura

Counters de falhas/classificação, retries agendados, confirmações/falhas DLT e resultados
de chamadas de recuperação; gauges PostgreSQL de quarentenas/pendências/partições e
idades. Sem IDs ou dados pessoais em labels. Alertas por código limitados a30s por
instância. Medição indisponível retorna NaN e diagnóstico seguro, nunca SQL/causas.
Contadores são operacionais (incluem reentregas/repetições); auditoria durável é a
referência das operações únicas. Retry agendado mede decisão de repetir, não promessa
de execução após desligamento.

A recuperação de partição revalida também identidade/hash do registro persistido e
presença do material necessário, além do schema e da chave. Material inseguro mantém
suspensão, mesmo se o schema de leitura tolerar campos adicionais. Rejeições guardam
código estável em resultado/auditoria e não refletem argumentos ou mensagens internas.
JSON duplicado ou conteúdo posterior ao objeto são rejeitados nos leitores estritos.
Após liberação durável, reiniciar controladamente a aplicação consumidora: um rebalance
sozinho não garante remover solicitações locais de pausa da instância anterior.
Nenhum reset/avanço arbitrário de offset é permitido.
