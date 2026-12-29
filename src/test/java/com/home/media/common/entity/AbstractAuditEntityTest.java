package com.home.media.common.entity;

import com.home.media.auth.entity.User;
import com.home.media.difference.entity.PathSuggestion;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Version;
import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AbstractAuditEntityTest {

    @Test
    void initializesAuditTimestampsTogetherOnInsert() {
        var entity = new SampleEntity();
        assertEquals(0, entity.getVersion());
        assertNull(entity.getCreatedAt());
        assertNull(entity.getUpdatedAt());
        Instant before = Instant.now();
        entity.onCreate();
        assertFalse(entity.getCreatedAt().isBefore(before));
        assertFalse(entity.getCreatedAt().isAfter(Instant.now()));
        assertEquals(entity.getCreatedAt(), entity.getUpdatedAt());
    }

    @Test
    void updatePreservesCreationTimeAndLeavesVersionToJpa() throws Exception {
        var entity = new SampleEntity();
        var created = AbstractAuditEntity.class.getDeclaredField("createdAt");
        var updated = AbstractAuditEntity.class.getDeclaredField("updatedAt");
        created.setAccessible(true);
        updated.setAccessible(true);
        Instant old = Instant.parse("2020-01-01T00:00:00Z");
        created.set(entity, old);
        updated.set(entity, old);
        entity.onUpdate();
        assertEquals(old, entity.getCreatedAt());
        assertTrue(entity.getUpdatedAt().isAfter(old));
        assertEquals(0, entity.getVersion());
    }

    @Test
    void mapsSharedFieldsAndCallbacksForBothEntities() throws Exception {
        assertEquals(AbstractAuditEntity.class, User.class.getSuperclass());
        assertEquals(AbstractAuditEntity.class, PathSuggestion.class.getSuperclass());
        assertTrue(AbstractAuditEntity.class.isAnnotationPresent(MappedSuperclass.class));
        assertTrue(AbstractAuditEntity.class.getDeclaredField("version").isAnnotationPresent(Version.class));
        var created = AbstractAuditEntity.class.getDeclaredField("createdAt").getAnnotation(Column.class);
        assertEquals("CREATED_AT", created.name());
        assertFalse(created.nullable());
        assertFalse(created.updatable());
        var updated = AbstractAuditEntity.class.getDeclaredField("updatedAt").getAnnotation(Column.class);
        assertEquals("UPDATED_AT", updated.name());
        assertFalse(updated.nullable());
        assertTrue(AbstractAuditEntity.class.getDeclaredMethod("onCreate").isAnnotationPresent(PrePersist.class));
        assertTrue(AbstractAuditEntity.class.getDeclaredMethod("onUpdate").isAnnotationPresent(PreUpdate.class));
    }

    private static class SampleEntity extends AbstractAuditEntity {
    }
}
