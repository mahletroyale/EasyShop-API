package org.yearup.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Order;
import org.yearup.models.OrderLineItem;
import org.yearup.models.ReturnRequest;
import org.yearup.repository.ReturnRequestRepository;

import java.util.List;

@Service
public class ReturnRequestService
{
    private final ReturnRequestRepository returnRequestRepository;
    private final OrderService orderService;

    public ReturnRequestService(ReturnRequestRepository returnRequestRepository,
                                OrderService orderService)
    {
        this.returnRequestRepository = returnRequestRepository;
        this.orderService = orderService;
    }

    @Transactional
    public ReturnRequest createReturn(int userId, int orderId,
                                      int orderLineItemId, String reason)
    {
        // Retrieve the order and verify that it belongs to the customer
        Order order = orderService.getOrderById(userId, orderId);

        // Make sure the customer is still within the 30-day return window
        if (!order.isWithinReturnWindow())
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The return window for this order has expired.");
        }

        // Verify that the selected item belongs to the original order
        boolean itemExists = order.getLineItems().stream()
                .anyMatch(item -> item.getOrderLineItemId() == orderLineItemId);

        if (!itemExists)
        {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "This item was not found in your order.");
        }

        // Make sure the customer provides a valid reason for the return
        if (reason == null || reason.isBlank() || reason.trim().length() > 500)
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please provide a return reason between 1 and 500 characters.");
        }

        // Prevent customers from submitting multiple returns for the same item
        if (returnRequestRepository.existsByOrderLineItemId(orderLineItemId))
        {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A return request already exists for this item.");
        }

        // Create and save the customer's return request
        ReturnRequest request = new ReturnRequest(orderLineItemId, reason.trim());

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

    @Transactional(readOnly = true)
    public List<ReturnRequest> getReturns(int userId)
    {
        // Retrieve the customer's purchased item IDs from their order history
        List<Integer> itemIds = orderService.getOrdersByUserId(userId)
                .stream()
                .flatMap(order -> order.getLineItems().stream())
                .map(OrderLineItem::getOrderLineItemId)
                .toList();

        // Return an empty list if the customer has no previous purchases
        if (itemIds.isEmpty())
        {
            return List.of();
        }

        // Retrieve only the return requests associated with this customer
        return returnRequestRepository.findByOrderLineItemIdIn(itemIds);
    }
    // Retrieve all return requests for the administrator to review
    @Transactional(readOnly = true)
    public List<ReturnRequest> getAllReturns()
    {
        return returnRequestRepository.findAllByOrderByRequestDateDesc();
    }

    // Allow administrators to approve or reject pending return requests
    @Transactional
    public ReturnRequest updateStatus(int returnId, String status)
    {
        // Make sure the administrator selects a valid return status
        if (!"APPROVED".equals(status) && !"REJECTED".equals(status))
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Return status must be APPROVED or REJECTED.");
        }

        // Retrieve and lock the return request before updating its status
        ReturnRequest request = returnRequestRepository
                .findByIdForUpdate(returnId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Return request not found."));

        // Prevent administrators from reviewing a request that has already been processed
        if (!"PENDING".equals(request.getStatus()))
        {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This return request has already been reviewed.");
        }

        // Update and save the administrator's decision
        request.setStatus(status);

        return returnRequestRepository.save(request);
    }
}
