package com.molfusion.modules.export.worker;

import com.molfusion.modules.export.domain.ExportStatus;
import com.molfusion.modules.export.domain.ExportTask;
import com.molfusion.modules.export.domain.ExportType;
import com.molfusion.modules.export.task.ExportTaskRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("BaseZipWorker 单元测试")
class BaseZipWorkerTest {

    private static final String TICKET = "0123456789abcdef0123456789abcdef";
    private final ExportTaskRepository tasks = mock(ExportTaskRepository.class);

    @Test
    @DisplayName("IllegalArgumentException 根因时记录 WARN")
    void shouldWarnWhenRootCauseIsIllegalArgument() {
        ExportTask task = pendingTask();
        BaseZipWorker<Long> worker = new StubWorker(tasks, new IllegalStateException(
                "wrapped", new IllegalArgumentException("未找到可导出的分子数据")));
        assertDoesNotThrow(() -> worker.processAsyncZip(TICKET, List.of(1L)));
        assertEquals(ExportStatus.FAILED, task.status());
        assertEquals("wrapped", task.errorMessage());
    }

    @Test
    @DisplayName("其他异常时记录 ERROR")
    void shouldErrorWhenFailureIsNotIllegalArgument() {
        ExportTask task = pendingTask();
        BaseZipWorker<Long> worker = new StubWorker(tasks, new RuntimeException("disk full"));
        assertDoesNotThrow(() -> worker.processAsyncZip(TICKET, List.of(1L)));
        assertEquals(ExportStatus.FAILED, task.status());
        assertEquals("disk full", task.errorMessage());
    }

    @Test
    void unconfirmedClaimDoesNotOverwriteAnotherWorker() {
        var task = pendingTask();
        doThrow(new IllegalStateException("already claimed")).when(tasks).update(task, ExportStatus.PENDING);
        new StubWorker(tasks, null).processAsyncZip(TICKET, List.of(1L));
        verify(tasks, times(1)).update(any(), any());
    }

    @Test
    void secondWriteFailureCanFailOnlyAnUnfinishedTask() {
        var original = pendingTask();
        var first = ExportTask.createZip(TICKET, LocalDateTime.now(), Duration.ofHours(24));
        var second = ExportTask.createZip(TICKET, LocalDateTime.now(), Duration.ofHours(24));
        first.start(LocalDateTime.now());
        second.start(LocalDateTime.now());
        when(tasks.findByTicketId(TICKET)).thenReturn(Optional.of(original))
                .thenReturn(Optional.of(first)).thenReturn(Optional.of(second));
        doNothing().doThrow(new IllegalStateException("write")).doThrow(new IllegalStateException("retry"))
                .doNothing().when(tasks).update(any(), any());
        var worker = new StubWorker(tasks, null);
        worker.processAsyncZip(TICKET, List.of(1L));
        assertEquals(TICKET, worker.discarded);
        verify(tasks).update(second, ExportStatus.PROCESSING);
        assertEquals(ExportStatus.FAILED, second.status());
    }

    @Test
    void retriesCompletionWhenDatabaseStillShowsProcessing() {
        simulateCompletionFailure(ExportStatus.PROCESSING);
        verify(tasks, times(3)).update(any(), any());
    }

    @Test
    void committedCompletionSurvivesLostAcknowledgement() {
        simulateCompletionFailure(ExportStatus.DONE);
        verify(tasks, times(2)).update(any(), any());
    }

    private void simulateCompletionFailure(ExportStatus persisted) {
        var original = pendingTask();
        var now = LocalDateTime.now();
        var stored = ExportTask.restore(1L, TICKET, ExportType.ZIP, persisted, null, null, null,
                now.plusHours(24), now, now);
        when(tasks.findByTicketId(TICKET)).thenReturn(Optional.of(original)).thenReturn(Optional.of(stored));
        doNothing().doThrow(new IllegalStateException("lost acknowledgement")).doNothing()
                .when(tasks).update(any(), any());
        new StubWorker(tasks, null).processAsyncZip(TICKET, List.of(1L));
        verify(tasks, times(2)).findByTicketId(TICKET);
        assertEquals(ExportStatus.DONE, stored.status());
    }

    private ExportTask pendingTask() {
        ExportTask task = ExportTask.createZip(TICKET, LocalDateTime.now(), Duration.ofHours(24));
        when(tasks.findByTicketId(TICKET)).thenReturn(Optional.of(task));
        return task;
    }

    private static final class StubWorker extends BaseZipWorker<Long> {
        private final RuntimeException failure;
        private String discarded;

        @Override
        protected void discardArchive(String ticketId) {
            discarded = ticketId;
        }

        private StubWorker(ExportTaskRepository tasks, RuntimeException failure) {
            super(tasks, Duration.ofHours(24));
            this.failure = failure;
        }

        @Override
        protected List<Long> fetchEntityData(List<Long> entityIds) {
            if (failure != null) throw failure;
            return entityIds;
        }

        @Override
        protected ZipExportResult writeArchive(String ticketId, List<Long> rawData) {
            return new ZipExportResult("/file.zip", 12);
        }
    }
}
