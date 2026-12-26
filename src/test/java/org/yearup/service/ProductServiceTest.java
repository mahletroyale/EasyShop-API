package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;
import java.util.Optional;


import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceTest
{
    @Test
    void search_shouldReturnFeaturedAndNonFeaturedProducts()
    {
        // Arrange
        ProductRepository repository = mock(ProductRepository.class);
        ProductService service = new ProductService(repository);

        Product featured = new Product();
        featured.setProductId(1);
        featured.setFeatured(true);

        Product nonFeatured = new Product();
        nonFeatured.setProductId(2);
        nonFeatured.setFeatured(false);

        when(repository.findAll())
                .thenReturn(List.of(featured, nonFeatured));

        // Act
        List<Product> results = service.search(null, null, null, null);

        // Assert
        assertEquals(2, results.size());
        assertTrue(results.contains(featured));
        assertTrue(results.contains(nonFeatured));
    }
    @Test
    void update_shouldSaveStockQuantity()
    {
        // Arrange
        ProductRepository repository = mock(ProductRepository.class);
        ProductService service = new ProductService(repository);

        Product existing = new Product();
        existing.setProductId(1);
        existing.setStock(50);

        Product updated = new Product();
        updated.setStock(100);

        when(repository.findById(1))
                .thenReturn(Optional.of(existing));

        when(repository.save(existing))
                .thenReturn(existing);

        // Act
        Product result = service.update(1, updated);

        // Assert
        assertEquals(100, result.getStock());
        assertEquals(1, result.getProductId());

        verify(repository).save(existing);
    }
}
