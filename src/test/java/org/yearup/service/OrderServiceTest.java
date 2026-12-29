package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.*;
import org.yearup.repository.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceTest
{
    private final OrderRepository orderRepository =
            mock(OrderRepository.class);

    private final OrderLineItemRepository lineItemRepository =
            mock(OrderLineItemRepository.class);

    private final ShoppingCartRepository cartRepository =
            mock(ShoppingCartRepository.class);

    private final ProductRepository productRepository =
            mock(ProductRepository.class);

    private final ProfileService profileService =
            mock(ProfileService.class);

    private final OrderService service = new OrderService(
            orderRepository, lineItemRepository, cartRepository,
            productRepository, profileService);

    // Create a sample product to use during checkout
    private Product createProduct()
    {
        Product product = new Product();
        product.setProductId(1);
        product.setName("Headphones");
        product.setPrice(new BigDecimal("99.99"));
        product.setStock(10);

        return product;
    }

    // Create a sample item belonging to the customer's shopping cart
    private CartItem createCartItem(int quantity)
    {
        CartItem item = new CartItem();
        item.setUserId(1);
        item.setProductId(1);
        item.setQuantity(quantity);

        return item;
    }

    @Test
    void checkout_shouldCreateOrderAndUpdateInventory()
    {
        Product product = createProduct();
        CartItem item = createCartItem(2);
        Profile profile = new Profile();
        profile.setUserId(1);

        when(cartRepository.findByUserIdForCheckout(1))
                .thenReturn(List.of(item));

        when(profileService.getByUserId(1))
                .thenReturn(profile);

        when(productRepository.findByIdForUpdate(1))
                .thenReturn(Optional.of(product));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(lineItemRepository.save(any(OrderLineItem.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Process the customer's checkout
        Order order = service.checkout(1);

        // Verify that the order total and remaining stock are correct
        assertEquals(1, order.getUserId());
        assertEquals(1, order.getLineItems().size());
        assertEquals(new BigDecimal("199.98"), order.getTotal());
        assertEquals(8, product.getStock());

        verify(productRepository).save(product);
        verify(cartRepository).deleteAll(List.of(item));
    }

    @Test
    void checkout_shouldRejectEmptyCart()
    {
        when(cartRepository.findByUserIdForCheckout(1))
                .thenReturn(List.of());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.checkout(1));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());

        verifyNoInteractions(orderRepository);
    }

    @Test
    void checkout_shouldRejectInsufficientStock()
    {
        Product product = createProduct();

        when(cartRepository.findByUserIdForCheckout(1))
                .thenReturn(List.of(createCartItem(20)));

        when(profileService.getByUserId(1))
                .thenReturn(new Profile());

        when(productRepository.findByIdForUpdate(1))
                .thenReturn(Optional.of(product));

        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.checkout(1));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        // Make sure inventory and cart items aren't changed
        verify(productRepository, never()).save(any(Product.class));
        verify(cartRepository, never()).deleteAll(anyIterable());
    }

    @Test
    void orderLineItem_shouldPreserveOriginalSalesPrice()
    {
        Product product = createProduct();

        OrderLineItem lineItem = new OrderLineItem(1, product, 2);

        // Simulate a price change after the customer places the order
        product.setPrice(new BigDecimal("149.99"));

        // The original purchase price should remain unchanged
        assertEquals(new BigDecimal("99.99"), lineItem.getSalesPrice());
        assertEquals(new BigDecimal("199.98"), lineItem.getLineTotal());
    }
}
