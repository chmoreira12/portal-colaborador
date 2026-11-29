# ADR-011 — Observabilidade distribuída e diagnóstico

**Status:** Aceita (decisão planejada; implementação e validação pendentes).  
**Data do registro:** 2026-11-28  
**Marco(s):** M01–M02, M09

## Contexto

Operações HTTP, Kafka, Outbox, sagas e sessões exigem diagnóstico entre processos, não apenas logs de console.

## Decisão

- Spring Boot Actuator, Micrometer, Prometheus, Grafana, Loki, OpenTelemetry e Tempo; propagação W3C Trace Context em HTTP/Kafka e correlação de logs. CloudWatch/CloudTrail complementam sinais AWS.
- Métricas de latência, tráfego, erros, saturação, DB/Hikari, Kafka lag, Outbox/DLT, saga, Redis, segurança e e-mail. Health checks liveness/readiness/startup distintos, sem reinícios em cascata por dependência externa.
- Logs estruturados UTC, métricas de baixa cardinalidade, sem segredos ou dados pessoais desnecessários; endpoints e dashboards restritos. Auditoria de segurança persistente separada dos logs.

## Alternativas consideradas

- Apenas logs locais: investigação difícil em múltiplas réplicas e integrações.
- Plataforma proprietária única de APM: opção válida; stack definida favorece prática de padrões abertos e reprodução local.
- Métricas com IDs pessoais em labels: risco de privacidade e alta cardinalidade.

## Consequências e validação

- Melhor diagnóstico e evidência operacional; consumo de recursos, armazenamento, retenção e custo precisam ser medidos. Alertas e objetivos iniciais não equivalem a SLA.
- Validar métricas, tracing, sinais de falha e proteção de dados; ajustar sampling e retenção conforme operação.

## Referências normativas

- [03-ARQUITETURA.md §12](../03-ARQUITETURA.md)
- [04-SEGURANCA.md §14](../04-SEGURANCA.md)
- [06-TESTES.md §11](../06-TESTES.md)
- [09-OPERACAO.md §10](../09-OPERACAO.md)

Este ADR consolida decisões vigentes. Alternativas são registradas retrospectivamente para explicitar trade-offs; não indicam avaliações empíricas já realizadas. Parâmetros e contratos completos permanecem nos documentos normativos.
