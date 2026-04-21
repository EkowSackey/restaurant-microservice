package com.fooddelivery.restaurant_service.client;

import com.fooddelivery.restaurant_service.dto.CustomerDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customer-service", url = "${customer-service.url:http://localhost:8081}")
public interface CustomerClient {

    @GetMapping("/api/customers/username/{username}")
    CustomerDto getCustomerByUsername(@PathVariable("username") String username);
}
