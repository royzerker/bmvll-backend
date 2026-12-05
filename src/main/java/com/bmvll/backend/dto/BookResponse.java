package com.bmvll.backend.dto;

import java.util.List;

import com.bmvll.backend.model.Book;

public record BookResponse(
        String id,
        String title,
        List<String> authors,
        String isbn,
        String categoryId,
        String publisher,
        Integer publicationYear,
        String language,
        String synopsis,
        long totalCopies,
        long availableCopies,
        String coverUrl) {

    public static BookResponse from(Book book, long totalCopies, long availableCopies) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthors(),
                book.getIsbn(),
                book.getCategoryId(),
                book.getPublisher(),
                book.getPublicationYear(),
                book.getLanguage(),
                book.getSynopsis(),
                totalCopies,
                availableCopies,
                resolveCoverUrl(book));
    }

    /** Falls back to Open Library so books without an uploaded cover still show one. */
    static String resolveCoverUrl(Book book) {
        if (book.getCoverUrl() != null && !book.getCoverUrl().isBlank()) {
            return book.getCoverUrl();
        }
        String isbn = book.getIsbn() == null ? "" : book.getIsbn().replaceAll("[^0-9Xx]", "");
        return isbn.isEmpty() ? null : "https://covers.openlibrary.org/b/isbn/" + isbn + "-M.jpg?default=false";
    }
}
