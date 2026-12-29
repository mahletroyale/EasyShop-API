package org.yearup.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.CartItem;
import org.yearup.models.Product;
import org.yearup.models.ShoppingCart;
import org.yearup.models.ShoppingCartItem;
import org.yearup.repository.ShoppingCartRepository;

@Service
public class ShoppingCartService
{
    private final ShoppingCartRepository shoppingCartRepository;
    private final ProductService productService;

    // Inject the dependencies needed to access cart and product information
    public ShoppingCartService(ShoppingCartRepository shoppingCartRepository,
                               ProductService productService)
    {
        this.shoppingCartRepository = shoppingCartRepository;
        this.productService = productService;
    }

    // Retrieve all the products that belong to a specific user's cart
    public ShoppingCart getByUserId(int userId)
    {
        ShoppingCart cart = new ShoppingCart();

        // Loop through the user's saved cart items in the database
        for (CartItem row : shoppingCartRepository.findByUserId(userId))
        {
            ShoppingCartItem item = new ShoppingCartItem();

            // Retrieve the full product details and its quantity in the cart
            item.setProduct(getProduct(row.getProductId()));
            item.setQuantity(row.getQuantity());

            cart.add(item);
        }

        return cart;
    }

    // Add a product to the user's shopping cart
    @Transactional
    public ShoppingCart addProduct(int userId, int productId)
    {
        Product product = getProduct(productId);

        // Check if the user already has this product in their cart
        CartItem item = shoppingCartRepository
                .findByUserIdAndProductId(userId, productId);

        // If the product isn't in the cart, create a new cart item
        if (item == null)
        {
            item = new CartItem();
            item.setUserId(userId);
            item.setProductId(productId);
            item.setQuantity(0);
        }

        // Make sure the customer isn't adding more than what is available
        if (item.getQuantity() >= product.getStock())
        {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Insufficient stock");
        }

        // Increase the quantity by one and save the changes to the database
        item.setQuantity(item.getQuantity() + 1);
        shoppingCartRepository.save(item);

        // Return the updated shopping cart
        return getByUserId(userId);
    }

    // Allow the customer to change the quantity of an existing cart item
    @Transactional
    public ShoppingCart updateQuantity(int userId, int productId, int quantity)
    {
        CartItem item = shoppingCartRepository
                .findByUserIdAndProductId(userId, productId);

        // A product must already exist in the cart before it can be updated
        if (item == null)
        {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Product not found in cart");
        }

        Product product = getProduct(productId);

        // Prevent the customer from entering a negative quantity
        if (quantity < 0)
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Quantity cannot be negative");
        }

        // Make sure the requested quantity doesn't exceed the available stock
        if (quantity > product.getStock())
        {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Insufficient stock");
        }

        // If the quantity is zero, remove the product from the cart
        if (quantity == 0)
        {
            shoppingCartRepository.delete(item);
        }
        else
        {
            // Otherwise, update the quantity and save it to the database
            item.setQuantity(quantity);
            shoppingCartRepository.save(item);
        }

        return getByUserId(userId);
    }

    // Remove all items belonging to the current user's shopping cart
    @Transactional
    public ShoppingCart clearCart(int userId)
    {
        shoppingCartRepository.deleteByUserId(userId);

        // Return an empty cart after all items have been removed
        return new ShoppingCart();
    }

    // Helper method to retrieve a product and avoid repeating validation logic
    private Product getProduct(int productId)
    {
        Product product = productService.getById(productId);

        // Return a 404 error if the requested product doesn't exist
        if (product == null)
        {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Product not found");
        }

        return product;
    }
}