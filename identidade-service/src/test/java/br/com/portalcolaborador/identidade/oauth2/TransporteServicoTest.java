package br.com.portalcolaborador.identidade.oauth2;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class TransporteServicoTest {
 @Test void shouldRejectInsecureProductionEvenWithForgedForwardedHeader()throws Exception{
 var env=new MockEnvironment();env.setActiveProfiles("prod");var filter=new TransporteServico(env,true);
 var req=new MockHttpServletRequest("POST","/oauth2/token");req.addHeader("X-Forwarded-Proto","https");var res=new MockHttpServletResponse();var chain=mock(jakarta.servlet.FilterChain.class);
 filter.doFilter(req,res,chain);assertThat(res.getStatus()).isEqualTo(400);verifyNoInteractions(chain);
 }
 @Test void shouldAllowActualTlsAndExplicitTestTransport()throws Exception{
 for(String profile:new String[]{"prod","test"}){var env=new MockEnvironment();env.setActiveProfiles(profile);var req=new MockHttpServletRequest("POST","/oauth2/token");req.setSecure(profile.equals("prod"));req.setServletPath("/oauth2/token");req.addHeader("X-Portal-Service-Request","1");var res=new MockHttpServletResponse();var chain=mock(jakarta.servlet.FilterChain.class);new TransporteServico(env,true).doFilter(req,res,chain);verify(chain).doFilter(req,res);}
 }
 @Test void shouldRejectBrowserEvidenceAndAmbiguousOrMissingServiceMarker()throws Exception{
 for(String header:new String[]{"Origin","Referer","Sec-Fetch-Site","Sec-Fetch-Mode","Sec-Fetch-Dest"}){
 var req=new MockHttpServletRequest("POST","/oauth2/token");req.setServletPath("/oauth2/token");req.addHeader("X-Portal-Service-Request","1");req.addHeader(header,"null");var res=new MockHttpServletResponse();var chain=mock(jakarta.servlet.FilterChain.class);new TransporteServico(new MockEnvironment(),true).doFilter(req,res,chain);assertThat(res.getStatus()).isEqualTo(403);verifyNoInteractions(chain);
 }
 for(String[] values:new String[][]{{},{"0"},{"1","1"}}){var req=new MockHttpServletRequest("POST","/oauth2/token");req.setServletPath("/oauth2/token");for(String value:values){req.addHeader("X-Portal-Service-Request",value);}var res=new MockHttpServletResponse();var chain=mock(jakarta.servlet.FilterChain.class);new TransporteServico(new MockEnvironment(),true).doFilter(req,res,chain);assertThat(res.getStatus()).isEqualTo(403);verifyNoInteractions(chain);}
 }

}
