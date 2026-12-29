package org.yearup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yearup.models.ReturnRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.util.List;

public interface ReturnRequestRepository
        extends JpaRepository<ReturnRequest, Integer>
{
    // Check if a return request already exists for the purchased item
    boolean existsByOrderLineItemId(int orderLineItemId);

    // Retrieve return requests associated with the customer's purchased items
    List<ReturnRequest> findByOrderLineItemIdIn(List<Integer> orderLineItemIds);
    // Retrieve all return requests for the administrator to review
    List<ReturnRequest> findAllByOrderByRequestDateDesc();

    // Lock the return request to prevent simultaneous status changes
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReturnRequest r WHERE r.returnId = :returnId")
    Optional<ReturnRequest> findByIdForUpdate(@Param("returnId") int returnId);
}

