package org.yearup.models;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

@Entity(name = "CustomerOrder")
@Table(name = "orders")
public class Order
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private int orderId;

    @Column(name = "user_id")
    private int userId;

    private LocalDateTime date;
    private String address;
    private String city;
    private String state;
    private String zip;

    @Column(name = "shipping_amount")
    private BigDecimal shippingAmount = BigDecimal.ZERO;

    // Store the individual products included in the order response
    @Transient
    private List<OrderLineItem> lineItems = new ArrayList<>();

    // Required by JPA
    public Order()
    {
    }

    // Create an order using the customer's saved shipping information
    public Order(int userId, Profile profile)
    {
        this.userId = userId;
        this.date = LocalDateTime.now();
        this.address = profile.getAddress();
        this.city = profile.getCity();
        this.state = profile.getState();
        this.zip = profile.getZip();
    }

    public int getOrderId()
    {
        return orderId;
    }

    public int getUserId()
    {
        return userId;
    }

    public LocalDateTime getDate()
    {
        return date;
    }

    public String getAddress()
    {
        return address;
    }

    public String getCity()
    {
        return city;
    }

    public String getState()
    {
        return state;
    }

    public String getZip()
    {
        return zip;
    }

    public BigDecimal getShippingAmount()
    {
        return shippingAmount;
    }

    public List<OrderLineItem> getLineItems()
    {
        return lineItems;
    }

    public void setLineItems(List<OrderLineItem> lineItems)
    {
        this.lineItems = lineItems;
    }

    // Calculate the total cost of the order, including shipping
    public BigDecimal getTotal()
    {
        return lineItems.stream()
                .map(OrderLineItem::getLineTotal)
                .reduce(shippingAmount, BigDecimal::add);
    }
    // Calculate the return deadline based on a 30-day return policy
    public LocalDate getReturnBy()
    {
        return date.toLocalDate().plusDays(30);
    }

    // Check whether the customer is still within the return window
    public boolean isWithinReturnWindow()
    {
        return !LocalDate.now().isAfter(getReturnBy());
    }
}