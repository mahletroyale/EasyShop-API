package org.yearup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.yearup.models.StockAlert;

import java.util.List;
import java.util.Optional;

public interface StockAlertRepository
        extends JpaRepository<StockAlert, Integer>
{
    // Retrieve all stock notifications belonging to the customer
    List<StockAlert> findByUserIdOrderByCreatedAtDesc(int userId);

    // Check whether the customer has already subscribed to a product
    boolean existsByUserIdAndProductId(int userId, int productId);

    // Retrieve a specific notification while verifying customer ownership
    Optional<StockAlert> findByAlertIdAndUserId(int alertId, int userId);
}
