package com.bmvll.backend.dto;

import com.bmvll.backend.model.DocumentType;
import com.bmvll.backend.model.User;
import com.bmvll.backend.model.UserStatus;

public record MemberResponse(
        String id,
        DocumentType documentType,
        String documentNumber,
        String firstName,
        String lastName,
        String email,
        String phone,
        UserStatus status,
        boolean minor,
        String guardianName,
        int loanDays) {

    private static final int MINOR_LOAN_DAYS = 7;
    private static final int ADULT_LOAN_DAYS = 14;

    public static MemberResponse from(User user) {
        boolean minor = Boolean.TRUE.equals(user.getMinor());
        return new MemberResponse(
                user.getId(),
                user.getDocumentType(),
                user.getDocumentNumber(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getPhone(),
                user.getStatus(),
                minor,
                user.getGuardianName(),
                minor ? MINOR_LOAN_DAYS : ADULT_LOAN_DAYS);
    }
}
