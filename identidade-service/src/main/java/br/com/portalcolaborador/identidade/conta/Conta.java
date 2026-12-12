package br.com.portalcolaborador.identidade.conta;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import jakarta.persistence.*;
@Entity
@Table(name="contas")
public class Conta {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="pessoa_id",nullable=false,updatable=false) private UUID pessoaId;
    @Column(name="email_corporativo",nullable=false,length=254) private String emailCorporativo;
    @Enumerated(EnumType.STRING) @Column(nullable=false,updatable=false,length=11) private Papel papel;
    @Enumerated(EnumType.STRING) @Column(name="situacao_cadastral",nullable=false,length=7) private SituacaoCadastral situacaoCadastral;
    @Enumerated(EnumType.STRING) @Column(name="estado_ativacao",nullable=false,length=20) private EstadoAtivacao estadoAtivacao=EstadoAtivacao.PENDENTE_ATIVACAO;
    @Column(name="versao_observada",nullable=false) private long versaoObservada;
    @Column(name="versao_seguranca_efetivada",nullable=false) private long versaoSegurancaEfetivada;
    @Version @Column(nullable=false) private Long versao;
    @Column(name="criado_em",nullable=false,updatable=false) private Instant criadoEm;
    @Column(name="alterado_em",nullable=false) private Instant alteradoEm;
    protected Conta() { }
    public Conta(UUID pessoaId,String email,Papel papel,SituacaoCadastral situacao,long versaoObservada) {
        this.pessoaId=java.util.Objects.requireNonNull(pessoaId);this.emailCorporativo=java.util.Objects.requireNonNull(email).trim().toLowerCase(Locale.ROOT);
        this.papel=java.util.Objects.requireNonNull(papel);this.situacaoCadastral=java.util.Objects.requireNonNull(situacao);
        if(versaoObservada<1) { throw new IllegalArgumentException("Versão observada inválida."); }this.versaoObservada=versaoObservada;
    }
    @PrePersist void criar() { criadoEm=Instant.now();alteradoEm=criadoEm; }
    @PreUpdate void alterar() { alteradoEm=Instant.now(); }
    public UUID getId() { return id; } public UUID getPessoaId() { return pessoaId; }
    public String getEmailCorporativo() { return emailCorporativo; } public Papel getPapel() { return papel; }
    public SituacaoCadastral getSituacaoCadastral() { return situacaoCadastral; }
    public EstadoAtivacao getEstadoAtivacao() { return estadoAtivacao; }
    public long getVersaoObservada() { return versaoObservada; } public long getVersaoSegurancaEfetivada() { return versaoSegurancaEfetivada; }
    public Long getVersao() { return versao; } public Instant getCriadoEm() { return criadoEm; } public Instant getAlteradoEm() { return alteradoEm; }
    /** Pré-condição de domínio, não concessão de acesso nem fluxo de ativação. */
    public boolean elegivelParaIniciarAtivacao(boolean possuiRestricoes) {
        return estadoAtivacao==EstadoAtivacao.PENDENTE_ATIVACAO && situacaoCadastral==SituacaoCadastral.ATIVO && !possuiRestricoes;
    }
}
