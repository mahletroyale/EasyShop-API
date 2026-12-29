package org.yearup.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Order;
import org.yearup.models.OrderLineItem;
import org.yearup.models.Product;
import org.yearup.models.ReturnRequest;
import org.yearup.repository.ReturnRequestRepository;
import org.yearup.repository.OrderLineItemRepository;
import org.yearup.repository.ProductRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReturnRequestServiceTest
{
    private ReturnRequestRepository repository;
    private OrderService orderService;
    private OrderLineItemRepository orderLineItemRepository;
    private ProductRepository productRepository;
    private ReturnRequestService service;

    @BeforeEach
    void setUp()
    {
        repository = mock(ReturnRequestRepository.class);
        orderService = mock(OrderService.class);
        orderLineItemRepository = mock(OrderLineItemRepository.class);
        productRepository = mock(ProductRepository.class);

        service = new ReturnRequestService(
                repository,
                orderService,
                orderLineItemRepository,
                productRepository);
    }

    @Test
    void return_shouldRejectExpiredOrders()
    {
        // Arrange: Simulate an order placed 31 days ago
        Order order = new Order();

        ReflectionTestUtils.setField(
                order, "date", LocalDateTime.now().minusDays(31));

        when(orderService.getOrderById(4, 1))
                .thenReturn(order);

        // Act: Attempt to return an item after the deadline
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.createReturn(
                        4, 1, 1, "Changed my mind."));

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

        // Assert: Verify return eligibility
        assertTrue(order.isWithinReturnWindow());
    }

    @Test
    void approval_shouldRecordRefundAndNotification()
    {
        // Arrange: Create a pending return request
        ReturnRequest request =
                new ReturnRequest(7, "Changed my mind.");

        OrderLineItem item = mock(OrderLineItem.class);

        when(repository.findByIdForUpdate(1))
                .thenReturn(Optional.of(request));

        when(orderLineItemRepository.findById(7))
                .thenReturn(Optional.of(item));

        when(item.getLineTotal())
                .thenReturn(new BigDecimal("149.98"));

        when(repository.save(request))
                .thenReturn(request);

        assertFalse(request.isNotificationUnread());

        // Act: Approve the return
        ReturnRequest result = service.updateStatus(1, "APPROVED");

        // Assert: Verify the original purchase amount was refunded
        assertEquals("APPROVED", result.getStatus());

        assertEquals(new BigDecimal("149.98"),
                result.getRefundAmount());

        assertEquals("REFUNDED", result.getRefundStatus());

        assertNotNull(result.getRefundedAt());
        assertNotNull(result.getReviewedAt());

        assertTrue(result.isNotificationUnread());

        verify(repository).save(request);
        verifyNoInteractions(productRepository);
    }

    @Test
    void rejection_shouldNotifyCustomerWithoutRefund()
    {
        // Arrange: Create a pending return request
        ReturnRequest request =
                new ReturnRequest(7, "No longer needed.");

        when(repository.findByIdForUpdate(1))
                .thenReturn(Optional.of(request));

        when(repository.save(request))
                .thenReturn(request);

        // Act: Reject the return
        ReturnRequest result = service.updateStatus(1, "REJECTED");

        // Assert: Verify that no refund was issued
        assertEquals("REJECTED", result.getStatus());
        assertNull(result.getRefundAmount());
        assertNull(result.getRefundedAt());

        assertEquals("NOT_REFUNDED", result.getRefundStatus());

        assertNotNull(result.getReviewedAt());
        assertTrue(result.isNotificationUnread());

        verifyNoInteractions(orderLineItemRepository);
    }

    @Test
    void return_shouldRejectDuplicateApproval()
    {
        // Arrange: Simulate an already approved return
        ReturnRequest request =
                new ReturnRequest(7, "Changed my mind.");

        request.setStatus("APPROVED");
        request.recordRefund(new BigDecimal("149.98"));
        request.markReviewed();

        when(repository.findByIdForUpdate(1))
                .thenReturn(Optional.of(request));

        // Act: Attempt to approve the same return again
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateStatus(1, "APPROVED"));

        // Assert: Verify that the duplicate refund is prevented
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(repository, never()).save(any(ReturnRequest.class));

        verifyNoInteractions(orderLineItemRepository);
    }

    @Test
    void notification_shouldBeMarkedAsReadByCustomer()
    {
        // Arrange: Create an unread return notification
        ReturnRequest request =
                new ReturnRequest(7, "Changed my mind.");

        request.setStatus("REJECTED");
        request.markReviewed();

        OrderLineItem item = mock(OrderLineItem.class);

        when(repository.findByIdForUpdate(1))
                .thenReturn(Optional.of(request));

        when(orderLineItemRepository.findById(7))
                .thenReturn(Optional.of(item));

        when(item.getOrderId()).thenReturn(10);

        when(orderService.getOrderById(4, 10))
                .thenReturn(new Order());

        assertTrue(request.isNotificationUnread());

        // Act: Mark the notification as read
        service.markNotificationRead(4, 1);

        // Assert: Verify ownership and the updated notification status
        assertFalse(request.isNotificationUnread());

        assertNotNull(request.getNotificationReadAt());

        verify(orderService).getOrderById(4, 10);
        verify(repository).save(request);
    }

    @Test
    void notification_shouldRejectAccessByAnotherCustomer()
    {
        // Arrange: Simulate an unauthorized customer
        ReturnRequest request =
                new ReturnRequest(7, "Changed my mind.");

        request.setStatus("REJECTED");
        request.markReviewed();

        OrderLineItem item = mock(OrderLineItem.class);

        when(repository.findByIdForUpdate(1))
                .thenReturn(Optional.of(request));

        when(orderLineItemRepository.findById(7))
                .thenReturn(Optional.of(item));

        when(item.getOrderId()).thenReturn(10);

        when(orderService.getOrderById(5, 10))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found."));

        // Act: Attempt to read another customer's notification
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.markNotificationRead(5, 1));

        // Assert: Verify the request remains unread
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        assertTrue(request.isNotificationUnread());
        assertNull(request.getNotificationReadAt());

        verify(repository, never()).save(any(ReturnRequest.class));
    }

    @Test
    void returns_shouldIncludeProductDetails()
    {
        // Arrange: Create a return associated with a purchased product
        ReturnRequest request =
                new ReturnRequest(7, "Changed my mind.");

        OrderLineItem item = mock(OrderLineItem.class);
        Product product = mock(Product.class);

        when(repository.findAllByOrderByRequestDateDesc())
                .thenReturn(List.of(request));

        when(orderLineItemRepository.findAllById(List.of(7)))
                .thenReturn(List.of(item));

        when(item.getOrderLineItemId()).thenReturn(7);
        when(item.getProductId()).thenReturn(3);
        when(item.getQuantity()).thenReturn(2);

        when(item.getLineTotal())
                .thenReturn(new BigDecimal("199.98"));

        when(productRepository.findAllById(List.of(3)))
                .thenReturn(List.of(product));

        when(product.getProductId()).thenReturn(3);
        when(product.getName()).thenReturn("Headphones");

        when(product.getDescription())
                .thenReturn("Wireless headphones");

        when(product.getImageUrl())
                .thenReturn("headphones.jpg");

        // Act: Retrieve the administrator's return requests
        List<ReturnRequest> results = service.getAllReturns();

        // Assert: Verify that product details are included
        assertEquals(1, results.size());

        ReturnRequest result = results.get(0);

        assertEquals("Headphones", result.getProductName());

        assertEquals("Wireless headphones",
                result.getProductDescription());

        assertEquals("headphones.jpg", result.getProductImageUrl());

        assertEquals(2, result.getQuantity());

        assertEquals(new BigDecimal("199.98"),
                result.getOriginalAmount());
    }
}