package com.fooddelivery.restaurant_service.dto;

import lombok.Data;

@Data
public class CustomerDto {
    private Long id;
    private String username;
    // We don't include other fields like password, email, role, etc.,
    // because the Restaurant Service doesn't need them.
}
