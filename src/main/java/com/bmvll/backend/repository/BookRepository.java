package com.bmvll.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.bmvll.backend.model.Book;

public interface BookRepository extends MongoRepository<Book, String> {
    List<Book> findByActiveTrue();
    List<Book> findByActiveTrueAndTitleContainingIgnoreCase(String title);
    boolean existsByIsbn(String isbn);

    boolean existsByTitleIgnoreCase(String title);

    Optional<Book> findFirstByTitleIgnoreCase(String title);
}
