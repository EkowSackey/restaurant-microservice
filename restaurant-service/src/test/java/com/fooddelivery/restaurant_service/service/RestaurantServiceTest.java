package com.fooddelivery.restaurant_service.service;

import com.fooddelivery.restaurant_service.client.CustomerClient;
import com.fooddelivery.restaurant_service.dto.CustomerDto;
import com.fooddelivery.restaurant_service.dto.MenuItemRequest;
import com.fooddelivery.restaurant_service.dto.RestaurantRequest;
import com.fooddelivery.restaurant_service.dto.RestaurantResponse;
import com.fooddelivery.restaurant_service.exception.ResourceNotFoundException;
import com.fooddelivery.restaurant_service.exception.UnauthorizedException;
import com.fooddelivery.restaurant_service.model.Restaurant;
import com.fooddelivery.restaurant_service.repository.MenuItemRepository;
import com.fooddelivery.restaurant_service.repository.RestaurantRepository;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;

    @Mock
    private MenuItemRepository menuItemRepository;

    @Mock
    private CustomerClient customerClient;

    @InjectMocks
    private RestaurantService restaurantService;

    private RestaurantRequest restaurantRequest;
    private CustomerDto customerDto;
    private Restaurant restaurant;

    @BeforeEach
    void setUp() {
        restaurantRequest = new RestaurantRequest();
        restaurantRequest.setName("Test Cafe");
        restaurantRequest.setCity("Testville");

        customerDto = new CustomerDto();
        customerDto.setId(1L);
        customerDto.setUsername("testuser");

        restaurant = Restaurant.builder()
                .id(100L)
                .name("Test Cafe")
                .city("Testville")
                .ownerId(1L)
                .build();
    }

    @Test
    void createRestaurant_shouldSucceed_whenCustomerExists() {
        // Arrange
        when(customerClient.getCustomerByUsername("testuser")).thenReturn(customerDto);
        when(restaurantRepository.save(any(Restaurant.class))).thenReturn(restaurant);

        // Act
        RestaurantResponse response = restaurantService.createRestaurant("testuser", restaurantRequest);

        // Assert
        assertNotNull(response);
        assertEquals("Test Cafe", response.getName());
        verify(customerClient, times(1)).getCustomerByUsername("testuser");
        verify(restaurantRepository, times(1)).save(any(Restaurant.class));
    }

    @Test
    void createRestaurant_shouldThrowException_whenCustomerNotFound() {
        // Arrange
        Request request = Request.create(Request.HttpMethod.GET, "url", new HashMap<>(), null, Charset.defaultCharset(), null);
        when(customerClient.getCustomerByUsername(anyString())).thenThrow(new FeignException.NotFound("", request, null, null));

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> {
            restaurantService.createRestaurant("nonexistent", restaurantRequest);
        });

        verify(restaurantRepository, never()).save(any(Restaurant.class));
    }

    @Test
    void addMenuItem_shouldThrowUnauthorizedException_whenUserIsNotOwner() {
        // Arrange
        CustomerDto wrongCustomer = new CustomerDto();
        wrongCustomer.setId(2L);
        wrongCustomer.setUsername("wronguser");

        // The restaurant being modified has ownerId = 1L
        when(restaurantRepository.findById(100L)).thenReturn(Optional.of(restaurant));

        // The user making the call is "wronguser", who has id = 2L
        when(customerClient.getCustomerByUsername("wronguser")).thenReturn(wrongCustomer);

        // A dummy request object is needed for the method call
        MenuItemRequest menuItemRequest = new MenuItemRequest();

        // Act & Assert
        assertThrows(UnauthorizedException.class, () -> {
            // Call the public method, which will internally call the private validateOwnership
            restaurantService.addMenuItem(100L, "wronguser", menuItemRequest);
        });

        verify(menuItemRepository, never()).save(any());
    }

    @Test
    void getById_shouldReturnRestaurant_whenFound() {
        // Arrange
        when(restaurantRepository.findById(100L)).thenReturn(Optional.of(restaurant));

        // Act
        RestaurantResponse response = restaurantService.getById(100L);

        // Assert
        assertNotNull(response);
        assertEquals(100L, response.getId());
        verify(restaurantRepository, times(1)).findById(100L);
    }

    @Test
    void getById_shouldThrowException_whenNotFound() {
        // Arrange
        when(restaurantRepository.findById(anyLong())).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class, () -> {
            restaurantService.getById(999L);
        });
    }
}
