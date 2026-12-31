package com.melodia.admin;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Writes a CSV file row by row, so a large export is never held in memory. Text that Excel would run as a formula gets
 * an apostrophe in front, because users choose their own name and email.
 */
final class CsvWriter {

    /** Tells Excel that the file is UTF-8, so names in Urdu are shown correctly. */
    private static final char UTF8_MARK = '\uFEFF';

    /** The last four are the wide forms of = + - @, which some versions of Excel also accept. */
    private static final String FORMULA_STARTS = "=+-@\t\r\n\uFF1D\uFF0B\uFF0D\uFF20";

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");

    private final PrintWriter out;

    CsvWriter(PrintWriter out) {
        this.out = out;
    }

    /** Starts a file download in the browser. */
    static CsvWriter download(HttpServletResponse response, String fileName) throws IOException {
        response.setContentType("text/csv");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(fileName).build().toString());
        PrintWriter out = response.getWriter();
        out.print(UTF8_MARK);
        return new CsvWriter(out);
    }

    /** A null value becomes an empty cell. */
    void row(Object... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                out.print(',');
            }
            out.print(cell(values[i]));
        }
        out.print("\r\n");
    }

    /** A form that Excel reads as a date. */
    static String time(Instant when, ZoneId zone) {
        return when == null ? null : TIME.format(when.atZone(zone));
    }

    private static String cell(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Number) {
            return value.toString();
        }
        String text = value.toString();
        if (!text.isEmpty() && FORMULA_STARTS.indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }
        return '"' + text.replace("\"", "\"\"") + '"';
    }
}
