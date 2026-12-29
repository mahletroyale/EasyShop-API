package org.yearup.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.ReturnRequest;
import org.yearup.service.ReturnRequestService;
import org.yearup.service.UserService;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/returns")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class ReturnRequestsController
{
    private final ReturnRequestService returnRequestService;
    private final UserService userService;

    public ReturnRequestsController(ReturnRequestService returnRequestService,
                                    UserService userService)
    {
        this.returnRequestService = returnRequestService;
        this.userService = userService;
    }

    // Allow customers to submit a return request for a purchased item
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReturnRequest createReturn(Principal principal,
                                      @RequestBody ReturnDetails details)
    {
        if (details.orderId() <= 0 || details.orderLineItemId() <= 0)
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid order and order item are required.");
        }

        // Identify the customer using their authenticated account
        int userId = userService.getIdByUsername(principal.getName());

        return returnRequestService.createReturn(
                userId,
                details.orderId(),
                details.orderLineItemId(),
                details.reason());
    }

    // Allow customers to view their previous return requests
    @GetMapping
    public List<ReturnRequest> getReturns(Principal principal)
    {
        int userId = userService.getIdByUsername(principal.getName());

        return returnRequestService.getReturns(userId);
    }

    // Define the information required when submitting a return request
    public record ReturnDetails(int orderId, int orderLineItemId, String reason)
    {
    }
    // Allow administrators to view all customer return requests
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ReturnRequest> getAllReturns()
    {
        return returnRequestService.getAllReturns();
    }

    // Restrict return approval and rejection to administrators
    @PutMapping("/{returnId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ReturnRequest updateStatus(@PathVariable int returnId,
                                      @RequestBody ReturnStatus details)
    {
        return returnRequestService.updateStatus(returnId, details.status());
    }

    // Define the information required to update a return status
    public record ReturnStatus(String status)
    {
    }
    @PutMapping("/{returnId}/notification/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markNotificationRead(
            Principal principal,
            @PathVariable int returnId)
    {
        int userId = userService.getIdByUsername(
                principal.getName());

        returnRequestService.markNotificationRead(
                userId, returnId);
    }
}
