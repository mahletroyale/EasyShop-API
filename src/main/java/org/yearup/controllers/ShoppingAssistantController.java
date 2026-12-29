package org.yearup.controllers;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.service.ShoppingAssistantService;

@RestController
@RequestMapping("/assistant")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class ShoppingAssistantController
{
    private final ShoppingAssistantService shoppingAssistantService;

    public ShoppingAssistantController(
            ShoppingAssistantService shoppingAssistantService)
    {
        this.shoppingAssistantService = shoppingAssistantService;
    }

    // Allow authenticated customers to ask questions about EasyShop products
    @PostMapping("/ask")
    public ShoppingAssistantService.AssistantResponse ask(
            @RequestBody AssistantQuestion request)
    {
        return shoppingAssistantService.ask(
                request.question(),
                request.productId());
    }

    // Allow general shopping questions or questions about a specific product
    public record AssistantQuestion(String question, Integer productId)
    {
    }
}