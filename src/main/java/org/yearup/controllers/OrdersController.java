package org.yearup.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.models.Order;
import org.yearup.service.OrderService;
import org.yearup.service.UserService;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/orders")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class OrdersController
{
    private final OrderService orderService;
    private final UserService userService;

    // Inject the services needed to process the customer's order
    public OrdersController(OrderService orderService,
                            UserService userService)
    {
        this.orderService = orderService;
        this.userService = userService;
    }

    // Convert the logged-in customer's shopping cart into an order
    @PostMapping
    public ResponseEntity<Order> checkout(Principal principal)
    {
        // Identify the customer using their authenticated username
        int userId = userService.getIdByUsername(principal.getName());

        Order order = orderService.checkout(userId);

        // Return the newly created order and its details
        return ResponseEntity.status(HttpStatus.CREATED).body(order);
    }
    // Retrieve the logged-in customer's complete order history
    @GetMapping
    public List<Order> getOrders(Principal principal)
    {
        int userId = userService.getIdByUsername(principal.getName());

        return orderService.getOrdersByUserId(userId);
    }

    // Retrieve a specific order and its receipt information
    @GetMapping("/{orderId}")
    public Order getOrderById(Principal principal,
                              @PathVariable int orderId)
    {
        int userId = userService.getIdByUsername(principal.getName());

        return orderService.getOrderById(userId, orderId);
    }
}
