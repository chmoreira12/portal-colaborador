package br.com.portalcolaborador.identidade.oauth2;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class TransporteServicoTest {
 @Test void shouldRejectInsecureProductionEvenWithForgedForwardedHeader()throws Exception{
 var env=new MockEnvironment();env.setActiveProfiles("prod");var filter=new TransporteServico(env);
 var req=new MockHttpServletRequest("POST","/oauth2/token");req.addHeader("X-Forwarded-Proto","https");var res=new MockHttpServletResponse();var chain=mock(jakarta.servlet.FilterChain.class);
 filter.doFilter(req,res,chain);assertThat(res.getStatus()).isEqualTo(400);verifyNoInteractions(chain);
 }
 @Test void shouldAllowActualTlsAndExplicitTestTransport()throws Exception{
 for(String profile:new String[]{"prod","test"}){var env=new MockEnvironment();env.setActiveProfiles(profile);var req=new MockHttpServletRequest("POST","/oauth2/token");req.setSecure(profile.equals("prod"));var res=new MockHttpServletResponse();var chain=mock(jakarta.servlet.FilterChain.class);new TransporteServico(env).doFilter(req,res,chain);verify(chain).doFilter(req,res);}
 }
}
