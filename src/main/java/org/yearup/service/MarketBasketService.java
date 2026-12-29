package org.yearup.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.yearup.models.OrderLineItem;
import org.yearup.repository.OrderLineItemRepository;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class MarketBasketService
{
    private final OrderLineItemRepository orderLineItemRepository;

    public MarketBasketService(OrderLineItemRepository orderLineItemRepository)
    {
        this.orderLineItemRepository = orderLineItemRepository;
    }

    @Transactional(readOnly = true)
    public List<BasketRule> analyze(int selectedProductId)
    {
        // Group purchased products by order to recreate each shopping basket
        Map<Integer, Set<Integer>> baskets =
                orderLineItemRepository.findAll().stream()
                        .collect(Collectors.groupingBy(
                                OrderLineItem::getOrderId,
                                Collectors.mapping(
                                        OrderLineItem::getProductId,
                                        Collectors.toSet())));

        int totalOrders = baskets.size();
        int selectedProductCount = 0;

        Map<Integer, Integer> productFrequency = new HashMap<>();
        Map<Integer, Integer> pairFrequency = new HashMap<>();

        // Count individual product purchases and products purchased together
        for (Set<Integer> basket : baskets.values())
        {
            boolean containsSelectedProduct = basket.contains(selectedProductId);

            if (containsSelectedProduct)
            {
                selectedProductCount++;
            }

            for (int productId : basket)
            {
                productFrequency.merge(productId, 1, Integer::sum);

                if (containsSelectedProduct && productId != selectedProductId)
                {
                    pairFrequency.merge(productId, 1, Integer::sum);
                }
            }
        }

        if (selectedProductCount == 0)
        {
            return List.of();
        }

        List<BasketRule> rules = new ArrayList<>();

        // Calculate the strength of each product relationship
        for (Map.Entry<Integer, Integer> pair : pairFrequency.entrySet())
        {
            int productId = pair.getKey();
            int pairCount = pair.getValue();

            // Require at least two shared orders to reduce weak recommendations
            if (pairCount < 2)
            {
                continue;
            }

            double support = (double) pairCount / totalOrders;

            double confidence = (double) pairCount / selectedProductCount;

            double productSupport =
                    (double) productFrequency.get(productId) / totalOrders;

            double lift = confidence / productSupport;

            // Only recommend products with a positive purchasing association
            if (lift > 1.0)
            {
                rules.add(new BasketRule(
                        productId, pairCount, support, confidence, lift));
            }
        }

        // Rank recommendations by lift, followed by confidence and frequency
        return rules.stream()
                .sorted(Comparator.comparingDouble(BasketRule::lift)
                        .reversed()
                        .thenComparing(Comparator.comparingDouble(
                                BasketRule::confidence).reversed())
                        .thenComparing(Comparator.comparingInt(
                                BasketRule::pairCount).reversed())
                        .thenComparingInt(BasketRule::productId))
                .toList();
    }

    // Store the statistical measurements for each product relationship
    public record BasketRule(
            int productId,
            int pairCount,
            double support,
            double confidence,
            double lift)
    {
    }
}
