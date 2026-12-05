package com.bmvll.backend.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.bmvll.backend.model.User;

public final class LoanReminder {

    private static final ZoneId LIMA_ZONE = ZoneId.of("America/Lima");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String LIBRARY_NAME = "Biblioteca Municipal Mario Vargas Llosa";

    private LoanReminder() {
    }

    /** Nine-digit numbers are local Peruvian mobiles, and wa.me needs the country code. */
    public static String whatsappUrl(User member, String bookTitle, Instant dueDate) {
        String phone = digitsOnly(member.getPhone());
        if (phone.isEmpty()) {
            return null;
        }
        if (phone.length() == 9) {
            phone = "51" + phone;
        }

        String date = DATE_FORMATTER.format(dueDate.atZone(LIMA_ZONE));
        String message = "Hola " + contactName(member)
                + ", te recordamos que el libro '" + bookTitle
                + "' debe devolverse el " + date
                + " en la " + LIBRARY_NAME + ". ¡Gracias!";
        String encoded = URLEncoder.encode(message, StandardCharsets.UTF_8).replace("+", "%20");
        return "https://wa.me/" + phone + "?text=" + encoded;
    }

    private static String digitsOnly(String phone) {
        return phone == null ? "" : phone.replaceAll("\\D", "");
    }

    private static String contactName(User member) {
        if (Boolean.TRUE.equals(member.getMinor())
                && member.getGuardianName() != null
                && !member.getGuardianName().isBlank()) {
            return member.getGuardianName().trim();
        }
        String firstName = member.getFirstName() == null ? "" : member.getFirstName().trim();
        String lastName = member.getLastName() == null ? "" : member.getLastName().trim();
        return (firstName + " " + lastName).trim();
    }
}
