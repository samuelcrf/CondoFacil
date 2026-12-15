package br.com.condofacil.chamado;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoricoDeStatusDoChamadoRepositorio extends JpaRepository<HistoricoDeStatusDoChamado, Long> {


    @EntityGraph(attributePaths = {"alteradoPor"})
    List<HistoricoDeStatusDoChamado> findAllByChamadoIdOrderByAlteradoEmAscIdAsc(Long chamadoId);
}
