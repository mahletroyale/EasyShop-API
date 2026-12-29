package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.CartItem;
import org.yearup.models.Product;
import org.yearup.models.ShoppingCart;
import org.yearup.repository.ShoppingCartRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ShoppingCartServiceTest
{
    private final ShoppingCartRepository repository =
            mock(ShoppingCartRepository.class);

    private final ProductService productService =
            mock(ProductService.class);

    private final ShoppingCartService service =
            new ShoppingCartService(repository, productService);

    // Create a sample product that can be reused throughout the tests
    private Product createProduct()
    {
        Product product = new Product();
        product.setProductId(1);
        product.setName("Water Bottle");
        product.setPrice(new BigDecimal("19.99"));
        product.setStock(10);

        return product;
    }

    // Create a sample cart item belonging to user 1
    private CartItem createCartItem(int quantity)
    {
        CartItem item = new CartItem();
        item.setUserId(1);
        item.setProductId(1);
        item.setQuantity(quantity);

        return item;
    }

    @Test
    void getCart_shouldCalculateCorrectTotal()
    {
        // Arrange
        when(repository.findByUserId(1))
                .thenReturn(List.of(createCartItem(2)));

        when(productService.getById(1))
                .thenReturn(createProduct());

        // Act
        ShoppingCart cart = service.getByUserId(1);

        // Assert
        assertEquals(new BigDecimal("39.98"), cart.getTotal());
    }

    @Test
    void addProduct_shouldCreateNewCartItem()
    {
        when(productService.getById(1))
                .thenReturn(createProduct());

        service.addProduct(1, 1);

        // Capture the new cart item being saved to the repository
        ArgumentCaptor<CartItem> captor =
                ArgumentCaptor.forClass(CartItem.class);

        verify(repository).save(captor.capture());

        assertEquals(1, captor.getValue().getQuantity());
        assertEquals(1, captor.getValue().getUserId());
        assertEquals(1, captor.getValue().getProductId());
    }

    @Test
    void addProduct_shouldIncreaseExistingQuantity()
    {
        CartItem item = createCartItem(2);

        when(productService.getById(1))
                .thenReturn(createProduct());

        when(repository.findByUserIdAndProductId(1, 1))
                .thenReturn(item);

        service.addProduct(1, 1);

        assertEquals(3, item.getQuantity());
        verify(repository).save(item);
    }

    @Test
    void updateQuantity_shouldSaveNewQuantity()
    {
        CartItem item = createCartItem(1);

        when(productService.getById(1))
                .thenReturn(createProduct());

        when(repository.findByUserIdAndProductId(1, 1))
                .thenReturn(item);

        service.updateQuantity(1, 1, 5);

        assertEquals(5, item.getQuantity());
        verify(repository).save(item);
    }

    @Test
    void updateQuantity_shouldRejectNegativeQuantity()
    {
        when(productService.getById(1))
                .thenReturn(createProduct());

        when(repository.findByUserIdAndProductId(1, 1))
                .thenReturn(createCartItem(1));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateQuantity(1, 1, -1));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void updateQuantity_shouldRejectInsufficientStock()
    {
        when(productService.getById(1))
                .thenReturn(createProduct());

        when(repository.findByUserIdAndProductId(1, 1))
                .thenReturn(createCartItem(1));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateQuantity(1, 1, 20));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void updateQuantity_shouldRemoveItemWhenQuantityIsZero()
    {
        CartItem item = createCartItem(1);

        when(productService.getById(1))
                .thenReturn(createProduct());

        when(repository.findByUserIdAndProductId(1, 1))
                .thenReturn(item);

        service.updateQuantity(1, 1, 0);

        verify(repository).delete(item);
    }

    @Test
    void clearCart_shouldRemoveAllUserItems()
    {
        ShoppingCart cart = service.clearCart(1);

        verify(repository).deleteByUserId(1);
        assertTrue(cart.getItems().isEmpty());
    }
}