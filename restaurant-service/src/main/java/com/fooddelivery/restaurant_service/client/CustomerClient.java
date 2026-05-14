package com.fooddelivery.restaurant_service.client;

import com.fooddelivery.restaurant_service.client.fallback.CustomerClientFallbackFactory;
import com.fooddelivery.restaurant_service.config.FeignConfig;
import com.fooddelivery.restaurant_service.dto.CustomerDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customer-service", configuration = FeignConfig.class, fallbackFactory = CustomerClientFallbackFactory.class)
public interface CustomerClient {

    @GetMapping("/api/customers/username/{username}")
    CustomerDto getCustomerByUsername(@PathVariable("username") String username);

    @GetMapping("/api/customers/{id}")
    CustomerDto getCustomerById(@PathVariable("id") Long id);
}
