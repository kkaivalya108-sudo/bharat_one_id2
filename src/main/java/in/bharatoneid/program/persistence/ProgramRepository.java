package in.bharatoneid.program.persistence;

import java.util.List;
import java.util.UUID;

import in.bharatoneid.program.domain.ProgramStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface ProgramRepository extends JpaRepository<Program, UUID> {

    List<Program> findAllByStatusOrderByNameAsc(ProgramStatus status);

    List<Program> findAllByOrderByNameAsc();

    @Query("""
            SELECT program FROM Program program
            WHERE program.status = :status
              AND (:search = '' OR LOWER(program.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(program.summary) LIKE LOWER(CONCAT('%', :search, '%')))
            ORDER BY program.name ASC
            """)
    List<Program> searchByStatus(@Param("status") ProgramStatus status, @Param("search") String search);

    java.util.Optional<Program> findByIdAndStatus(UUID id, ProgramStatus status);
}
