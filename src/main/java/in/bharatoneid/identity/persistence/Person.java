package in.bharatoneid.identity.persistence;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "persons")
public class Person {

    @Id
    private UUID id;

    @Column(name = "identity_issuer", nullable = false, length = 255)
    private String identityIssuer;

    @Column(name = "identity_subject", nullable = false, length = 255)
    private String identitySubject;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Person() {
    }

    public Person(UUID id, String identityIssuer, String identitySubject, Instant createdAt) {
        this.id = id;
        this.identityIssuer = identityIssuer;
        this.identitySubject = identitySubject;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getIdentityIssuer() {
        return identityIssuer;
    }

    public String getIdentitySubject() {
        return identitySubject;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
