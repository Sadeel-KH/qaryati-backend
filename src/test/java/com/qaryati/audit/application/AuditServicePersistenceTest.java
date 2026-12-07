package com.qaryati.audit.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.qaryati.audit.domain.AuditAction;
import com.qaryati.audit.domain.AuditEntityType;
import com.qaryati.audit.infra.AuditLogEntity;
import com.qaryati.audit.infra.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.context.TestConfiguration;
import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.qaryati.security.application.AuthenticatedUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@Import({
        AuditService.class,
        AuditActorProvider.class,
        AuditServicePersistenceTest.TestBeans.class
})
class AuditServicePersistenceTest {

    @Autowired
    private AuditService auditService;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private AuditRollbackFacade auditRollbackFacade;

    @Test
    void recordsCreateUpdateVerifyAndRejectWithJsonSnapshotsAndActors() {
        JsonNode created = object("population", 100);
        JsonNode previous = object("population", 100);
        JsonNode updated = object("population", 125);
        JsonNode verified = JsonNodeFactory.instance.objectNode()
                .put("status", "VERIFIED")
                .put("reviewed_by", 41);
        JsonNode rejected = JsonNodeFactory.instance.objectNode()
                .put("status", "REJECTED")
                .put("rejection_reason", "Conflicting sources")
                .put("reviewed_by", 42);

        auditService.record(AuditEntityType.POPULATION_RECORD, 7L,
                AuditAction.CREATE, null, null, created);
        auditService.record(AuditEntityType.POPULATION_RECORD, 7L,
                AuditAction.UPDATE, null, previous, updated);
        auditService.record(AuditEntityType.POPULATION_RECORD, 7L,
                AuditAction.VERIFY, 41L, object("status", "DRAFT"), verified);
        auditService.record(AuditEntityType.POPULATION_RECORD, 8L,
                AuditAction.REJECT, 42L, object("status", "DRAFT"), rejected);
        auditLogRepository.flush();
        entityManager.clear();

        var entries = auditLogRepository.findAll().stream()
                .sorted((left, right) -> left.getAction().compareTo(right.getAction()))
                .toList();

        assertThat(entries).hasSize(4);
        assertEntry(entries, AuditAction.CREATE, null, null, created);
        assertEntry(entries, AuditAction.UPDATE, null, previous, updated);
        assertEntry(entries, AuditAction.VERIFY, 41L, object("status", "DRAFT"), verified);
        assertEntry(entries, AuditAction.REJECT, 42L, object("status", "DRAFT"), rejected);
        assertThat(entries).allSatisfy(entry -> assertThat(entry.getChangedAt()).isNotNull());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void recordRequiresAnExistingTransaction() {
        assertThatThrownBy(() -> auditService.record(
                AuditEntityType.VILLAGE, 1L, AuditAction.CREATE, null, null, null))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void failedAuditRollsBackTheCallingTransaction() {
        jdbcTemplate.execute("DROP TABLE IF EXISTS audit_rollback_probe");
        jdbcTemplate.execute(
                "CREATE TABLE audit_rollback_probe (id INTEGER PRIMARY KEY)");

        assertThatThrownBy(() -> auditRollbackFacade.writeThenFail())
                .isInstanceOf(RuntimeException.class);

        Integer remainingRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM audit_rollback_probe", Integer.class);
        assertThat(remainingRows).isZero();
        assertThat(auditLogRepository.count()).isZero();
        jdbcTemplate.execute("DROP TABLE audit_rollback_probe");
    }

    private static JsonNode object(String key, int value) {
        return JsonNodeFactory.instance.objectNode().put(key, value);
    }

    private static JsonNode object(String key, String value) {
        return JsonNodeFactory.instance.objectNode().put(key, value);
    }

    private static void assertEntry(
            java.util.List<AuditLogEntity> entries,
            AuditAction action,
            Long changedBy,
            JsonNode before,
            JsonNode after) {
        AuditLogEntity entry = entries.stream()
                .filter(candidate -> candidate.getAction() == action)
                .findFirst()
                .orElseThrow();
        assertThat(entry.getChangedBy()).isEqualTo(changedBy);
        assertThat(entry.getBeforeValue()).isEqualTo(before);
        assertThat(entry.getAfterValue()).isEqualTo(after);
    }

    @TestConfiguration
    static class TestBeans {

        @Bean
        AuditRollbackFacade auditRollbackFacade(
                JdbcTemplate jdbcTemplate,
                AuditService auditService) {
            return new AuditRollbackFacade(jdbcTemplate, auditService);
        }
    }

    static class AuditRollbackFacade {

        private final JdbcTemplate jdbcTemplate;
        private final AuditService auditService;

        AuditRollbackFacade(JdbcTemplate jdbcTemplate, AuditService auditService) {
            this.jdbcTemplate = jdbcTemplate;
            this.auditService = auditService;
        }

        @Transactional
        public void writeThenFail() {
            jdbcTemplate.update("INSERT INTO audit_rollback_probe (id) VALUES (1)");
            auditService.record(
                    AuditEntityType.POPULATION_RECORD,
                    null,
                    AuditAction.CREATE,
                    null,
                    null,
                    null);
        }
    }

@Test
void recordPersistsAuthenticatedActorId() {
    AuthenticatedUser user = new AuthenticatedUser(
            42L,
            "user@qaryati.com",
            Set.of("ADMIN"),
            Set.of("CONTENT_CREATE")
    );

    var authentication =
            new UsernamePasswordAuthenticationToken(
                    user,
                    null,
                    Set.of()
            );

    SecurityContextHolder.getContext()
            .setAuthentication(authentication);

    try {
        auditService.record(
                AuditEntityType.LANDMARK,
                10L,
                AuditAction.CREATE,
                null,
                null,
                JsonNodeFactory.instance.objectNode()
                        .put("nameAr", "Test Landmark")
        );

        auditLogRepository.flush();
        entityManager.clear();

        AuditLogEntity entry = auditLogRepository.findAll()
                .stream()
                .filter(e -> e.getEntityType() == AuditEntityType.LANDMARK)
                .filter(e -> Long.valueOf(10L).equals(e.getEntityId()))
                .findFirst()
                .orElseThrow();

        assertThat(entry.getChangedBy()).isEqualTo(42L);
    } finally {
        SecurityContextHolder.clearContext();
    }
}

}
