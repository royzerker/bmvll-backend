package com.bmvll.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.bmvll.backend.dto.BookResponse;
import com.bmvll.backend.dto.FeaturedBookResponse;
import com.bmvll.backend.model.Book;
import com.bmvll.backend.model.CopyStatus;
import com.bmvll.backend.model.Loan;
import com.bmvll.backend.repository.BookRepository;
import com.bmvll.backend.repository.CopyRepository;
import com.bmvll.backend.repository.LoanRepository;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private CopyRepository copyRepository;

    @Mock
    private LoanRepository loanRepository;

    @InjectMocks
    private BookService bookService;

    @Test
    void searchByTitle_devuelveLibrosConDisponibilidad() {
        Book book = Book.builder().id("b1").title("Cien años de soledad").active(true).build();
        when(bookRepository.findByActiveTrueAndTitleContainingIgnoreCase("cien"))
                .thenReturn(List.of(book));
        when(copyRepository.countByBookId("b1")).thenReturn(3L);
        when(copyRepository.countByBookIdAndStatus("b1", CopyStatus.AVAILABLE)).thenReturn(2L);

        List<BookResponse> result = bookService.searchByTitle("  cien ");

        assertEquals(1, result.size());
        assertEquals("Cien años de soledad", result.get(0).title());
        assertEquals(3L, result.get(0).totalCopies());
        assertEquals(2L, result.get(0).availableCopies());
    }

    @Test
    void searchByTitle_tituloVacio_lanzaBadRequest() {
        assertThrows(ResponseStatusException.class, () -> bookService.searchByTitle("   "));
    }

    @Test
    void findById_sinPortada_usaOpenLibraryPorIsbn() {
        Book book = Book.builder().id("b1").isbn("978-84-376-0494-X").coverUrl(" ").active(true).build();
        when(bookRepository.findById("b1")).thenReturn(Optional.of(book));

        BookResponse result = bookService.findById("b1");

        assertEquals("https://covers.openlibrary.org/b/isbn/978843760494X-M.jpg?default=false", result.coverUrl());
    }

    @Test
    void findById_conPortada_devuelveLaGuardada() {
        Book book = Book.builder().id("b1").isbn("9788437604947").coverUrl("https://img.test/a.jpg").active(true)
                .build();
        when(bookRepository.findById("b1")).thenReturn(Optional.of(book));

        assertEquals("https://img.test/a.jpg", bookService.findById("b1").coverUrl());
    }

    @Test
    void updateCover_libroInactivo_lanzaNotFound() {
        Book book = Book.builder().id("b1").active(false).build();
        when(bookRepository.findById("b1")).thenReturn(Optional.of(book));

        assertThrows(ResponseStatusException.class,
                () -> bookService.updateCover("b1", "https://img.test/a.jpg"));
    }

    @Test
    void findFeatured_ordenaPorPrestamosYTitulo() {
        when(loanRepository.findAll()).thenReturn(List.of(
                Loan.builder().bookId("b3").build(),
                Loan.builder().bookId("b3").build(),
                Loan.builder().bookId("b2").build()));
        when(bookRepository.findByActiveTrue()).thenReturn(List.of(
                Book.builder().id("b1").title("Aura").build(),
                Book.builder().id("b2").title("Rayuela").build(),
                Book.builder().id("b3").title("Trilce").build()));

        List<FeaturedBookResponse> result = bookService.findFeatured(2);

        assertEquals(List.of("b3", "b2"), result.stream().map(FeaturedBookResponse::bookId).toList());
        assertEquals(2L, result.get(0).timesLoaned());
    }

    @Test
    void findFeatured_sinPrestamos_devuelvePorTitulo() {
        when(loanRepository.findAll()).thenReturn(List.of());
        when(bookRepository.findByActiveTrue()).thenReturn(List.of(
                Book.builder().id("b2").title("Rayuela").build(),
                Book.builder().id("b1").title("Aura").build()));

        List<FeaturedBookResponse> result = bookService.findFeatured(6);

        assertEquals(List.of("b1", "b2"), result.stream().map(FeaturedBookResponse::bookId).toList());
        assertEquals(0L, result.get(0).timesLoaned());
    }

    @Test
    void findFeatured_limiteFueraDeRango_lanzaBadRequest() {
        assertThrows(ResponseStatusException.class, () -> bookService.findFeatured(0));
        assertThrows(ResponseStatusException.class, () -> bookService.findFeatured(21));
    }
}
