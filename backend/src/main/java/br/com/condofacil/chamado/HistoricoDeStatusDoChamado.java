package br.com.condofacil.chamado;

import java.time.Instant;

import br.com.condofacil.usuario.Usuario;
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


@Entity
@Table(name = "historico_de_status_do_chamado")
public class HistoricoDeStatusDoChamado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Chamado que mudou de status.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "chamado_id", nullable = false)
    private Chamado chamado;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_anterior", nullable = false, length = 30, updatable = false)
    private StatusDoChamado statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_novo", nullable = false, length = 30, updatable = false)
    private StatusDoChamado statusNovo;

    // Usuário que fez a mudança (síndico, prestador ou morador)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alterado_por_id", nullable = false, updatable = false)
    private Usuario alteradoPor;

    @Column(name = "alterado_em", nullable = false, updatable = false)
    private Instant alteradoEm;

    //Construtor vazio exigido pelo JPA 
    protected HistoricoDeStatusDoChamado() {
    }

    public HistoricoDeStatusDoChamado(Chamado chamado, StatusDoChamado statusAnterior,
                                      StatusDoChamado statusNovo, Usuario alteradoPor) {
        this.chamado = chamado;
        this.statusAnterior = statusAnterior;
        this.statusNovo = statusNovo;
        this.alteradoPor = alteradoPor;
    }

    
    @PrePersist
    void definirMomentoDaMudanca() {
        this.alteradoEm = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Chamado getChamado() {
        return chamado;
    }

    public StatusDoChamado getStatusAnterior() {
        return statusAnterior;
    }

    public StatusDoChamado getStatusNovo() {
        return statusNovo;
    }

    public Usuario getAlteradoPor() {
        return alteradoPor;
    }

    public Instant getAlteradoEm() {
        return alteradoEm;
    }
}