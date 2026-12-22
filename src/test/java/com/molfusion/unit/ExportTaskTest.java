package com.molfusion.unit;

import com.molfusion.modules.export.domain.ExportStatus;
import com.molfusion.modules.export.domain.ExportTask;
import com.molfusion.modules.export.domain.ExportType;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ExportTaskTest {
    private static final String TICKET = "0123456789abcdef0123456789abcdef";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 2, 3, 4, 5);
    private static final Duration RETENTION = Duration.ofHours(24);

    @Test
    void newZipTaskStartsPendingAndBelongsToTheTicket() {
        ExportTask task = ExportTask.createZip(TICKET, NOW, RETENTION);
        assertNull(task.id());
        assertEquals(TICKET, task.ticketId());
        assertEquals(ExportType.ZIP, task.exportType());
        assertEquals(ExportStatus.PENDING, task.status());
        assertEquals(NOW.plus(RETENTION), task.expireTime());
        assertEquals(NOW, task.createTime());
        assertNull(task.fileUrl());
        assertNull(task.fileSize());
        assertFalse(task.isExpiredAt(NOW));
    }

    @Test
    void completeMovesOnlyProcessingTaskToDoneAndRestartsExpiryClock() {
        ExportTask task = ExportTask.createZip(TICKET, NOW, RETENTION);
        LocalDateTime started = NOW.plusMinutes(1);
        LocalDateTime completed = NOW.plusMinutes(5);
        task.start(started);
        assertEquals(ExportStatus.PROCESSING, task.status());
        task.complete("https://example.test/a.zip", 123L, completed, Duration.ofHours(2));
        assertEquals(ExportStatus.DONE, task.status());
        assertEquals("https://example.test/a.zip", task.fileUrl());
        assertEquals(123L, task.fileSize());
        assertEquals(completed.plusHours(2), task.expireTime());
        assertNull(task.errorMessage());
        assertFalse(task.isExpiredAt(completed.plusHours(2)));
        assertTrue(task.isExpiredAt(completed.plusHours(2).plusSeconds(1)));
    }

    @Test
    void failureClearsDownloadableFieldsAndDefaultsBlankMessage() {
        ExportTask task = ExportTask.createZip(TICKET, NOW, RETENTION);
        task.start(NOW);
        task.fail("disk full");
        assertEquals(ExportStatus.FAILED, task.status());
        assertEquals("disk full", task.errorMessage());
        assertNull(task.fileUrl());
        assertNull(task.fileSize());
        assertNull(task.expireTime());

        ExportTask noMessage = ExportTask.createZip(TICKET, NOW, RETENTION);
        noMessage.fail(" ");
        assertEquals("导出任务执行失败", noMessage.errorMessage());
    }

    @Test
    void invalidLifecycleTransitionsAreRejected() {
        ExportTask pending = ExportTask.createZip(TICKET, NOW, RETENTION);
        assertThrows(IllegalStateException.class, () -> pending.complete("u", 1, NOW, RETENTION));
        assertThrows(IllegalStateException.class, () -> pending.expireAfterCleanup(NOW.plusDays(2)));
        pending.start(NOW);
        assertThrows(IllegalStateException.class, () -> pending.start(NOW));
        pending.complete("https://example.test/a.zip", 1, NOW, RETENTION);
        assertThrows(IllegalStateException.class, () -> pending.start(NOW));
        assertThrows(IllegalStateException.class, () -> pending.fail("late"));
        assertThrows(IllegalStateException.class, () -> pending.expireAfterCleanup(NOW));
        pending.expireAfterCleanup(NOW.plusDays(2));
        assertEquals(ExportStatus.EXPIRED, pending.status());
        assertNull(pending.fileUrl());
        assertThrows(IllegalStateException.class, () -> pending.expireAfterCleanup(NOW.plusDays(3)));
    }

    @Test
    void invalidFactoryArgumentsAndCompletionValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ExportTask.createZip("bad", NOW, RETENTION));
        assertThrows(IllegalArgumentException.class, () -> ExportTask.createZip(TICKET.toUpperCase(), NOW, RETENTION));
        assertThrows(NullPointerException.class, () -> ExportTask.createZip(TICKET, null, RETENTION));
        assertThrows(IllegalArgumentException.class, () -> ExportTask.createZip(TICKET, NOW, Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> ExportTask.createZip(TICKET, NOW, Duration.ofHours(-1)));
        assertThrows(IllegalArgumentException.class, () -> ExportTask.createZip(TICKET, NOW, null));
        assertThrows(IllegalArgumentException.class, () -> ExportTask.restore(1L, " ", ExportType.ZIP,
                ExportStatus.PENDING, null, null, null, null, NOW, NOW));
        assertThrows(NullPointerException.class, () -> ExportTask.restore(1L, TICKET, null,
                ExportStatus.PENDING, null, null, null, null, NOW, NOW));

        ExportTask task = ExportTask.createZip(TICKET, NOW, RETENTION);
        task.start(NOW);
        assertThrows(NullPointerException.class, () -> task.start(null));
        assertThrows(NullPointerException.class, () -> task.complete("u", 1, null, RETENTION));
        assertThrows(IllegalArgumentException.class, () -> task.complete(null, 1, NOW, RETENTION));
        assertThrows(IllegalArgumentException.class, () -> task.complete(" ", 1, NOW, RETENTION));
        assertThrows(IllegalArgumentException.class, () -> task.complete("u", -1, NOW, RETENTION));
        assertThrows(IllegalArgumentException.class, () -> task.complete("u", 1, NOW, Duration.ZERO));
        assertThrows(NullPointerException.class, () -> task.isExpiredAt(null));
        ExportTask restored = ExportTask.restore(7L, TICKET, ExportType.ZIP, ExportStatus.FAILED,
                null, null, "oops", null, NOW, NOW.plusSeconds(1));
        assertEquals(7L, restored.id());
        assertEquals(NOW.plusSeconds(1), restored.updateTime());
    }
}
