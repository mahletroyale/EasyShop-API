package org.yearup.models;

import jakarta.persistence.*;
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

    // Default constructor required by JPA
    public ReturnRequest()
    {
    }

    // Create a new return request and set its initial status to pending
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

    // Allow the return status to be updated as the request is reviewed
    public void setStatus(String status)
    {
        this.status = status;
    }
}