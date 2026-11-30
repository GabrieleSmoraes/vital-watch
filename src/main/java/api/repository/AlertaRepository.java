package api.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import api.model.Alerta;

// CAMADA: Repository
// RESPONSABILIDADE: ler e gravar alertas na tabela alertas.
// SITUAÇÃO: implementada.
public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    boolean existsByMedicaoId(Long medicaoId);

    long countByMedicaoIdosoIdAndDataHoraEncerramentoIsNull(Long idosoId);

    // Filtro que não vier (null) não restringe nada.
    @Query("""
            SELECT a FROM Alerta a
            WHERE (:idosoId IS NULL OR a.medicao.idoso.id = :idosoId)
              AND (:tipo IS NULL OR a.tipo = :tipo)
              AND (:encerrado IS NULL
                   OR (:encerrado = TRUE AND a.dataHoraEncerramento IS NOT NULL)
                   OR (:encerrado = FALSE AND a.dataHoraEncerramento IS NULL))
            """)
    Page<Alerta> buscar(Long idosoId, String tipo, Boolean encerrado, Pageable pageable);
}
