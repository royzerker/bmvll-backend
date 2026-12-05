package com.bmvll.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bmvll.backend.dto.BookRequest;
import com.bmvll.backend.dto.BookResponse;
import com.bmvll.backend.dto.CoverRequest;
import com.bmvll.backend.dto.FeaturedBookResponse;
import com.bmvll.backend.service.BookService;

import jakarta.validation.Valid;

/** GET público (ver SecurityConfig) — catálogo visible sin login. POST/PATCH/DELETE requieren ADMIN/LIBRARIAN. */
@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @PostMapping
    public ResponseEntity<BookResponse> create(@Valid @RequestBody BookRequest request) {
        var created = bookService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<BookResponse> list() {
        return bookService.findAll();
    }

    @GetMapping("/search")
    public List<BookResponse> search(@RequestParam String title) {
        return bookService.searchByTitle(title);
    }

    @GetMapping("/featured")
    public List<FeaturedBookResponse> featured(@RequestParam(defaultValue = "6") int limit) {
        return bookService.findFeatured(limit);
    }

    @GetMapping("/{id}")
    public BookResponse get(@PathVariable String id) {
        return bookService.findById(id);
    }

    @PatchMapping("/{id}/cover")
    public BookResponse updateCover(@PathVariable String id, @Valid @RequestBody CoverRequest request) {
        return bookService.updateCover(id, request.coverUrl());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        bookService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
