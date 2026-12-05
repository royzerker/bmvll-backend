package com.bmvll.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.bmvll.backend.dto.CategoryRequest;
import com.bmvll.backend.model.Category;
import com.bmvll.backend.repository.CategoryRepository;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void findAll_devuelveSoloCategoriasActivas() {
        Category novela = new Category("c1", "Novela", "Narrativa", true);
        when(categoryRepository.findByActiveTrue()).thenReturn(List.of(novela));

        List<Category> result = categoryService.findAll();

        assertEquals(List.of(novela), result);
    }

    @Test
    void findById_noExiste_lanzaNotFound() {
        when(categoryRepository.findById("x")).thenReturn(Optional.empty());

        var ex = assertThrows(ResponseStatusException.class, () -> categoryService.findById("x"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void create_guardaCategoriaActivaYSinEspaciosEnElNombre() {
        when(categoryRepository.existsByNameIgnoreCase("Novela")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category created = categoryService.create(new CategoryRequest("  Novela ", "Narrativa"));

        assertEquals("Novela", created.getName());
        assertEquals("Narrativa", created.getDescription());
        assertTrue(created.isActive());
    }

    @Test
    void create_nombreDuplicado_lanzaConflict() {
        when(categoryRepository.existsByNameIgnoreCase("Novela")).thenReturn(true);

        var ex = assertThrows(ResponseStatusException.class,
                () -> categoryService.create(new CategoryRequest("Novela", null)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void update_actualizaNombreYDescripcion() {
        Category existing = new Category("c1", "Novela", "Narrativa", true);
        when(categoryRepository.findById("c1")).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Cuento", "c1")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        Category updated = categoryService.update("c1", new CategoryRequest(" Cuento ", "Relatos breves"));

        assertEquals("Cuento", updated.getName());
        assertEquals("Relatos breves", updated.getDescription());
    }

    @Test
    void update_nombreDeOtraCategoria_lanzaConflict() {
        Category existing = new Category("c1", "Novela", "Narrativa", true);
        when(categoryRepository.findById("c1")).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Poesía", "c1")).thenReturn(true);

        var ex = assertThrows(ResponseStatusException.class,
                () -> categoryService.update("c1", new CategoryRequest("Poesía", null)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void delete_desactivaLaCategoriaSinEliminarla() {
        Category existing = new Category("c1", "Novela", "Narrativa", true);
        when(categoryRepository.findById("c1")).thenReturn(Optional.of(existing));

        categoryService.delete("c1");

        assertFalse(existing.isActive());
        verify(categoryRepository).save(existing);
        verify(categoryRepository, never()).deleteById(any());
    }
}