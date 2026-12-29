package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.yearup.models.OrderLineItem;
import org.yearup.repository.OrderLineItemRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MarketBasketServiceTest
{
    private final OrderLineItemRepository repository =
            mock(OrderLineItemRepository.class);

    private final MarketBasketService service =
            new MarketBasketService(repository);

    @Test
    void analyze_shouldCalculateAssociationMetricsCorrectly()
    {
        // Arrange: Simulate five orders with different purchasing patterns
        List<OrderLineItem> purchases = List.of(
                createItem(1, 1),
                createItem(1, 3),
                createItem(2, 1),
                createItem(2, 3),
                createItem(3, 1),
                createItem(4, 2),
                createItem(5, 3)
        );

        when(repository.findAll()).thenReturn(purchases);

        // Act: Analyze purchasing relationships for product 1
        List<MarketBasketService.BasketRule> results = service.analyze(1);

        // Assert: Verify the calculated support, confidence, and lift
        assertEquals(1, results.size());

        MarketBasketService.BasketRule rule = results.get(0);

        assertEquals(3, rule.productId());
        assertEquals(2, rule.pairCount());
        assertEquals(0.4, rule.support(), 0.0001);
        assertEquals(2.0 / 3.0, rule.confidence(), 0.0001);
        assertEquals(10.0 / 9.0, rule.lift(), 0.0001);
    }

    @Test
    void analyze_shouldHandleMissingPurchaseHistory()
    {
        // Arrange: Simulate a store without any completed orders
        when(repository.findAll()).thenReturn(List.of());

        // Act and assert: Verify that no unsupported recommendations are generated
        assertTrue(service.analyze(1).isEmpty());
    }

    @Test
    void analyze_shouldFilterWeakAssociations()
    {
        // Arrange: Simulate products purchased together only once
        List<OrderLineItem> purchases = List.of(
                createItem(1, 1),
                createItem(1, 3),
                createItem(2, 2),
                createItem(3, 4)
        );

        when(repository.findAll()).thenReturn(purchases);

        // Assert: Verify that insufficient purchasing evidence is excluded
        assertTrue(service.analyze(1).isEmpty());
    }

    // Create mock purchased items without modifying the actual database
    private OrderLineItem createItem(int orderId, int productId)
    {
        OrderLineItem item = mock(OrderLineItem.class);

        when(item.getOrderId()).thenReturn(orderId);
        when(item.getProductId()).thenReturn(productId);

        return item;
    }
}
