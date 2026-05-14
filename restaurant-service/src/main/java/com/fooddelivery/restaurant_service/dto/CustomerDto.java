package com.fooddelivery.restaurant_service.dto;

import lombok.Data;

@Data
public class CustomerDto {
    private Long id;
    private String username;
    private String firstName;
    private String lastName;
}
