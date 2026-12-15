package br.com.condofacil.chamado;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChamadoRepositorio extends JpaRepository<Chamado, Long> {

	List<Chamado> findAllByCondominioId(Long condominioId);

	List<Chamado> findAllByMoradorId(Long moradorId);

	@EntityGraph(attributePaths = { "morador", "prestador" })
	List<Chamado> findAllByCondominioIdAndMoradorIdOrderByCriadoEmDescIdDesc(Long condominioId, Long moradorId);

	@EntityGraph(attributePaths = { "morador", "prestador" })
	List<Chamado> findAllByCondominioIdOrderByCriadoEmDescIdDesc(Long condominioId);

	@EntityGraph(attributePaths = { "morador", "prestador" })
	List<Chamado> findAllByCondominioIdAndStatusOrderByCriadoEmDescIdDesc(Long condominioId, StatusDoChamado status);

	@EntityGraph(attributePaths = { "morador", "prestador" })
	List<Chamado> findAllByCondominioIdAndPrestadorIdOrderByCriadoEmDescIdDesc(Long condominioId, Long prestadorId);
	
	Optional<Chamado> findByIdAndCondominioId(Long id, Long condominioId);
}
