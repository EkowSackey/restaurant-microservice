package com.fooddelivery.restaurant_service.client.fallback;

import com.fooddelivery.restaurant_service.client.CustomerClient;
import com.fooddelivery.restaurant_service.dto.CustomerDto;
import com.fooddelivery.restaurant_service.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class CustomerClientFallbackFactory implements FallbackFactory<CustomerClient> {

    private static final Logger log = LoggerFactory.getLogger(CustomerClientFallbackFactory.class);

    @Override
    public CustomerClient create(Throwable cause) {
        log.error("Customer service circuit breaker activated: {}", cause.getMessage());
        return new CustomerClient() {
            @Override
            public CustomerDto getCustomerByUsername(String username) {
                // Used for ownership validation and restaurant creation — must fail loudly
                throw new ServiceUnavailableException(
                        "Customer service is currently unavailable. Please try again later.");
            }

            @Override
            public CustomerDto getCustomerById(Long id) {
                // Used only for enrichOwnerName — graceful degradation: return unknown
                CustomerDto fallback = new CustomerDto();
                fallback.setId(id);
                fallback.setUsername("unknown");
                return fallback;
            }
        };
    }
}
