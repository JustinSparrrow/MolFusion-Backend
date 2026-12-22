package com.molfusion.modules.export;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.molfusion.modules.export.task.ExportTaskRepository;
import com.molfusion.modules.export.worker.ExportCleanupWorker;
import com.molfusion.modules.export.persistence.mapper.ExportTaskMapper;
import com.molfusion.modules.export.persistence.po.ExportTaskPO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

class ExportExpirationTest {
    private static final String ID = "0123456789abcdef0123456789abcdef";
    private final ExportTaskMapper mapper = mock(ExportTaskMapper.class);
    private final ExportTaskRepository tasks = new ExportTaskRepository(mapper);
    private final ExportCleanupWorker worker = new ExportCleanupWorker(tasks);
    private final ExportTaskPO row = new ExportTaskPO();
    @TempDir Path dir;

    @BeforeEach
    void setup() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "test"), ExportTaskPO.class);
        ReflectionTestUtils.setField(worker, "exportStorageDir", dir.toString());
        row.setId(1L);
        row.setTicketId(ID);
        row.setExportType("ZIP");
        row.setStatus("DONE");
        row.setFileUrl("/exports/" + ID + ".zip");
        row.setExpireTime(LocalDateTime.now().minusMinutes(1));
        when(mapper.selectOne(any())).thenReturn(row);
        when(mapper.selectList(any())).thenReturn(List.of(row));
        when(mapper.update(isNull(), any())).thenReturn(1);
    }

    @Test
    void pollingHidesExpiredLinkWithoutRemovingCleanupCandidate() throws IOException {
        Path zip = Files.createFile(dir.resolve(ID + ".zip"));
        var response = new ExportController(new ExportServiceImpl(null, tasks)).fetchTicketStatus(ID).getData();
        assertEquals("EXPIRED", response.getStatus());
        assertNull(response.getFileUrl());
        verify(mapper, never()).update(isNull(), any());
        assertEquals("DONE", row.getStatus());
        worker.cleanupExpiredExports();
        assertFalse(Files.exists(zip));
        verify(mapper).update(isNull(), any());
    }

    @Test
    void failedDeleteLeavesTaskForRetry() throws IOException {
        Path blocked = Files.createDirectory(dir.resolve(ID + ".zip"));
        Files.createFile(blocked.resolve("blocker"));
        worker.cleanupExpiredExports();
        verify(mapper, never()).update(isNull(), any());
    }

    @Test
    void aFailedUpdateDoesNotBlockLaterTickets() {
        ExportTaskPO next = new ExportTaskPO();
        next.setId(2L);
        next.setTicketId("fedcba9876543210fedcba9876543210");
        next.setStatus("DONE");
        next.setExportType("ZIP");
        next.setExpireTime(row.getExpireTime());
        when(mapper.selectList(any())).thenReturn(List.of(row, next));
        when(mapper.update(isNull(), any())).thenReturn(0, 1);
        worker.cleanupExpiredExports();
        verify(mapper, times(2)).update(isNull(), any());
    }

    @Test
    void alreadyMissingFileStillAllowsCompletion() {
        worker.cleanupExpiredExports();
        verify(mapper).update(isNull(), any());
    }
}
