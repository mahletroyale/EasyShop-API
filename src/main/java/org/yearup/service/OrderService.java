package org.yearup.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.*;
import org.yearup.repository.*;

import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService
{
    private final OrderRepository orderRepository;
    private final OrderLineItemRepository orderLineItemRepository;
    private final ShoppingCartRepository shoppingCartRepository;
    private final ProductRepository productRepository;
    private final ProfileService profileService;

    public OrderService(OrderRepository orderRepository,
                        OrderLineItemRepository orderLineItemRepository,
                        ShoppingCartRepository shoppingCartRepository,
                        ProductRepository productRepository,
                        ProfileService profileService)
    {
        this.orderRepository = orderRepository;
        this.orderLineItemRepository = orderLineItemRepository;
        this.shoppingCartRepository = shoppingCartRepository;
        this.productRepository = productRepository;
        this.profileService = profileService;
    }

    // Process the entire checkout as one transaction
    @Transactional
    public Order checkout(int userId)
    {
        // Retrieve and lock the user's existing shopping cart items
        List<CartItem> cartItems =
                shoppingCartRepository.findByUserIdForCheckout(userId);

        // Prevent a customer from placing an order with an empty cart
        if (cartItems.isEmpty())
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Shopping cart is empty");
        }

        // Retrieve the customer's saved shipping information
        Profile profile = profileService.getByUserId(userId);

        // Create and save the order to generate an order ID
        Order order = orderRepository.save(new Order(userId, profile));

        List<OrderLineItem> lineItems = new ArrayList<>();

        // Convert each shopping cart item into an order line item
        for (CartItem item : cartItems)
        {
            // Lock the product so another checkout cannot update its stock simultaneously
            Product product = productRepository
                    .findByIdForUpdate(item.getProductId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Product not found"));

            // Double-check the available inventory before completing the purchase
            if (item.getQuantity() <= 0 ||
                    item.getQuantity() > product.getStock())
            {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient stock for " + product.getName());
            }

            // Save the product's price and quantity at the time of purchase
            OrderLineItem lineItem = new OrderLineItem(
                    order.getOrderId(), product, item.getQuantity());

            lineItems.add(orderLineItemRepository.save(lineItem));

            // Subtract the purchased quantity from the available inventory
            product.setStock(product.getStock() - item.getQuantity());

            productRepository.save(product);
        }

        // Remove the purchased items once the order has been processed
        shoppingCartRepository.deleteAll(cartItems);

        // Include the purchased products in the order response
        order.setLineItems(lineItems);

        return order;
    }
}
