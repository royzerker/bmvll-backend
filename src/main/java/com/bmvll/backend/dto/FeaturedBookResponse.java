package com.bmvll.backend.dto;

import java.util.List;

import com.bmvll.backend.model.Book;

public record FeaturedBookResponse(
        String bookId,
        String title,
        List<String> authors,
        String coverUrl,
        long timesLoaned) {

    public static FeaturedBookResponse from(Book book, long timesLoaned) {
        return new FeaturedBookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthors(),
                BookResponse.resolveCoverUrl(book),
                timesLoaned);
    }
}
