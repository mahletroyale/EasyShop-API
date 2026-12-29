package org.yearup.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.ShoppingCart;
import org.yearup.service.ShoppingCartService;
import org.yearup.service.UserService;

import java.security.Principal;

@RestController
@RequestMapping("/cart")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class ShoppingCartController
{
    private final ShoppingCartService shoppingCartService;
    private final UserService userService;

    // Inject the services needed to manage the cart and identify the current user
    public ShoppingCartController(ShoppingCartService shoppingCartService,
                                  UserService userService)
    {
        this.shoppingCartService = shoppingCartService;
        this.userService = userService;
    }

    // Retrieve the shopping cart belonging to the logged-in user
    @GetMapping
    public ShoppingCart getCart(Principal principal)
    {
        return shoppingCartService.getByUserId(getUserId(principal));
    }

    // Add a product to the user's cart and return the updated cart
    @PostMapping("/products/{productId}")
    public ResponseEntity<ShoppingCart> addProduct(
            Principal principal, @PathVariable int productId)
    {
        ShoppingCart cart = shoppingCartService.addProduct(
                getUserId(principal), productId);

        return ResponseEntity.status(HttpStatus.CREATED).body(cart);
    }

    // Allow the customer to update the quantity of an existing product
    @PutMapping("/products/{productId}")
    public ShoppingCart updateQuantity(
            Principal principal,
            @PathVariable int productId,
            @RequestBody QuantityRequest request)
    {
        // Make sure a quantity was provided in the request
        if (request.quantity() == null)
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Quantity is required");
        }

        return shoppingCartService.updateQuantity(
                getUserId(principal), productId, request.quantity());
    }

    // Remove all products from the current user's shopping cart
    @DeleteMapping
    public ShoppingCart clearCart(Principal principal)
    {
        return shoppingCartService.clearCart(getUserId(principal));
    }

    // Retrieve the user ID from the authenticated username
    private int getUserId(Principal principal)
    {
        return userService.getIdByUsername(principal.getName());
    }

    // Only accept the quantity needed to update a cart item
    public record QuantityRequest(Integer quantity) {}
}