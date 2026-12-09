package org.example.car_rental_management_system.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UtilTest {
    @Test
    void passwordHashingUsesSaltAndVerifies() {
        String salt1 = PasswordHasher.generateSalt();
        String salt2 = PasswordHasher.generateSalt();
        String hash1 = PasswordHasher.hash("secret", salt1);
        assertNotEquals(hash1, PasswordHasher.hash("secret", salt2), "same password, different salt");
        assertTrue(PasswordHasher.matches("secret", salt1, hash1));
        assertFalse(PasswordHasher.matches("Secret", salt1, hash1));
        assertFalse(PasswordHasher.matches(null, salt1, hash1));
    }

    @Test
    void csvEscapingAndFile(@TempDir Path dir) throws Exception {
        assertEquals("plain", CsvWriter.escape("plain"));
        assertEquals("\"a,b\"", CsvWriter.escape("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", CsvWriter.escape("say \"hi\""));
        Path file = dir.resolve("out/report.csv");
        CsvWriter.write(file, List.of("A", "B"), List.of(List.of("1", "x,y")));
        String content = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(content.contains("A,B\r\n1,\"x,y\"\r\n"));
    }

    @Test
    void moneyRounding() {
        assertEquals(10.13, Money.round(10.125), 0.0001);
        assertEquals("12.50 EUR", Money.format(12.5));
    }
}
