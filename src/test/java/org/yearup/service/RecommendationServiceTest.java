package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecommendationServiceTest
{
    private final ProductRepository repository =
            mock(ProductRepository.class);

    private final MarketBasketService marketBasketService =
            mock(MarketBasketService.class);

    private final RecommendationService service =
            new RecommendationService(repository, marketBasketService);

    @Test
    void recommendations_shouldPrioritizeLearnedAssociations()
    {
        // Arrange: Simulate a learned association between two products
        Product smartphone = createProduct(1, "Smartphone", 50);
        Product camera = createProduct(5, "Digital Camera", 14);
        Product headphones = createProduct(3, "Headphones", 100);

        when(repository.findById(1)).thenReturn(Optional.of(smartphone));

        when(repository.findAll()).thenReturn(
                List.of(smartphone, camera, headphones));

        when(marketBasketService.analyze(1)).thenReturn(
                List.of(new MarketBasketService.BasketRule(
                        5, 3, 0.3, 0.75, 1.5)));

        // Act: Generate hybrid recommendations
        List<Product> results = service.getRecommendations(1, Set.of());

        // Assert: Verify that learned recommendations appear before curated suggestions
        assertEquals(2, results.size());
        assertEquals(5, results.get(0).getProductId());
        assertEquals(3, results.get(1).getProductId());
    }

    @Test
    void recommendations_shouldExcludeUnavailableAndCartProducts()
    {
        // Arrange: Simulate unavailable products and products already in the cart
        Product smartphone = createProduct(1, "Smartphone", 50);
        Product headphones = createProduct(3, "Headphones", 100);
        Product watch = createProduct(9, "Smart Watch", 20);
        Product tracker = createProduct(13, "Fitness Tracker", 0);

        when(repository.findById(1)).thenReturn(Optional.of(smartphone));

        when(repository.findAll()).thenReturn(
                List.of(smartphone, headphones, watch, tracker));

        when(marketBasketService.analyze(1)).thenReturn(List.of());

        // Act: Generate recommendations when headphones are already in the cart
        List<Product> results = service.getRecommendations(1, Set.of(3));

        // Assert: Verify that only the available watch is recommended
        assertEquals(1, results.size());
        assertEquals(9, results.get(0).getProductId());
    }

    // Create sample products for testing without using the actual database
    private Product createProduct(int id, String name, int stock)
    {
        Product product = new Product();

        product.setProductId(id);
        product.setName(name);
        product.setStock(stock);
        product.setPrice(new BigDecimal("99.99"));

        return product;
    }
}
