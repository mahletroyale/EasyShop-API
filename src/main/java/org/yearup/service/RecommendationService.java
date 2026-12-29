package org.yearup.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;

import java.util.*;

@Service
public class RecommendationService
{
    private final ProductRepository productRepository;
    private final MarketBasketService marketBasketService;

    public RecommendationService(ProductRepository productRepository,
                                 MarketBasketService marketBasketService)
    {
        this.productRepository = productRepository;
        this.marketBasketService = marketBasketService;
    }

    // Define complementary product relationships to use when purchase history is limited
    private final Map<String, List<String>> recommendations = Map.ofEntries(
            Map.entry("smartphone", List.of("headphones", "smart watch", "fitness tracker")),
            Map.entry("laptop", List.of("wireless mouse", "gaming keyboard", "external hard drive")),
            Map.entry("digital camera", List.of("external hard drive")),
            Map.entry("gaming keyboard", List.of("wireless mouse", "headphones")),
            Map.entry("headphones", List.of("smartphone", "laptop")),
            Map.entry("smart watch", List.of("smartphone", "headphones")),
            Map.entry("men's t-shirt", List.of("men's sneakers", "men's jacket", "men's hat")),
            Map.entry("men's hoodie", List.of("men's sneakers", "men's hat")),
            Map.entry("women's jeans", List.of("women's sweater", "women's shoes")),
            Map.entry("cookware set", List.of("utensil set", "kitchen knife set", "spice rack")),
            Map.entry("blender", List.of("measuring cup set", "mixing bowls set")),
            Map.entry("electric mixer", List.of("bakeware set", "mixing bowls set", "measuring cup set"))
    );

    public List<Product> getRecommendations(int productId,
                                            Set<Integer> cartProductIds)
    {
        // Retrieve the product selected by the customer
        Product selectedProduct = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Product not found."));

        List<Product> allProducts = productRepository.findAll();
        List<Product> results = new ArrayList<>();

        Set<String> excludedNames = new HashSet<>();
        excludedNames.add(normalize(selectedProduct.getName()));

        Map<Integer, Product> productsById = new HashMap<>();

        // Exclude products and product variations already in the customer's cart
        for (Product product : allProducts)
        {
            productsById.put(product.getProductId(), product);

            if (cartProductIds.contains(product.getProductId()))
            {
                excludedNames.add(normalize(product.getName()));
            }
        }

        // Use market basket analysis to prioritize products frequently purchased together
        for (MarketBasketService.BasketRule rule :
                marketBasketService.analyze(productId))
        {
            Product product = productsById.get(rule.productId());

            // Make sure recommended products are available and not already in the cart
            if (product != null
                    && product.getStock() > 0
                    && !excludedNames.contains(normalize(product.getName())))
            {
                results.add(product);
                excludedNames.add(normalize(product.getName()));
            }

            // Limit recommendations to three products to avoid overwhelming the customer
            if (results.size() == 3)
            {
                return results;
            }
        }

        // Address the cold-start problem by using curated product relationships
        List<String> matchingNames = recommendations.getOrDefault(
                normalize(selectedProduct.getName()), List.of());

        for (String name : matchingNames)
        {
            if (excludedNames.contains(name))
            {
                continue;
            }

            // Find the most affordable available variation of each complementary product
            allProducts.stream()
                    .filter(product -> normalize(product.getName()).equals(name))
                    .filter(product -> product.getStock() > 0)
                    .min(Comparator.comparing(Product::getPrice)
                            .thenComparingInt(Product::getProductId))
                    .ifPresent(product ->
                    {
                        results.add(product);
                        excludedNames.add(name);
                    });

            if (results.size() == 3)
            {
                break;
            }
        }

        return results;
    }

    // Standardize product names to make comparisons consistent
    private String normalize(String name)
    {
        return name.trim().toLowerCase(Locale.ROOT);
    }
}