package org.yearup.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_alerts")
public class StockAlert
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "alert_id")
    private int alertId;

    @Column(name = "user_id")
    private int userId;

    @Column(name = "product_id")
    private int productId;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "available_at")
    private LocalDateTime availableAt;

    @Transient
    private Product product;

    // Default constructor required by JPA
    public StockAlert()
    {
    }

    // Create a notification request for an out-of-stock product
    public StockAlert(int userId, int productId)
    {
        this.userId = userId;
        this.productId = productId;
        this.createdAt = LocalDateTime.now();
    }

    public int getAlertId()
    {
        return alertId;
    }

    public int getUserId()
    {
        return userId;
    }

    public int getProductId()
    {
        return productId;
    }

    public LocalDateTime getCreatedAt()
    {
        return createdAt;
    }

    public LocalDateTime getAvailableAt()
    {
        return availableAt;
    }

    public Product getProduct()
    {
        return product;
    }

    // Attach product details without storing duplicate product information
    public void setProduct(Product product)
    {
        this.product = product;
    }

    // Record when the product is detected as available again
    public void markAvailable()
    {
        if (availableAt == null)
        {
            availableAt = LocalDateTime.now();
        }
    }

    // Determine whether the notification has been triggered
    public boolean isAvailable()
    {
        return availableAt != null;
    }
}
