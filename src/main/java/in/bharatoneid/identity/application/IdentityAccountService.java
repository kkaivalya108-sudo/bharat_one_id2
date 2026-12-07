package in.bharatoneid.identity.application;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import in.bharatoneid.identity.persistence.Person;
import in.bharatoneid.identity.persistence.PersonRepository;
import in.bharatoneid.audit.application.AuditLogService;

@Service
public class IdentityAccountService {

    private final PersonRepository people;
    private final AuditLogService auditLog;
    private final OneIdProfileService profiles;

    public IdentityAccountService(PersonRepository people, AuditLogService auditLog, OneIdProfileService profiles) {
        this.people = people;
        this.auditLog = auditLog;
        this.profiles = profiles;
    }

    @Transactional
    public Person findOrCreate(String issuer, String subject) {
        UUID newPersonId = UUID.randomUUID();
        int inserted = people.insertIfAbsent(newPersonId, issuer, subject, Instant.now());
        Person person = people.findByIdentityIssuerAndIdentitySubject(issuer, subject)
                .orElseThrow(() -> new IllegalStateException("Account record could not be created or found"));
        if (inserted == 1) {
            auditLog.accountCreated(person.getId());
        }
        profiles.getOrCreate(person.getId());
        return person;
    }

    @Transactional(readOnly = true)
    public Person find(String issuer, String subject) {
        return people.findByIdentityIssuerAndIdentitySubject(issuer, subject)
                .orElseThrow(() -> new IllegalStateException("Signed-in account has no local identity record"));
    }
}
