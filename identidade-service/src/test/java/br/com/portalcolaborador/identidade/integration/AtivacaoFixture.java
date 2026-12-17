package br.com.portalcolaborador.identidade.integration;

import java.util.*;
import br.com.portalcolaborador.identidade.IdentidadeServiceApplication;
import br.com.portalcolaborador.identidade.convite.AtivacaoContas;
import br.com.portalcolaborador.identidade.convite.Tokens;
import br.com.portalcolaborador.identidade.continuidade.GerentesAptos;
import br.com.portalcolaborador.identidade.autenticacao.CredenciaisInvalidasException;
import br.com.portalcolaborador.identidade.jwt.*;
import br.com.portalcolaborador.identidade.sessao.*;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.*;

/** Somente teste: duas inicializações sem web e serviços reais, sem endpoint de bypass. */
public final class AtivacaoFixture {
    private AtivacaoFixture() { }
    public static void main(String[] args) {
        char[] senha=System.getenv("PORTAL_TEST_PASSWORD").toCharArray();int resultado=0;String etapa="INICIALIZACAO";
        try {
            EmissaoSessao first;UUID pessoa;UUID conta;String email;
            try(var context=iniciar()) {
                etapa="ATIVACAO";context.getBean(AtivacaoContas.class).ativar(System.getenv("PORTAL_TEST_TOKEN"),senha);
                etapa="CONTA";String hash=context.getBean(Tokens.class).hash(System.getenv("PORTAL_TEST_TOKEN"));var jdbc=context.getBean(JdbcTemplate.class);
                var rows=jdbc.queryForMap("SELECT c.id,c.pessoa_id,c.email_corporativo FROM contas c JOIN tokens_ativacao t ON t.conta_id=c.id WHERE t.token_hash=?",hash);
                pessoa=(UUID)rows.get("pessoa_id");conta=(UUID)rows.get("id");email=(String)rows.get("email_corporativo");
                etapa="AUTENTICACAO";first=context.getBean(FluxoSessoes.class).autenticar(email,senha);etapa="JWT";verificarJwt(context,first,pessoa);
            }
            // Nova aplicação/contexto e novas conexões comprovam autoridade persistente, não memória do emissor.
            etapa="REINICIO";try(var context=iniciar()) {
                var fluxo=context.getBean(FluxoSessoes.class);fluxo.validar(pessoa,first.sessaoId());verificarJwt(context,first,pessoa);
                etapa="RENOVACAO";var successor=fluxo.renovar(first.refreshToken());verificarJwt(context,successor,pessoa);
                etapa="REUTILIZACAO";rejeitar(()->fluxo.renovar(first.refreshToken()));rejeitar(()->fluxo.renovar(successor.refreshToken()));rejeitar(()->fluxo.validar(pessoa,first.sessaoId()));
                etapa="REVOGACAO";var second=fluxo.autenticar(email,senha);fluxo.revogar(conta,second.sessaoId(),MotivoRevogacao.LOGOUT);rejeitar(()->fluxo.validar(pessoa,second.sessaoId()));
                etapa="REVOGACAO_GLOBAL";var third=fluxo.autenticar(email,senha);fluxo.revogarTodas(conta,MotivoRevogacao.LOGOUT_GLOBAL);rejeitar(()->fluxo.validar(pessoa,third.sessaoId()));
                if(System.getenv("PORTAL_TEST_COMUNICACAO_DIR")!=null){etapa="COMUNICACAO";comunicacao(context,pessoa,conta,email,senha);}
                if(context.getBean(GerentesAptos.class).quantidade()<1) {throw new IllegalStateException("GERENTE_INAPTO_TESTE");}
            }
            System.out.println("ATIVACAO_TESTE_CONCLUIDA");System.out.println("GERENTE_APTO_TESTE=true");System.out.println("AUTENTICACAO_SESSAO_REFRESH_TESTE=true");
        } catch(RuntimeException ex) {System.err.println("ATIVACAO_SESSAO_TESTE_FALHOU etapa="+etapa+" tipo="+ex.getClass().getSimpleName());resultado=2;}
        finally {Arrays.fill(senha,'\0');}
        if(resultado!=0) {System.exit(resultado);}
    }
    private static void comunicacao(ConfigurableApplicationContext context,UUID pessoa,UUID conta,String email,char[] senha) {
        try {
            var dir=java.nio.file.Path.of(System.getenv("PORTAL_TEST_COMUNICACAO_DIR"));var flow=context.getBean(FluxoSessoes.class);var session=flow.autenticar(email,senha);verificarJwt(context,session,pessoa);
            var clients=context.getBean(br.com.portalcolaborador.identidade.oauth2.ClientesServico.class);
            var client=org.springframework.security.oauth2.server.authorization.client.RegisteredClient.withId(UUID.randomUUID().toString()).clientId("colaborador-service").clientName("Cliente sintético distribuído")
                .clientSecret(context.getBean(org.springframework.security.crypto.password.PasswordEncoder.class).encode(System.getenv("IDENTIDADE_CLIENT_SECRET")))
                .clientAuthenticationMethod(org.springframework.security.oauth2.core.ClientAuthenticationMethod.CLIENT_SECRET_BASIC).authorizationGrantType(org.springframework.security.oauth2.core.AuthorizationGrantType.CLIENT_CREDENTIALS).scope("sessoes:validar").build();
            clients.save(client);clients.definirHabilitado(UUID.fromString(client.getId()),true);
            String jti=com.nimbusds.jwt.SignedJWT.parse(session.accessToken()).getJWTClaimsSet().getJWTID();
            java.nio.file.Files.writeString(dir.resolve("request.json"),"{\"pessoaId\":\""+pessoa+"\",\"sid\":\""+session.sessaoId()+"\",\"papel\":\"GERENTE\",\"jti\":\""+jti+"\"}");
            // Handoff efêmero do access token real, exclusivamente no diretório privado do harness.
            var arquivoJwt = dir.resolve("access.jwt");
            java.nio.file.Files.createFile(arquivoJwt, java.nio.file.attribute.PosixFilePermissions.asFileAttribute(
                    java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")));
            java.nio.file.Files.writeString(arquivoJwt, session.accessToken());
            sinal(dir,"ready");esperar(dir,"valid");flow.revogar(conta,session.sessaoId(),MotivoRevogacao.LOGOUT);sinal(dir,"revoked");
            esperar(dir,"invalid");clients.definirHabilitado(UUID.fromString(client.getId()),false);sinal(dir,"blocked");
            esperar(dir,"rejected");clients.definirHabilitado(UUID.fromString(client.getId()),true);sinal(dir,"enabled");
            esperar(dir,"reauthorized");sinal(dir,"outage-ready");esperar(dir,"recovered");rejeitar(()->flow.validar(pessoa,session.sessaoId()));
            System.out.println("COMUNICACAO_OAUTH2_TESTE=true");
        } catch(Exception failure){throw new IllegalStateException("COMUNICACAO_TESTE_FALHOU");}
    }
    private static void sinal(java.nio.file.Path dir,String name)throws java.io.IOException{java.nio.file.Files.writeString(dir.resolve(name),"ok");}
    private static void esperar(java.nio.file.Path dir,String name)throws Exception {
        long deadline=System.nanoTime()+java.time.Duration.ofSeconds(120).toNanos();
        try(var watch=java.nio.file.FileSystems.getDefault().newWatchService()){
            dir.register(watch,java.nio.file.StandardWatchEventKinds.ENTRY_CREATE);
            while(!java.nio.file.Files.exists(dir.resolve(name))){long remaining=deadline-System.nanoTime();if(remaining<=0){throw new IllegalStateException("PRAZO_COMUNICACAO_TESTE");}var key=watch.poll(remaining,java.util.concurrent.TimeUnit.NANOSECONDS);if(key!=null){key.pollEvents();key.reset();}}
        }
    }
    private static ConfigurableApplicationContext iniciar() {
        return new SpringApplicationBuilder(IdentidadeServiceApplication.class).web(WebApplicationType.NONE).profiles("test").run("--spring.kafka.listener.auto-startup=false");
    }
    private static void rejeitar(Runnable operation) {
        try {operation.run();}catch(CredenciaisInvalidasException esperado){return;}throw new IllegalStateException("REJEICAO_ESPERADA_TESTE");
    }
    private static void verificarJwt(ConfigurableApplicationContext context,EmissaoSessao result,UUID pessoa) {
        var source=new com.nimbusds.jose.jwk.source.ImmutableJWKSet<com.nimbusds.jose.proc.SecurityContext>(parse(context.getBean(ChavesAssinatura.class).jwks()));
        var decoder=NimbusJwtDecoder.withJwkSource(source).jwsAlgorithm(org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256).build();
        var policy=context.getBean(PoliticaTokens.class);decoder.setJwtValidator(new org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator<>(
            new JwtTimestampValidator(java.time.Duration.ofSeconds(30)),new JwtIssuerValidator(policy.emissor()),new JwtTypeValidator("at+jwt"),
            new JwtClaimValidator<List<String>>("aud",aud->List.of(policy.audiencia()).equals(aud))));var jwt=decoder.decode(result.accessToken());
        if(!pessoa.toString().equals(jwt.getSubject()) || !result.sessaoId().toString().equals(jwt.getClaimAsString("sid"))
            || !List.of(policy.audiencia()).equals(jwt.getAudience()) || !List.of("GERENTE").equals(jwt.getClaimAsStringList("roles"))) {throw new IllegalStateException("JWT_TESTE_INVALIDO");}
    }
    private static com.nimbusds.jose.jwk.JWKSet parse(Map<String,Object> map) {
        try{return com.nimbusds.jose.jwk.JWKSet.parse(map);}catch(java.text.ParseException invalid){throw new IllegalStateException("JWKS_TESTE_INVALIDO");}
    }
}
