package dev.m3.lab.excel.application.port.out;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Writes a one-sheet spreadsheet. Two adapters exist with the same contract and very different
 * memory profiles; which one a service gets is chosen by qualifier
 * ({@link #IN_MEMORY} or {@link #STREAMING}).
 */
public interface SpreadsheetPort {

    String IN_MEMORY = "inMemorySpreadsheet";
    String STREAMING = "streamingSpreadsheet";

    Sheet open(String sheetName);

    interface Sheet extends AutoCloseable {

        /** Numbers become numeric cells, anything else its text. */
        void appendRow(Object... values);

        void writeTo(OutputStream out) throws IOException;

        @Override
        void close();
    }
}
