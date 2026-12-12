# Cadastro de pessoa v1

Draft 2020-12. O schema de leitura aceita campos opcionais adicionais para evolução
compatível; o perfil producer aplica unevaluatedProperties=false no envelope e data.
O produtor só emite papel/e-mail/situação, nunca outros dados pessoais ou segredos.
Novos campos de emissão exigem revisão explícita do perfil; não mudar significado
ou obrigatoriedade existentes. Outros eventTypes não foram implementados.

UUID/date-time/email são assertivos nos testes via formatAssertionsEnabled(true).
occurredAt é UTC canônico com Z, conforme serialização Instant. Exemplos fictícios.
NetworkNT json-schema-validator 3.0.9 é dependência de teste Apache 2.0, Java 17+,
Jackson 3.1.8 no POM oficial, alinhado ao BOM Boot 4.1.3 consultado localmente.
Não houve resolução/compilação local; validação real será no CI.
Fontes: https://github.com/networknt/json-schema-validator/releases/tag/3.0.9,
https://github.com/networknt/json-schema-validator/blob/3.0.9/pom.xml e README oficial.
