package br.com.portalcolaborador.colaborador.pessoa.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

import br.com.portalcolaborador.colaborador.setor.entity.Setor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "pessoas")
public class Pessoa {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String nome;

    @NotBlank
    @Pattern(regexp = "[0-9]{11}")
    @Column(nullable = false, length = 11)
    private String cpf;

    @NotBlank
    @Size(max = 254)
    @Column(name = "email_corporativo", nullable = false, length = 254)
    private String emailCorporativo;

    @NotBlank
    @Pattern(regexp = "[A-Z0-9_-]{1,40}")
    @Column(nullable = false, length = 40)
    private String matricula;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String cargo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "setor_id")
    private Setor setor;

    @NotNull
    @Column(name = "data_admissao", nullable = false)
    private LocalDate dataAdmissao;

    @Pattern(regexp = "[+][1-9][0-9]{1,14}")
    @Column(length = 16)
    private String telefone;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 7)
    private SituacaoPessoa situacao;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 11)
    private PapelPessoa papel;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Version
    @Column(nullable = false)
    private Long versao;

    @Column(name = "versao_integracao", nullable = false)
    private Long versaoIntegracao = 1L;

    protected Pessoa() {
    }

    public Pessoa(String nome, String cpf, String emailCorporativo, String matricula, String cargo,
            Setor setor, LocalDate dataAdmissao, String telefone, SituacaoPessoa situacao, PapelPessoa papel) {
        setNome(nome);
        setCpf(cpf);
        setEmailCorporativo(emailCorporativo);
        setMatricula(matricula);
        setCargo(cargo);
        setSetor(setor);
        setDataAdmissao(dataAdmissao);
        setTelefone(telefone);
        setSituacao(situacao);
        this.papel = papel;
    }

    @PrePersist
    private void registrarCriacao() {
        criadoEm = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome == null ? null : nome.trim();
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf == null ? null : cpf.trim().replace(".", "").replace("-", "");
    }

    public String getEmailCorporativo() {
        return emailCorporativo;
    }

    public void setEmailCorporativo(String emailCorporativo) {
        this.emailCorporativo = emailCorporativo == null ? null : emailCorporativo.trim().toLowerCase(Locale.ROOT);
    }

    public String getMatricula() {
        return matricula;
    }

    public void setMatricula(String matricula) {
        this.matricula = matricula == null ? null : matricula.trim().toUpperCase(Locale.ROOT);
    }

    public String getCargo() {
        return cargo;
    }

    public void setCargo(String cargo) {
        this.cargo = cargo == null ? null : cargo.trim();
    }

    public Setor getSetor() {
        return setor;
    }

    public void setSetor(Setor setor) {
        this.setor = setor;
    }

    public LocalDate getDataAdmissao() {
        return dataAdmissao;
    }

    public void setDataAdmissao(LocalDate dataAdmissao) {
        this.dataAdmissao = dataAdmissao;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public SituacaoPessoa getSituacao() {
        return situacao;
    }

    public void setSituacao(SituacaoPessoa situacao) {
        this.situacao = situacao;
    }

    public PapelPessoa getPapel() {
        return papel;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public Long getVersao() {
        return versao;
    }

    public Long getVersaoIntegracao() {
        return versaoIntegracao;
    }
}
