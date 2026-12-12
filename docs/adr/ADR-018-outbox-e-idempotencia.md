# ADR-018 — Outbox e idempotência de comandos locais

**Status:** Aceita no Bloco 03 autorizado, implementação integrada aprovada em 9bfcab5.
**Data:** 2026-12-11
**Marco:** M02.04

## Contexto e decisão — Outbox

Contrato Kafka foi versionado antes do registro de eventos. Evento tipado contém
somente snapshot de identidade e metadados; payload é JSON serializado pelo Jackson
Boot e persistido como JSONB, sem compartilhar classes com outros serviços.
RegistroOutbox usa MANDATORY, nunca REQUIRES_NEW; integra a transação existente.
V3 garante UUID/eventId, UNIQUE pessoa/versão, consistência payload/metadados e
imutabilidade do payload via mapeamento e trigger; FK preserva referências.
Índice parcial atende pendências sem repetir índices de PK/UNIQUE. Somente estado
PENDENTE nesta etapa; campos/estados de publicação serão migrations aditivas M03.01.
Não há polling, claim, lease, scheduler, ACK ou descarte automático de pendentes.

## Alternativas e consequências

Publicação direta ou transação separada poderia perder eventos. JSONB normaliza
representação textual, mas preserva conteúdo original imutável para futura repetição.
Custos: tabela/índice, armazenamento durável e posterior monitoramento/retensão.
Testes devem validar serialização real, schema, constraints e rollback no CI.

## Aquisição atômica e canonicalização de idempotência

V4: UNIQUE ator/método/recurso/chave UUID. INSERT ON CONFLICT DO NOTHING e SELECT
FOR UPDATE em READ_COMMITTED; componente MANDATORY recusa outro isolamento.
JdbcTemplate e JPA usam o mesmo DataSource/transaction manager; teste compara PIDs
e os testes de rollback verificam atomicidade. Não recuperar violação de UNIQUE
em transação abortada. Se limpeza remover expirado entre conflito e leitura,
reaquisição limitada a duas tentativas; uma nova reserva não está expirada.

Entradas são somente os cinco Records permitidos, já normalizados. Hash SHA-256
sobre JSON UTF-8 com identificador estável do contrato de entrada (evita aliasing entre papéis), propriedades recursivamente ordenadas, null explícito de
versão esperada, versão de canonicalização 1, arrays preservados; datas/UUID/enums
seguem serialização Jackson gerenciada. É canonicalização deste contrato, não
implementação genérica de RFC 8785. Não aceitar Map/DTO arbitrário com tokens.
Mudanças futuras de normalização/serialização exigem compatibilidade durante a
janela de retenção ou versionamento explícito. Nunca usar concatenação/toString.

Resultado é snapshot durável, não reconstruído do cadastro atual. Reprodução
precede comparação nova de versão e mutação. Ator neste incremento é contexto
interno, não autenticação; futura API verifica autorização atual antes da consulta
idempotente e resolve edição própria/por ID ao mesmo recurso pessoas/<UUID>.

## Retenção, privacidade e limites

Configuração portal.idempotencia.retencao, padrão sete dias após conclusão,
mínimo configurável um dia. Limpeza explícita em lotes limitados (até 1000),
FOR UPDATE SKIP LOCKED, nunca remove PENDENTE ou resultado ainda não expirado.
Resultado de pessoa com Outbox pendente também fica protegido. Até haver publisher,
esses cadastros podem ser retidos além de sete dias; avaliar capacidade/LGPD
antes da publicação. Não há scheduler ou estados de saga antecipados.

Alternativa só em memória/Redis perderia atomicidade e durabilidade. Reserva
por insert com captura de UNIQUE abortaria a transação PostgreSQL. Custo escolhido:
armazenamento JSONB de resposta com dados pessoais, sujeito a acesso/retenção de
cadastros. Não guardar entrada, credenciais ou provas; hash e resposta não vão
para logs. Fora da retenção não há promessa de deduplicação. Testes reais no CI.

## Composição de aplicação

ComandosCadastrais delimita transação READ_COMMITTED: reserva idempotente primeiro,
núcleo de domínio existente depois, Outbox no cadastro de pessoa e conclusão do
resultado por último. Não duplica validações de negócio. A entidade persistida é
reconsultada no mesmo persistence context para gerar snapshot/evento versão 1.
Cadastro de setor e atualização não sensível não geram eventos; integração não
incrementa. Ordem de locks: chave idempotente → Pessoa quando atualizar → Setor
de destino quando necessário. Núcleos não adquirem chave idempotente depois de
locks de domínio; não chamar orquestração de dentro de uma mutação já bloqueada.
Qualquer exceção faz rollback integral, sem continuar transação falha.

Serviços de domínio continuam internos para composição/testes. A futura API deve
usar exclusivamente ComandosCadastrais para estes comandos e autorizar antes de
qualquer reprodução; não expor caminhos alternativos ao núcleo ou aceitar ator
arbitrário do corpo. Consulta de identidade, autenticação e conta seguem pendentes.

**Aprovação integrada M02.04:** 9bfcab5/run 48920754891 tentativa 2, 254 testes/gates conforme mentor. Publicação Kafka, autorização, agendamento de limpeza e logs PostgreSQL permanecem pendentes.
