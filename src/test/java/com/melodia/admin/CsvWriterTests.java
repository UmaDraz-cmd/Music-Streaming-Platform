package com.melodia.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CsvWriterTests {

    @ParameterizedTest
    @ValueSource(strings = { "=1+1", "+1", "-1", "@SUM(A1)", "\t=1+1", "\r=1+1", "\n=1+1", "\uFF1D1+1" })
    void textThatLooksLikeAFormulaIsMadeHarmless(String text) {
        assertThat(write(text)).isEqualTo("\"'" + text + "\"\r\n");
    }

    @Test
    void commasQuotesAndNewLinesStayInsideTheirCell() {
        assertThat(write("Khan, Ali", "the \"boss\"", "two\nlines"))
                .isEqualTo("\"Khan, Ali\",\"the \"\"boss\"\"\",\"two\nlines\"\r\n");
    }

    @Test
    void numbersStayNumbersAndNullIsEmpty() {
        assertThat(write(5L, null, -700L)).isEqualTo("5,,-700\r\n");
    }

    @Test
    void timesAreWrittenInTheGivenZone() {
        ZoneId pakistan = ZoneId.of("Asia/Karachi");
        assertThat(CsvWriter.time(Instant.parse("2026-12-31T20:00:00Z"), pakistan)).isEqualTo("2027-01-01 01:00:00");
        assertThat(CsvWriter.time(null, pakistan)).isNull();
    }

    private static String write(Object... values) {
        StringWriter text = new StringWriter();
        new CsvWriter(new PrintWriter(text)).row(values);
        return text.toString();
    }
}
