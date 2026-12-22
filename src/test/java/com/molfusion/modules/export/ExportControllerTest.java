package com.molfusion.modules.export;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.modules.export.api.ExportRequest;
import com.molfusion.modules.export.api.ExportResult;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ExportControllerTest {
    @Test
    void resetsUncommittedResponseWhenExcelStreamFails() throws IOException {
        var service = mock(ExportService.class);
        var response = mock(HttpServletResponse.class);
        var dto = new ExportRequest();
        dto.setExportType("EXCEL");
        dto.setSingleId(1L);
        when(service.prepare(dto)).thenReturn(new ExportResult.Workbook("test.xlsx", out -> {}));
        when(response.getOutputStream()).thenThrow(new IOException("stream broken"));

        var controller = new ExportController(service);
        var ex = assertThrows(BusinessException.class, () -> controller.prepareExport(dto, response));
        assertEquals(500, ex.getCode());
        assertEquals("Excel 导出失败", ex.getMessage());
        verify(response).reset();
    }
}
