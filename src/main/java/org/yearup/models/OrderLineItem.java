package org.yearup.models;

import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "order_line_items")
public class OrderLineItem
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_line_item_id")
    private int orderLineItemId;

    @Column(name = "order_id")
    private int orderId;

    @Column(name = "product_id")
    private int productId;

    @Column(name = "sales_price")
    private BigDecimal salesPrice;

    private int quantity;

    private BigDecimal discount = BigDecimal.ZERO;

    // Include the full product details in the API response
    @Transient
    private Product product;

    // Required by JPA
    public OrderLineItem()
    {
    }

    // Create a line item using the product's information at checkout
    public OrderLineItem(int orderId, Product product, int quantity)
    {
        this.orderId = orderId;
        this.productId = product.getProductId();
        this.product = product;
        this.salesPrice = product.getPrice();
        this.quantity = quantity;
    }

    public int getOrderLineItemId()
    {
        return orderLineItemId;
    }

    public int getOrderId()
    {
        return orderId;
    }

    public int getProductId()
    {
        return productId;
    }

    public Product getProduct()
    {
        return product;
    }

    public BigDecimal getSalesPrice()
    {
        return salesPrice;
    }

    public int getQuantity()
    {
        return quantity;
    }

    public BigDecimal getDiscount()
    {
        return discount;
    }

    // Calculate the total cost of this individual line item
    public BigDecimal getLineTotal()
    {
        return salesPrice.multiply(BigDecimal.valueOf(quantity))
                .subtract(discount);
    }
    // Attach the product details when retrieving a previous order
    public void setProduct(Product product)
    {
        this.product = product;
    }
}