package org.yearup.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Product;
import org.yearup.models.StockAlert;
import org.yearup.repository.ProductRepository;
import org.yearup.repository.StockAlertRepository;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StockAlertService
{
    private final StockAlertRepository stockAlertRepository;
    private final ProductRepository productRepository;

    public StockAlertService(StockAlertRepository stockAlertRepository,
                             ProductRepository productRepository)
    {
        this.stockAlertRepository = stockAlertRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public StockAlert subscribe(int userId, int productId)
    {
        // Verify that the requested product exists
        Product product = productRepository.findByIdForUpdate(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found."));

        // Only allow notification subscriptions for out-of-stock products
        if (product.getStock() > 0)
        {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This product is already in stock.");
        }

        // Prevent customers from subscribing to the same product twice
        if (stockAlertRepository.existsByUserIdAndProductId(userId, productId))
        {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You are already subscribed to this product.");
        }

        // Save the customer's notification request
        StockAlert alert = new StockAlert(userId, productId);

        try
        {
            alert = stockAlertRepository.saveAndFlush(alert);
            alert.setProduct(product);

            return alert;
        }
        catch (DataIntegrityViolationException exception)
        {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The notification request conflicts with existing records.");
        }
    }

    @Transactional
    public List<StockAlert> getAlerts(int userId)
    {
        // Retrieve all notification subscriptions belonging to the customer
        List<StockAlert> alerts =
                stockAlertRepository.findByUserIdOrderByCreatedAtDesc(userId);

        // Collect the product IDs associated with the customer's notifications
        List<Integer> productIds = alerts.stream()
                .map(StockAlert::getProductId)
                .distinct()
                .toList();

        // Retrieve the products together to avoid unnecessary database queries
        Map<Integer, Product> products = productRepository.findAllById(productIds)
                .stream()
                .collect(Collectors.toMap(
                        Product::getProductId, Function.identity()));

        // Check whether any subscribed products are back in stock
        for (StockAlert alert : alerts)
        {
            Product product = products.get(alert.getProductId());

            if (product != null)
            {
                alert.setProduct(product);

                if (product.getStock() > 0)
                {
                    alert.markAvailable();
                }
            }
        }

        return alerts;
    }

    @Transactional
    public void unsubscribe(int userId, int alertId)
    {
        // Verify that the notification belongs to the authenticated customer
        StockAlert alert = stockAlertRepository
                .findByAlertIdAndUserId(alertId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Notification not found."));

        // Remove the notification from the customer's account
        stockAlertRepository.delete(alert);
    }
}
