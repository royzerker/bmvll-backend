package com.bmvll.backend.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.bmvll.backend.model.User;

class LoanReminderTest {

    private static final Instant DUE = Instant.parse("2026-12-15T10:00:00Z");

    @Test
    void whatsappUrl_telefono9Digitos_antepone51() {
        User member = User.builder().firstName("Ana").lastName("Quispe").phone("987654321").build();

        String url = LoanReminder.whatsappUrl(member, "Don Quijote", DUE);

        assertNotNull(url);
        assertTrue(url.startsWith("https://wa.me/51987654321?text="));
    }

    @Test
    void whatsappUrl_telefonoConSimbolos_dejaSoloDigitos() {
        User member = User.builder().firstName("Ana").lastName("Quispe").phone("+51 987-654-321").build();

        String url = LoanReminder.whatsappUrl(member, "Don Quijote", DUE);

        assertTrue(url.startsWith("https://wa.me/51987654321?text="));
    }

    @Test
    void whatsappUrl_sinTelefono_retornaNull() {
        User member = User.builder().firstName("Ana").lastName("Quispe").phone("  ").build();

        assertNull(LoanReminder.whatsappUrl(member, "Don Quijote", DUE));
    }

    @Test
    void whatsappUrl_menor_saludaAlApoderado() {
        User member = User.builder().firstName("Ana").lastName("Quispe").minor(true)
                .guardianName("Juan Perez").phone("987654321").build();

        String url = LoanReminder.whatsappUrl(member, "Don Quijote", DUE);

        assertTrue(url.contains("Hola%20Juan%20Perez"));
    }

    @Test
    void whatsappUrl_adulto_saludaPorNombre() {
        User member = User.builder().firstName("Ana").lastName("Quispe").phone("987654321").build();

        String url = LoanReminder.whatsappUrl(member, "Don Quijote", DUE);

        assertTrue(url.contains("Hola%20Ana%20Quispe"));
    }

    @Test
    void whatsappUrl_fechaEnZonaLima() {
        User member = User.builder().firstName("Ana").lastName("Quispe").phone("987654321").build();

        // 03:00 UTC is still the previous day in Lima.
        String url = LoanReminder.whatsappUrl(member, "Don Quijote", Instant.parse("2026-12-15T03:00:00Z"));

        assertTrue(url.contains("14%2F12%2F2026"));
    }

    @Test
    void whatsappUrl_espaciosComoPorciento20() {
        User member = User.builder().firstName("Ana").lastName("Quispe").phone("987654321").build();

        String url = LoanReminder.whatsappUrl(member, "Don Quijote", DUE);

        assertTrue(url.contains("te%20recordamos"));
        assertFalse(url.contains("+"));
    }
}
