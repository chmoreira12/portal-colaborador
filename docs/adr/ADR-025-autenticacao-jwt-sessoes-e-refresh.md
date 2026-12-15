# ADR-025 — Autenticação, JWT, sessões persistentes e refresh tokens

**Status:** Aceita, implementada e aprovada remotamente em e8feff8/run49433447509/job152164173100:549 testes e gates aprovados, evidência do mentor. M04.01 CONCLUÍDA; exposição HTTP continua nos próximos marcos.
**Data:** 2026-12-14
**Marco:** M04.01

## Contexto e decisão

Spring Security AuthenticationManager/ProviderManager/DaoAuthenticationProvider validam credenciais com o encoder BCrypt existente. O resultado é um snapshot interno, sem hash, que exige revalidação antes de criar sessão. V12 identifica mudanças de credencial e V13 fornece revisão por sequência global para impedir reutilização após exclusão/reinserção; mutações futuras devem ser condicionais e preservar revisão. Não implementar rehash agora.

JOSE gerenciado pelo Spring Boot, NimbusJwtEncoder e chaves RSA de no mínimo2048bits em arquivo JWK protegido externo, sem geração automática ou fallback. Configuração define emissorHTTPS, audiência de usuário, kid ativo e prazos coerentes (inicialmente5min/7dias/30dias). Arquivo contém exatamente a chave privada ativa e chaves públicas de rotação; JWKS interno reconstrói somente parâmetros públicos. Inicialização verifica permissões, tamanho, algoritmoRS256, unicidade de kid e correspondência pública/privada. Novas réplicas carregam o mesmo material autorizado; rotação exige publicação antecipada da nova pública e manutenção da anterior pelo prazo dos tokens+tolerância. Comprometimento exige remoção de confiança e revogação, não só aguardar expiração.

Access JWT contém somente sub/iss/aud/iat/exp/jti/sid/roles, tipo de access token e assinaturaRS256/kid. Identidade e papel vêm do banco primário. JWT não substitui sessão: validação autoritativa posterior continua obrigatória em cada recurso protegido. Não há endpointJWKS, filtroHTTP, Resource Server ou Authorization Server nesta decisão implementada.

Refresh opaco256bits, Base64URL sem padding e SHA-256 persistido, finalidade separada da ativação. Histórico permanece pelo menos até a duração absoluta; não limpar nesta entrega. V11 fornece a fundação, migrations aditivas sustentam revisão da credencial por sessão e unicidade de refresh utilizável. Prazos deslizantes nunca ultrapassam o absoluto; redução de política exige revogar sessões anteriores quando necessário.

## Transações e concorrência

BCrypt fora de transação/locks. Criação: autenticar→âncora pessoa→conta/credencial→sessão→refresh→auditoria; comparar snapshot e elegibilidade sob locks, assinar localmente e retornar somente após commit. Nenhuma comunicação externa dentro da transação. Não adquirir organização após pessoa. Sessões não definem aptidão administrativa; a linha da organização só permanece nos fluxos que alteram essa aptidão, conforme ADR-024.

Refresh resolve apenas uma pista pelo hash, adquire pessoa→conta→credencial→sessão→token, relê tudo e calcula tempo após os locks. Consumo, sucessor, renovação, assinatura e auditoria são atômicos. Sem retry automático ou janela de tolerância. Token consumido de sessão ainda válida provoca revogação durável; transação devolve resultado rejeitado, e a fachada lança erro somente depois do commit. Não usar noRollbackFor generalizado. Timeout/resultado incerto exige novo login.

Revogação individual valida associação com conta; global serializa na mesma âncora e cria fence de versão da conta para invalidar snapshots anteriores. Preservar instante/motivo originais e não reativar sessões. Restrições e quarentena revogam sessões na própria transação, sem impedir contenção técnica do último gerente. Recuperação não restaura sessões revogadas. Validação no primário não usa cache positivo e diferencia indisponibilidade de rejeição.

## Auditoria, alternativas e limites

Auditoria transacional por IDs/códigos/UTC, sem senha, hash, JWT, refresh ou chaves. Rejeição de autenticação não exige e-mail persistido. Métricas de baixa cardinalidade não são autorização. Falha em persistir efeitos/auditoria impede emissão. Falha de assinatura reverte tudo.

Rejeitados JWT isolado sem sessão, tokens em claro, chaves transitórias automáticas, bibliotecaJWT paralela, cache positivo, transação durante BCrypt e exceção que reverta revogação por reuse. Consequências: custo do banco em decisões de segurança, necessidade de gestão externa de chaves e possibilidade de rejeitar refresh de resultado incerto. Endpoints, cookies/CSRF, autorizaçãoHTTP, OAuth2 interno, sagas e credenciais de serviço dependem dos próximos marcos. Entrega local só é liberada após suítes completas e harness; CI permanece obrigatório.


A V13 acrescenta auditoria de sessões, revisão imutável por sessão e índice único de refresh ainda não consumido/não revogado, preservando V1–V12. Sessões legadas sem revalidação são revogadas, nunca promovidas automaticamente. Métricas são emitidas após commit; falha no sink é diagnosticada por código fixo sem alterar o resultado de um commit já concluído. Rejeições operacionais são auditadas sem e-mail ou credenciais; indisponibilidade da auditoria não autoriza autenticação inválida. A validação integrada local aprovada e o CI pendente são registrados no progresso.
