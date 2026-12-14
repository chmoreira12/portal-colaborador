# ADR-024 — Bootstrap seguro e guarda de continuidade administrativa

**Status:** Aceita, implementada e validada localmente no Bloco09 (488 testes no estado integrado); aprovação do GitHub Actions pendente.
**Data:** 2026-12-14
**Marco:** M03.05

## Decisão

Bootstrap cadastral é uma operação externa autorizada, por ApplicationRunner/profile exclusivo e sem servidor web, com controle antes de refresh. Configuração pessoal somente em arquivo protegido montado para leitura, sem senha/papel/situação arbitrários. Operador declarado é auditoria, não autenticação; IAM/RBAC/OS são controles externos e Kubernetes produtivo permanece futuro.

Linha única inicializada por migration permite SELECT FOR UPDATE antes de existir gerente. Operação guarda UUIDs, instante, operador e HMAC-SHA256 de entrada canônica, com chave externa/versionada distinta dos convites. Não duplicar cadastro nem presumir anonimização por hash simples de CPF. Reexecução depende da mesma identidade/configuração normalizada/chave e devolve IDs originais, mesmo após retençãoOutbox/idempotência. Sem reset/reabertura ou adoção automática de gerente existente.

Cadastro e Outbox usam composição comum, sem ator fictício ou Idempotency-KeyHTTP de7dias. Bootstrap, auditoria e efeitos cadastrais pertencem à mesma transaçãoREAD_COMMITTED. CadastrosGERENTE do domínio também adquirem a linha, mas não exigem inicialização para testes/uso interno legítimo. Autorização da futura entrada administrativa continuaM04.

Identidade é autoridade de gerente apto: GERENTE/ATIVA/cadastroATIVO/credencial persistida e sem restrições/quarentena não resolvida. Não exigir sessão ou igualdade artificial entre versões de integração/fences. Guarda controlada: organização → pessoa → estado/restrições → auditoria, numa transação. Ativação adquire organização após BCrypt (fora de transação). Recuperação que remove quarentena segue mesma ordem. Fluxos de criação pendente, preparação de SMTP e contenções técnicas usam pessoa, nunca adquirem organização depois dela.

Contenção técnica/quarentena não pode ser impedida para preservar quantidade; incidente pode deixar zero aptos e exige recuperação excepcional, não novo bootstrap. Nenhuma API pública de bypass, saga completa, sessão ou login neste incremento.

## Alternativas e consequências

Rejeitados COUNT isolado, trava em memória, senha padrão, endpointBootstrap, elevação de pessoa existente, bootstrap automático e registro com FK impeditiva da retençãoOutbox. ChaveHMAC deve ser preservada para replay perpétuo; perda/rotação incompatível impede replay, sem autorizar outro gerente. Contagem observacional/métrica não é autorização transacional. Infraestrutura produtiva e recuperação administrativa excepcional permanecem pendentes.

## Evidências e limites operacionais

V6 eV10 preservam dados anteriores em testes isolados. Bootstrap concorrente produz somente um gerente/evento; replay sobrevive à retençãoOutbox. ApplicationRunner real fecha processo sem servidor, saída0 em sucesso/replay e não zero em rejeição. Duas restrições administrativas concorrentes preservam um apto; ativação/restrição sem deadlock nos cenários testados. Harness executa a jornada completa até gerente apto, sem sessão/login. Relatórios locais e falhas corrigidas no progresso, itens124–134 do roteiro. Compose foi validado estaticamente, sem Docker Build/execuçãoComposeE2E. Autorização externa produtiva, sagasM07, recuperação excepcional, IAM/RBAC/secrets/Kubernetes e proteção dos logsPostgreSQL permanecem pendentes.
