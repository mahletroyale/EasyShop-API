package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Order;
import org.yearup.repository.ReturnRequestRepository;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReturnRequestServiceTest
{
    @Test
    void return_shouldRejectExpiredOrders()
    {
        // Arrange: Simulate an order placed 31 days ago
        ReturnRequestRepository repository = mock(ReturnRequestRepository.class);
        OrderService orderService = mock(OrderService.class);

        ReturnRequestService service =
                new ReturnRequestService(repository, orderService);

        Order order = new Order();

        ReflectionTestUtils.setField(
                order, "date", LocalDateTime.now().minusDays(31));

        when(orderService.getOrderById(4, 1)).thenReturn(order);

        // Act: Attempt to return an item after the deadline
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createReturn(4, 1, 1, "Changed my mind."));

        // Assert: Verify that the expired return is rejected
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(repository);
    }

    @Test
    void return_shouldRemainEligibleOnDayThirty()
    {
        // Arrange: Simulate an order placed exactly 30 days ago
        Order order = new Order();

        ReflectionTestUtils.setField(
                order, "date", LocalDateTime.now().minusDays(30));

        // Assert: Verify that the customer can still request a return
        assertTrue(order.isWithinReturnWindow());
    }
}
