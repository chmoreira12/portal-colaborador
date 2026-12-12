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

## Dados sintéticos e compatibilidade de e-mail

Usar endereços @empresa.example.com nos exemplos/fixtures e na allowlist de teste.
example.com é reservado pela IANA para documentação, inclusive seus subdomínios:
https://www.iana.org/help/example-domains e https://www.rfc-editor.org/rfc/rfc6761#section-6.5.
Não configurar esse domínio como default corporativo em runtime.

O run 48918955911/2 reportado pelo mentor rejeitou @empresa.example no NetworkNT
3.0.9, embora esse TLD reservado fosse aceito pelas fixtures cadastrais @Email
anteriormente aprovadas. Isso é divergência observada entre implementações,
não demonstra que a RFC 5321 proíba .example. @Email/allowlist cadastral e format:
email do schema não são validadores automaticamente equivalentes; não inferir
entregabilidade ou propriedade do endereço. A compatibilidade do domínio real
permitido precisa ser verificada antes de publicação. Esta correção não muda
validação de produção nem resolve todas as possíveis diferenças entre validadores.

O teste verifica o exemplo na Bean Validation e no schema; cada mutação negativa
parte de baseline validado e confere a keyword esperada. E-mail malformado com
pontos consecutivos passa pelo pattern simples e deve falhar em format: email.
A propriedade extra deve falhar somente em unevaluatedProperties, enquanto o
consumidor aceita campos opcionais adicionais. Erros derivados de fechamento
não são usados como evidência isolada de falha de formato. UUID/date-time/email
seguem assertivos, sem alterar dependências ou schemas. Execução da correção
aguarda CI; nenhum teste local foi executado.
