package org.yearup.controllers;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.models.Product;
import org.yearup.models.ShoppingCart;
import org.yearup.service.RecommendationService;
import org.yearup.service.ShoppingCartService;
import org.yearup.service.UserService;

import java.security.Principal;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/recommendations")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class RecommendationsController
{
    private final RecommendationService recommendationService;
    private final ShoppingCartService shoppingCartService;
    private final UserService userService;

    public RecommendationsController(RecommendationService recommendationService,
                                     ShoppingCartService shoppingCartService,
                                     UserService userService)
    {
        this.recommendationService = recommendationService;
        this.shoppingCartService = shoppingCartService;
        this.userService = userService;
    }

    // Generate personalized product recommendations for the customer
    @GetMapping("/{productId}")
    public List<Product> getRecommendations(Principal principal,
                                            @PathVariable int productId)
    {
        // Identify the authenticated customer
        int userId = userService.getIdByUsername(principal.getName());

        // Retrieve the customer's shopping cart
        ShoppingCart cart = shoppingCartService.getByUserId(userId);

        // Collect product IDs to avoid recommending items already in the cart
        Set<Integer> cartProductIds = cart.getItems().keySet();

        // Generate recommendations using the hybrid recommendation engine
        return recommendationService.getRecommendations(
                productId, cartProductIds);
    }
}
