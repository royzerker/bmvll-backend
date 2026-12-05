package com.bmvll.backend.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.bmvll.backend.dto.LoanRequest;
import com.bmvll.backend.dto.LoanResponse;
import com.bmvll.backend.model.Book;
import com.bmvll.backend.model.Copy;
import com.bmvll.backend.model.CopyStatus;
import com.bmvll.backend.model.Loan;
import com.bmvll.backend.model.LoanStatus;
import com.bmvll.backend.model.User;
import com.bmvll.backend.model.UserStatus;
import com.bmvll.backend.repository.BookRepository;
import com.bmvll.backend.repository.CopyRepository;
import com.bmvll.backend.repository.LoanRepository;
import com.bmvll.backend.repository.UserRepository;

@Service
public class LoanService {

    private static final int DEFAULT_LOAN_DAYS = 14;
    private static final int MINOR_LOAN_DAYS = 7;

    private final LoanRepository loanRepository;
    private final CopyRepository copyRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;

    public LoanService(LoanRepository loanRepository, CopyRepository copyRepository,
            UserRepository userRepository, BookRepository bookRepository) {
        this.loanRepository = loanRepository;
        this.copyRepository = copyRepository;
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
    }

    public List<Loan> findByUserId(String userId) {
        return loanRepository.findByUserIdOrderByLoanDateDesc(userId);
    }

    /** Activos (incluye los vencidos, que se marcan OVERDUE al responder), primero los que vencen antes. */
    public List<Loan> findActive() {
        return loanRepository.findByStatusOrderByDueDateAsc(LoanStatus.ACTIVE);
    }

    /** References are loaded in batch to avoid one query per loan. */
    public List<LoanResponse> list(String userId, String status, Instant now) {
        List<Loan> loans;
        if (status == null || status.isBlank()) {
            loans = userId == null
                    ? loanRepository.findByStatusOrderByDueDateAsc(LoanStatus.ACTIVE)
                    : loanRepository.findByUserIdOrderByLoanDateDesc(userId);
        } else {
            loans = loansByStatus(userId, status, now);
        }
        return toResponses(loans, now);
    }

    private List<Loan> loansByStatus(String userId, String status, Instant now) {
        return switch (status.toUpperCase(Locale.ROOT)) {
            case "ACTIVE" -> userId == null
                    ? loanRepository.findByStatusOrderByLoanDateDesc(LoanStatus.ACTIVE)
                    : loanRepository.findByUserIdAndStatusOrderByLoanDateDesc(userId, LoanStatus.ACTIVE);
            case "RETURNED" -> userId == null
                    ? loanRepository.findByStatusOrderByLoanDateDesc(LoanStatus.RETURNED)
                    : loanRepository.findByUserIdAndStatusOrderByLoanDateDesc(userId, LoanStatus.RETURNED);
            case "OVERDUE" -> {
                List<Loan> active = userId == null
                        ? loanRepository.findByStatusOrderByLoanDateDesc(LoanStatus.ACTIVE)
                        : loanRepository.findByUserIdAndStatusOrderByLoanDateDesc(userId, LoanStatus.ACTIVE);
                yield active.stream()
                        .filter(loan -> loan.getDueDate() != null && loan.getDueDate().isBefore(now))
                        .toList();
            }
            case "ALL" -> userId == null
                    ? loanRepository.findAllByOrderByLoanDateDesc()
                    : loanRepository.findByUserIdOrderByLoanDateDesc(userId);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado no válido");
        };
    }

    private List<LoanResponse> toResponses(List<Loan> loans, Instant now) {
        if (loans.isEmpty()) {
            return List.of();
        }
        Set<String> bookIds = loans.stream().map(Loan::getBookId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<String> copyIds = loans.stream().map(Loan::getCopyId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<String> userIds = loans.stream().map(Loan::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<String, Book> books = indexById(bookRepository.findAllById(bookIds), Book::getId);
        Map<String, Copy> copies = indexById(copyRepository.findAllById(copyIds), Copy::getId);
        Map<String, User> members = indexById(userRepository.findAllById(userIds), User::getId);

        return loans.stream()
                .map(loan -> LoanResponse.from(loan,
                        books.get(loan.getBookId()),
                        copies.get(loan.getCopyId()),
                        members.get(loan.getUserId()),
                        now))
                .toList();
    }

    private static <T> Map<String, T> indexById(Iterable<T> items, Function<T, String> idExtractor) {
        return StreamSupport.stream(items.spliterator(), false)
                .collect(Collectors.toMap(idExtractor, Function.identity()));
    }

    /** Single-loan variant for create and return. */
    public LoanResponse toResponse(Loan loan, Instant now) {
        Book book = loan.getBookId() != null ? bookRepository.findById(loan.getBookId()).orElse(null) : null;
        Copy copy = loan.getCopyId() != null ? copyRepository.findById(loan.getCopyId()).orElse(null) : null;
        User member = loan.getUserId() != null ? userRepository.findById(loan.getUserId()).orElse(null) : null;
        return LoanResponse.from(loan, book, copy, member, now);
    }

    /** Presta el primer ejemplar AVAILABLE del libro; {@code librarianEmail} es el usuario autenticado. */
    public Loan create(LoanRequest request, String librarianEmail) {
        User member = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Socio no encontrado"));
        if (member.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El socio no está activo");
        }

        Copy copy = copyRepository.findByBookIdAndStatus(request.bookId(), CopyStatus.AVAILABLE).stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "No hay ejemplares disponibles de este libro"));

        String librarianId = userRepository.findByEmail(librarianEmail)
                .map(User::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bibliotecario no encontrado"));

        copy.setStatus(CopyStatus.LOANED);
        copyRepository.save(copy);

        int days = request.days() != null
                ? request.days()
                : (Boolean.TRUE.equals(member.getMinor()) ? MINOR_LOAN_DAYS : DEFAULT_LOAN_DAYS);
        Instant now = Instant.now();
        Loan loan = Loan.builder()
                .copyId(copy.getId())
                .bookId(request.bookId())
                .userId(member.getId())
                .librarianId(librarianId)
                .loanDate(now)
                .dueDate(now.plus(Duration.ofDays(days)))
                .status(LoanStatus.ACTIVE)
                .notes(request.notes())
                .build();

        return loanRepository.save(loan);
    }

    public Loan returnLoan(String id) {
        Loan loan = loanRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Préstamo no encontrado"));
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El préstamo no está activo");
        }

        copyRepository.findById(loan.getCopyId()).ifPresent(copy -> {
            copy.setStatus(CopyStatus.AVAILABLE);
            copyRepository.save(copy);
        });

        loan.setReturnDate(Instant.now());
        loan.setStatus(LoanStatus.RETURNED);
        return loanRepository.save(loan);
    }
}
