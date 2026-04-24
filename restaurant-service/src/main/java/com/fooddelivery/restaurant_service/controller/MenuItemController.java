package com.fooddelivery.restaurant_service.controller;

import com.fooddelivery.restaurant_service.dto.MenuItemResponse;
import com.fooddelivery.restaurant_service.service.RestaurantService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/menu-items")
public class MenuItemController {

    private final RestaurantService restaurantService;

    public MenuItemController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<MenuItemResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(MenuItemResponse.fromEntity(restaurantService.findMenuItemById(id)));
    }
}
