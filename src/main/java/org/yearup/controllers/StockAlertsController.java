package org.yearup.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.yearup.models.StockAlert;
import org.yearup.service.StockAlertService;
import org.yearup.service.UserService;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/stock-alerts")
@CrossOrigin
@PreAuthorize("isAuthenticated()")
public class StockAlertsController
{
    private final StockAlertService stockAlertService;
    private final UserService userService;

    public StockAlertsController(StockAlertService stockAlertService,
                                 UserService userService)
    {
        this.stockAlertService = stockAlertService;
        this.userService = userService;
    }

    // Allow customers to subscribe to out-of-stock products
    @PostMapping("/{productId}")
    @ResponseStatus(HttpStatus.CREATED)
    public StockAlert subscribe(Principal principal,
                                @PathVariable int productId)
    {
        int userId = userService.getIdByUsername(principal.getName());

        return stockAlertService.subscribe(userId, productId);
    }

    // Retrieve the customer's notifications and check product availability
    @GetMapping
    public List<StockAlert> getAlerts(Principal principal)
    {
        int userId = userService.getIdByUsername(principal.getName());

        return stockAlertService.getAlerts(userId);
    }

    // Allow customers to unsubscribe from or dismiss a notification
    @DeleteMapping("/{alertId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(Principal principal,
                            @PathVariable int alertId)
    {
        int userId = userService.getIdByUsername(principal.getName());

        stockAlertService.unsubscribe(userId, alertId);
    }
}
