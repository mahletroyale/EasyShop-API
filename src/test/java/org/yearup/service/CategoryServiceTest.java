package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Category;
import org.yearup.repository.CategoryRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CategoryServiceTest
{
    private final CategoryRepository repository =
            mock(CategoryRepository.class);

    private final CategoryService service =
            new CategoryService(repository);

    @Test
    void getAllCategories_shouldReturnAllCategories()
    {
        Category category = new Category(1, "Electronics", "Devices");

        when(repository.findAll()).thenReturn(List.of(category));

        assertEquals(1, service.getAllCategories().size());
    }

    @Test
    void getById_shouldThrowExceptionWhenNotFound()
    {
        when(repository.findById(999))
                .thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> service.getById(999));
    }

    @Test
    void create_shouldSaveNewCategory()
    {
        Category category = new Category(0, "Books", "Reading");

        when(repository.save(category)).thenReturn(category);

        assertEquals("Books", service.create(category).getName());
        verify(repository).save(category);
    }

    @Test
    void update_shouldPreserveCategoryId()
    {
        Category existing = new Category(1, "Old", "Old description");
        Category updated = new Category(2, "New", "New description");

        when(repository.findById(1))
                .thenReturn(Optional.of(existing));

        when(repository.save(existing)).thenReturn(existing);

        Category result = service.update(1, updated);

        assertEquals(1, result.getCategoryId());
        assertEquals("New", result.getName());
        assertEquals("New description", result.getDescription());
    }

    @Test
    void delete_shouldRemoveExistingCategory()
    {
        Category category = new Category(1, "Books", "Reading");

        when(repository.findById(1))
                .thenReturn(Optional.of(category));

        service.delete(1);

        verify(repository).delete(category);
    }
}