package org.yearup.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Order;
import org.yearup.models.OrderLineItem;
import org.yearup.models.Product;
import org.yearup.models.ReturnRequest;
import org.yearup.repository.ReturnRequestRepository;
import org.yearup.repository.OrderLineItemRepository;
import org.yearup.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ReturnRequestService
{
    private final ReturnRequestRepository returnRequestRepository;
    private final OrderService orderService;
    private final OrderLineItemRepository orderLineItemRepository;
    private final ProductRepository productRepository;

    public ReturnRequestService(
            ReturnRequestRepository returnRequestRepository,
            OrderService orderService,
            OrderLineItemRepository orderLineItemRepository,
            ProductRepository productRepository)
    {
        this.returnRequestRepository = returnRequestRepository;
        this.orderService = orderService;
        this.orderLineItemRepository = orderLineItemRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public ReturnRequest createReturn(int userId, int orderId,
                                      int orderLineItemId, String reason)
    {
        // Verify that the order belongs to the customer
        Order order = orderService.getOrderById(userId, orderId);

        // Verify the 30-day return window
        if (!order.isWithinReturnWindow())
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The return window for this order has expired.");
        }

        // Verify that the selected item belongs to the order
        boolean itemExists = order.getLineItems().stream()
                .anyMatch(item ->
                        item.getOrderLineItemId() == orderLineItemId);

        if (!itemExists)
        {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "This item was not found in your order.");
        }

        // Validate the return reason
        if (reason == null || reason.isBlank()
                || reason.trim().length() > 500)
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please provide a return reason between 1 and 500 characters.");
        }

        // Prevent duplicate return requests
        if (returnRequestRepository
                .existsByOrderLineItemId(orderLineItemId))
        {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A return request already exists for this item.");
        }

        ReturnRequest request =
                new ReturnRequest(orderLineItemId, reason.trim());

        try
        {
            return returnRequestRepository.saveAndFlush(request);
        }
        catch (DataIntegrityViolationException exception)
        {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The return request conflicts with existing records.");
        }
    }

    // Retrieve return requests belonging to the customer
    @Transactional(readOnly = true)
    public List<ReturnRequest> getReturns(int userId)
    {
        List<Integer> itemIds = orderService.getOrdersByUserId(userId)
                .stream()
                .flatMap(order -> order.getLineItems().stream())
                .map(OrderLineItem::getOrderLineItemId)
                .toList();

        if (itemIds.isEmpty())
        {
            return List.of();
        }

        List<ReturnRequest> requests =
                returnRequestRepository.findByOrderLineItemIdIn(itemIds);

        return addProductDetails(requests);
    }

    // Retrieve all return requests for the administrator
    @Transactional(readOnly = true)
    public List<ReturnRequest> getAllReturns()
    {
        List<ReturnRequest> requests =
                returnRequestRepository.findAllByOrderByRequestDateDesc();

        return addProductDetails(requests);
    }

    // Retrieve product details for each return request
    private List<ReturnRequest> addProductDetails(
            List<ReturnRequest> requests)
    {
        if (requests.isEmpty())
        {
            return requests;
        }

        List<Integer> itemIds = requests.stream()
                .map(ReturnRequest::getOrderLineItemId)
                .distinct()
                .toList();

        Map<Integer, OrderLineItem> items =
                orderLineItemRepository.findAllById(itemIds)
                        .stream()
                        .collect(Collectors.toMap(
                                OrderLineItem::getOrderLineItemId,
                                item -> item));

        List<Integer> productIds = items.values().stream()
                .map(OrderLineItem::getProductId)
                .distinct()
                .toList();

        Map<Integer, Product> products =
                productRepository.findAllById(productIds)
                        .stream()
                        .collect(Collectors.toMap(
                                Product::getProductId,
                                product -> product));

        for (ReturnRequest request : requests)
        {
            OrderLineItem item =
                    items.get(request.getOrderLineItemId());

            if (item != null)
            {
                Product product = products.get(item.getProductId());

                request.setProductDetails(item, product);
            }
        }

        return requests;
    }

    // Approve or reject a return request
    @Transactional
    public ReturnRequest updateStatus(int returnId, String status)
    {
        if (!"APPROVED".equals(status)
                && !"REJECTED".equals(status))
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Return status must be APPROVED or REJECTED.");
        }

        // Lock the return request to prevent duplicate processing
        ReturnRequest request = returnRequestRepository
                .findByIdForUpdate(returnId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Return request not found."));

        if (!"PENDING".equals(request.getStatus()))
        {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This return request has already been reviewed.");
        }

        // Automatically record a simulated refund when approved
        if ("APPROVED".equals(status))
        {
            if (request.getRefundedAt() != null
                    || request.getRefundAmount() != null)
            {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This item has already been refunded.");
            }

            OrderLineItem item = orderLineItemRepository
                    .findById(request.getOrderLineItemId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Original purchased item not found."));

            BigDecimal refundAmount = item.getLineTotal();

            if (refundAmount == null || refundAmount.signum() < 0)
            {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Unable to calculate a valid refund amount.");
            }

            request.recordRefund(refundAmount);
        }

        // Update the status and generate an unread notification
        request.setStatus(status);
        request.markReviewed();

        return returnRequestRepository.save(request);
    }

    // Allow customers to mark their return notifications as read
    @Transactional
    public void markNotificationRead(int userId, int returnId)
    {
        ReturnRequest request = returnRequestRepository
                .findByIdForUpdate(returnId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Return request not found."));

        OrderLineItem item = orderLineItemRepository
                .findById(request.getOrderLineItemId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order item not found."));

        // Verify that the return belongs to the authenticated customer
        orderService.getOrderById(userId, item.getOrderId());

        request.markNotificationRead();

        returnRequestRepository.save(request);
    }
}