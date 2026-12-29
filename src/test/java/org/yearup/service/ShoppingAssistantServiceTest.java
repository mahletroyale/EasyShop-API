package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShoppingAssistantServiceTest
{
    private final ProductRepository repository =
            mock(ProductRepository.class);

    private final OllamaClient ollamaClient =
            mock(OllamaClient.class);

    private final ShoppingAssistantService service =
            new ShoppingAssistantService(repository, ollamaClient);

    @Test
    void ask_shouldProvideActualCatalogInformation()
    {
        // Arrange: Create a sample product with verified inventory information
        Product product = new Product();
        product.setProductId(1);
        product.setName("Smartphone");
        product.setPrice(new BigDecimal("499.99"));
        product.setStock(49);

        when(repository.findAll()).thenReturn(List.of(product));

        when(ollamaClient.generate(anyString(), anyString()))
                .thenReturn("The smartphone costs $499.99.");

        // Act: Ask the shopping assistant about the product
        var response = service.ask("How much is this smartphone?", 1);

        // Assert: Verify that actual product information was supplied to the AI
        ArgumentCaptor<String> context = ArgumentCaptor.forClass(String.class);

        verify(ollamaClient).generate(anyString(), context.capture());

        assertTrue(context.getValue().contains("Price: $499.99"));
        assertTrue(context.getValue().contains("Stock: 49"));
        assertEquals(1, response.catalogContext().size());
        assertEquals("The smartphone costs $499.99.", response.answer());
    }

    @Test
    void ask_shouldRejectEmptyQuestions()
    {
        // Act: Submit an empty question
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.ask(" ", null));

        // Assert: Verify that invalid questions never reach the AI
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(repository, ollamaClient);
    }

    @Test
    void ask_shouldRejectNonexistentProducts()
    {
        // Arrange: Simulate an empty product catalog
        when(repository.findAll()).thenReturn(List.of());

        // Act: Ask about a product that does not exist
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.ask("Is this available?", 99999));

        // Assert: Verify that the AI is not asked about an invalid product
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verifyNoInteractions(ollamaClient);
    }
}
