package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;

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
}