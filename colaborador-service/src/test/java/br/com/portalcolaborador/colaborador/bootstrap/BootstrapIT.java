package br.com.portalcolaborador.colaborador.bootstrap;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;
@SpringBootTest @ActiveProfiles("test") @Testcontainers
class BootstrapIT {
    @Container @ServiceConnection static final PostgreSQLContainer postgres=new PostgreSQLContainer("postgres:18.7").withDatabaseName("colaborador_db").withUsername("colaborador_user").withPassword(java.util.UUID.randomUUID().toString());
    @Autowired JdbcTemplate jdbc;@Autowired ControleBootstrap controle;@Autowired PlatformTransactionManager transactions;
    @Test void shouldSeedOneUninitializedControlAndLockOnlyInsideTransaction() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM controle_bootstrap",Long.class)).isEqualTo(1);
        String estado=new TransactionTemplate(transactions).execute(status->controle.bloquear().estado());
        assertThat(estado).isEqualTo("NAO_INICIALIZADO");
        assertThatThrownBy(()->controle.bloquear()).isInstanceOf(org.springframework.transaction.IllegalTransactionStateException.class);
        assertThatThrownBy(()->jdbc.update("INSERT INTO controle_bootstrap(id,estado) VALUES (2,'NAO_INICIALIZADO')")).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
}
