package in.bharatoneid.identity.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PersonRepository extends JpaRepository<Person, UUID> {

    Optional<Person> findByIdentityIssuerAndIdentitySubject(String identityIssuer, String identitySubject);

    @Modifying
    @Query(value = """
            INSERT INTO persons (id, identity_issuer, identity_subject, created_at)
            VALUES (:id, :issuer, :subject, :createdAt)
            ON CONFLICT (identity_issuer, identity_subject) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id,
            @Param("issuer") String issuer,
            @Param("subject") String subject,
            @Param("createdAt") Instant createdAt);
}
