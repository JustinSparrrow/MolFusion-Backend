package com.molfusion.modules.export.api;

import java.io.IOException;
import java.io.OutputStream;

/** 同步工作簿与异步票据是两种互斥的业务结果，HTTP 序列化由控制器负责。 */
public sealed interface ExportResult {
    record Ticket(DownloadTicketVO value) implements ExportResult {}
    record Workbook(String filename, Writer writer) implements ExportResult {}

    @FunctionalInterface
    interface Writer {
        void writeTo(OutputStream out) throws IOException;
    }
}
