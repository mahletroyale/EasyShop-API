package org.yearup.models;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "return_requests")
public class ReturnRequest
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "return_id")
    private int returnId;

    @Column(name = "order_line_item_id")
    private int orderLineItemId;

    private String reason;

    @Column(name = "request_date")
    private LocalDateTime requestDate;

    private String status;

    @Column(name = "refund_amount", precision = 20, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "refunded_at")
    private LocalDateTime refundedAt;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "notification_read_at")
    private LocalDateTime notificationReadAt;

    // Additional product information for display
    @Transient
    private String productName;

    @Transient
    private String productDescription;

    @Transient
    private String productImageUrl;

    @Transient
    private int quantity;

    @Transient
    private BigDecimal originalAmount;

    // Default constructor required by JPA
    public ReturnRequest()
    {
    }

    // Create a new pending return request
    public ReturnRequest(int orderLineItemId, String reason)
    {
        this.orderLineItemId = orderLineItemId;
        this.reason = reason;
        this.requestDate = LocalDateTime.now();
        this.status = "PENDING";
    }

    public int getReturnId()
    {
        return returnId;
    }

    public int getOrderLineItemId()
    {
        return orderLineItemId;
    }

    public String getReason()
    {
        return reason;
    }

    public LocalDateTime getRequestDate()
    {
        return requestDate;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public BigDecimal getRefundAmount()
    {
        return refundAmount;
    }

    public LocalDateTime getRefundedAt()
    {
        return refundedAt;
    }

    public LocalDateTime getReviewedAt()
    {
        return reviewedAt;
    }

    public LocalDateTime getNotificationReadAt()
    {
        return notificationReadAt;
    }

    public String getRefundStatus()
    {
        return refundedAt != null && refundAmount != null
                ? "REFUNDED"
                : "NOT_REFUNDED";
    }

    public String getProductName()
    {
        return productName;
    }

    public String getProductDescription()
    {
        return productDescription;
    }

    public String getProductImageUrl()
    {
        return productImageUrl;
    }

    public int getQuantity()
    {
        return quantity;
    }

    public BigDecimal getOriginalAmount()
    {
        return originalAmount;
    }

    // Attach details of the originally purchased item
    public void setProductDetails(OrderLineItem item, Product product)
    {
        this.quantity = item.getQuantity();
        this.originalAmount = item.getLineTotal();

        if (product != null)
        {
            this.productName = product.getName();
            this.productDescription = product.getDescription();
            this.productImageUrl = product.getImageUrl();
        }
        else
        {
            this.productName = "Product unavailable";
        }
    }

    // Record a simulated refund when the return is approved
    public void recordRefund(BigDecimal amount)
    {
        this.refundAmount = amount;
        this.refundedAt = LocalDateTime.now();
    }

    // Generate a notification when an administrator reviews a return
    public void markReviewed()
    {
        this.reviewedAt = LocalDateTime.now();
        this.notificationReadAt = null;
    }

    // Determine whether the customer has an unread return update
    public boolean isNotificationUnread()
    {
        return reviewedAt != null
                && notificationReadAt == null
                && ("APPROVED".equals(status)
                || "REJECTED".equals(status));
    }

    // Mark the return notification as read
    public void markNotificationRead()
    {
        if (isNotificationUnread())
        {
            this.notificationReadAt = LocalDateTime.now();
        }
    }
}