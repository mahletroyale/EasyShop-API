package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Product;
import org.yearup.models.StockAlert;
import org.yearup.repository.ProductRepository;
import org.yearup.repository.StockAlertRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StockAlertServiceTest
{
    private final StockAlertRepository alertRepository =
            mock(StockAlertRepository.class);

    private final ProductRepository productRepository =
            mock(ProductRepository.class);

    private final StockAlertService service =
            new StockAlertService(alertRepository, productRepository);

    @Test
    void subscribe_shouldRejectProductsAlreadyInStock()
    {
        // Arrange: Create a product that is currently available
        Product product = new Product();
        product.setStock(10);

        when(productRepository.findByIdForUpdate(3))
                .thenReturn(Optional.of(product));

        // Act: Attempt to subscribe to an available product
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.subscribe(4, 3));

        // Assert: Verify that the subscription is rejected
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void getAlerts_shouldDetectRestockedProducts()
    {
        // Arrange: Simulate a product that has been restocked
        Product product = new Product();
        product.setProductId(3);
        product.setStock(100);

        StockAlert alert = new StockAlert(4, 3);

        when(alertRepository.findByUserIdOrderByCreatedAtDesc(4))
                .thenReturn(List.of(alert));

        when(productRepository.findAllById(List.of(3)))
                .thenReturn(List.of(product));

        // Act: Retrieve the customer's notifications
        List<StockAlert> results = service.getAlerts(4);

        // Assert: Verify that the notification has been triggered
        assertTrue(results.get(0).isAvailable());
        assertNotNull(results.get(0).getAvailableAt());
    }

    @Test
    void unsubscribe_shouldProtectOtherCustomersNotifications()
    {
        // Arrange: Simulate a notification that does not belong to the customer
        when(alertRepository.findByAlertIdAndUserId(1, 4))
                .thenReturn(Optional.empty());

        // Act: Attempt to delete another customer's notification
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.unsubscribe(4, 1));

        // Assert: Verify that the unauthorized deletion is prevented
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(alertRepository, never()).delete(any(StockAlert.class));
    }
}
