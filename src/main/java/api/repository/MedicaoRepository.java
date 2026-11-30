package api.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import api.model.Medicao;

// CAMADA: Repository
// RESPONSABILIDADE: ler e gravar medições na tabela medicoes.
// SITUAÇÃO: implementada.
public interface MedicaoRepository extends JpaRepository<Medicao, Long> {

    boolean existsByIdosoIdAndDataHoraMedicao(Long idosoId, LocalDateTime dataHoraMedicao);

    boolean existsByIdosoIdAndDataHoraMedicaoAndIdNot(Long idosoId, LocalDateTime dataHoraMedicao, Long id);

    Optional<Medicao> findFirstByIdosoIdOrderByDataHoraMedicaoDesc(Long idosoId);

    // Filtro que não vier (null) não restringe nada. O CAST é porque o PostgreSQL
    // não descobre sozinho o tipo de uma data que chega null.
    @Query("""
            SELECT m FROM Medicao m
            WHERE (:idosoId IS NULL OR m.idoso.id = :idosoId)
              AND (CAST(:de AS LocalDateTime) IS NULL OR m.dataHoraMedicao >= :de)
              AND (CAST(:ate AS LocalDateTime) IS NULL OR m.dataHoraMedicao <= :ate)
            """)
    Page<Medicao> buscar(Long idosoId, LocalDateTime de, LocalDateTime ate, Pageable pageable);
}
