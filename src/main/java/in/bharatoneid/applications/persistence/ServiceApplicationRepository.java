package in.bharatoneid.applications.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ServiceApplicationRepository extends JpaRepository<ServiceApplication, UUID> {

    List<ServiceApplication> findAllByPerson_IdOrderBySubmittedAtDesc(UUID personId);

    Page<ServiceApplication> findAllByPerson_IdOrderBySubmittedAtDesc(UUID personId, Pageable pageable);

    @Query(value = """
            WITH latest_review AS (
                SELECT DISTINCT ON (application_id) application_id, to_status
                FROM application_status_events
                ORDER BY application_id, occurred_at DESC, id DESC
            ), withdrawn AS (
                SELECT DISTINCT application_id FROM application_events
                WHERE event_type = 'demo.application.withdrawn'
            ), current_status AS (
                SELECT application.id AS application_id,
                       CASE WHEN withdrawn.application_id IS NOT NULL THEN 'WITHDRAWN'
                            ELSE COALESCE(latest_review.to_status, application.status)
                       END AS status
                FROM service_applications application
                LEFT JOIN latest_review ON latest_review.application_id = application.id
                LEFT JOIN withdrawn ON withdrawn.application_id = application.id
            )
            SELECT application.* FROM service_applications application
            JOIN current_status ON current_status.application_id = application.id
            WHERE application.person_id = :personId
              AND (:programId IS NULL OR application.program_id = :programId)
              AND (:status IS NULL OR current_status.status = :status)
            ORDER BY application.submitted_at DESC
            """,
            countQuery = """
                    WITH latest_review AS (
                        SELECT DISTINCT ON (application_id) application_id, to_status
                        FROM application_status_events
                        ORDER BY application_id, occurred_at DESC, id DESC
                    ), withdrawn AS (
                        SELECT DISTINCT application_id FROM application_events
                        WHERE event_type = 'demo.application.withdrawn'
                    ), current_status AS (
                        SELECT application.id AS application_id,
                               CASE WHEN withdrawn.application_id IS NOT NULL THEN 'WITHDRAWN'
                                    ELSE COALESCE(latest_review.to_status, application.status)
                               END AS status
                        FROM service_applications application
                        LEFT JOIN latest_review ON latest_review.application_id = application.id
                        LEFT JOIN withdrawn ON withdrawn.application_id = application.id
                    )
                    SELECT COUNT(*) FROM service_applications application
                    JOIN current_status ON current_status.application_id = application.id
                    WHERE application.person_id = :personId
                      AND (:programId IS NULL OR application.program_id = :programId)
                    AND (:status IS NULL OR current_status.status = :status)
                    """, nativeQuery = true)
    Page<ServiceApplication> findPageByPersonStatusAndProgram(@Param("personId") UUID personId,
            @Param("status") String status, @Param("programId") UUID programId, Pageable pageable);

    java.util.Optional<ServiceApplication> findByIdAndPerson_Id(UUID id, UUID personId);

    java.util.Optional<ServiceApplication> findByPerson_IdAndIdempotencyKey(UUID personId, UUID idempotencyKey);
}
