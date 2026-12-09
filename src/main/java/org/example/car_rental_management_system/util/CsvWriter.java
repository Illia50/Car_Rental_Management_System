package org.example.car_rental_management_system.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/** Writes simple CSV files (RFC 4180 quoting) that open correctly in Excel. */
public final class CsvWriter {
    private CsvWriter() {
    }

    public static void write(Path file, List<String> header, List<List<String>> rows) throws IOException {
        StringBuilder sb = new StringBuilder("﻿"); // BOM so Excel detects UTF-8
        sb.append(line(header));
        for (List<String> row : rows) {
            sb.append(line(row));
        }
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    private static String line(List<String> values) {
        return values.stream().map(CsvWriter::escape).collect(Collectors.joining(",")) + "\r\n";
    }

    static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
