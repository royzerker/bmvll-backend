package com.bmvll.backend.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.bmvll.backend.dto.BookRequest;
import com.bmvll.backend.dto.BookResponse;
import com.bmvll.backend.dto.FeaturedBookResponse;
import com.bmvll.backend.model.Book;
import com.bmvll.backend.model.CopyStatus;
import com.bmvll.backend.model.Loan;
import com.bmvll.backend.repository.BookRepository;
import com.bmvll.backend.repository.CategoryRepository;
import com.bmvll.backend.repository.CopyRepository;
import com.bmvll.backend.repository.LoanRepository;

@Service
public class BookService {

    private static final int MAX_FEATURED = 20;

    private final BookRepository bookRepository;
    private final CopyRepository copyRepository;
    private final CategoryRepository categoryRepository;
    private final LoanRepository loanRepository;

    public BookService(
            BookRepository bookRepository,
            CopyRepository copyRepository,
            CategoryRepository categoryRepository,
            LoanRepository loanRepository) {
        this.bookRepository = bookRepository;
        this.copyRepository = copyRepository;
        this.categoryRepository = categoryRepository;
        this.loanRepository = loanRepository;
    }

    public BookResponse create(BookRequest request) {
        if (!categoryRepository.existsById(request.categoryId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La categoría indicada no existe");
        }
        if (bookRepository.existsByIsbn(request.isbn())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un libro con ese ISBN");
        }

        Instant now = Instant.now();
        Book book = new Book();
        book.setTitle(request.title());
        book.setAuthors(request.authors());
        book.setIsbn(request.isbn());
        book.setCategoryId(request.categoryId());
        book.setPublisher(request.publisher());
        book.setPublicationYear(request.publicationYear());
        book.setLanguage(request.language());
        book.setSynopsis(request.synopsis());
        book.setCoverUrl(request.coverUrl());
        book.setActive(true);
        book.setCreatedAt(now);
        book.setUpdatedAt(now);

        Book saved = bookRepository.save(book);
        return toResponse(saved);
    }

    public void delete(String id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado"));
        book.setActive(false);
        book.setUpdatedAt(Instant.now());
        bookRepository.save(book);
    }

    public List<BookResponse> findAll() {
        return bookRepository.findByActiveTrue().stream()
                .map(this::toResponse)
                .toList();
    }

public List<BookResponse> searchByTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El parámetro 'title' es obligatorio");
        }
        return bookRepository.findByActiveTrueAndTitleContainingIgnoreCase(title.trim()).stream()
                .map(this::toResponse)
                .toList();
    }

    public BookResponse findById(String id) {
        Book book = bookRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado"));
        return toResponse(book);
    }

    public BookResponse updateCover(String id, String coverUrl) {
        Book book = bookRepository.findById(id)
                .filter(Book::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Libro no encontrado"));
        book.setCoverUrl(coverUrl);
        book.setUpdatedAt(Instant.now());
        return toResponse(bookRepository.save(book));
    }

    /** With no loans at all, every count ties at zero and the order falls back to title. */
    public List<FeaturedBookResponse> findFeatured(int limit) {
        if (limit < 1 || limit > MAX_FEATURED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El parámetro 'limit' debe estar entre 1 y 20");
        }
        Map<String, Long> loansByBook = loanRepository.findAll().stream()
                .filter(loan -> loan.getBookId() != null)
                .collect(Collectors.groupingBy(Loan::getBookId, Collectors.counting()));

        Comparator<FeaturedBookResponse> byPopularity = Comparator
                .comparingLong(FeaturedBookResponse::timesLoaned).reversed()
                .thenComparing(FeaturedBookResponse::title, String.CASE_INSENSITIVE_ORDER);

        return bookRepository.findByActiveTrue().stream()
                .map(book -> FeaturedBookResponse.from(book, loansByBook.getOrDefault(book.getId(), 0L)))
                .sorted(byPopularity)
                .limit(limit)
                .toList();
    }

    private BookResponse toResponse(Book book) {
        long total = copyRepository.countByBookId(book.getId());
        long available = copyRepository.countByBookIdAndStatus(book.getId(), CopyStatus.AVAILABLE);
        return BookResponse.from(book, total, available);
    }
}
