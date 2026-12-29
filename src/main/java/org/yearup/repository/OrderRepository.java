package org.yearup.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.yearup.models.Order;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Integer>
{
    // Retrieve a customer's previous orders, starting with the most recent
    List<Order> findByUserIdOrderByDateDescOrderIdDesc(int userId);

    // Retrieve a specific order only if it belongs to the current customer
    Optional<Order> findByOrderIdAndUserId(int orderId, int userId);
}
