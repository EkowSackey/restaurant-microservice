package com.fooddelivery.restaurant_service.service;

import com.fooddelivery.restaurant_service.client.CustomerClient;
import com.fooddelivery.restaurant_service.dto.*;
import com.fooddelivery.restaurant_service.exception.*;
import com.fooddelivery.restaurant_service.model.Restaurant; // Explicit import
import com.fooddelivery.restaurant_service.model.MenuItem; // Explicit import
import com.fooddelivery.restaurant_service.repository.*;
import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final MenuItemRepository menuItemRepository;
    private final CustomerClient customerClient; // Injected Feign Client

    public RestaurantService(RestaurantRepository restaurantRepository,
                             MenuItemRepository menuItemRepository,
                             CustomerClient customerClient) {
        this.restaurantRepository = restaurantRepository;
        this.menuItemRepository = menuItemRepository;
        this.customerClient = customerClient;
    }

    @Transactional
    public RestaurantResponse createRestaurant(String ownerUsername, RestaurantRequest request) {
        CustomerDto owner = getCustomer(ownerUsername);

        Restaurant restaurant = Restaurant.builder()
                .name(request.getName())
                .description(request.getDescription())
                .cuisineType(request.getCuisineType())
                .address(request.getAddress())
                .city(request.getCity())
                .phone(request.getPhone())
                .estimatedDeliveryMinutes(request.getEstimatedDeliveryMinutes())
                .ownerId(owner.getId())
                .build();

        RestaurantResponse response = RestaurantResponse.fromEntity(restaurantRepository.save(restaurant));
        response.setOwnerName(buildOwnerName(owner));
        return response;
    }

    @Transactional(readOnly = true)
    public RestaurantResponse getById(Long id) {
        Restaurant restaurant = restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", id));
        return enrichOwnerName(RestaurantResponse.fromEntity(restaurant));
    }

    @Transactional(readOnly = true)
    public List<RestaurantResponse> searchByCity(String city) {
        return restaurantRepository.findByCityIgnoreCaseAndActiveTrue(city)
                .stream().map(RestaurantResponse::fromEntity).map(this::enrichOwnerName).toList();
    }

    @Transactional(readOnly = true)
    public List<RestaurantResponse> searchByCuisine(String cuisineType) {
        return restaurantRepository.findByCuisineTypeIgnoreCaseAndActiveTrue(cuisineType)
                .stream().map(RestaurantResponse::fromEntity).map(this::enrichOwnerName).toList();
    }

    @Transactional(readOnly = true)
    public List<RestaurantResponse> getAllActive() {
        return restaurantRepository.findByActiveTrue()
                .stream().map(RestaurantResponse::fromEntity).map(this::enrichOwnerName).toList();
    }

    // ---- Menu Item management ----

    @Transactional
    public MenuItemResponse addMenuItem(Long restaurantId, String ownerUsername, MenuItemRequest request) {
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", restaurantId));

        // DECOUPLED: Check ownership via Feign call
        validateOwnership(restaurant.getOwnerId(), ownerUsername);

        MenuItem item = MenuItem.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .category(request.getCategory())
                .imageUrl(request.getImageUrl())
                .restaurant(restaurant)
                .build();

        return MenuItemResponse.fromEntity(menuItemRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<MenuItemResponse> getMenu(Long restaurantId) {
        return menuItemRepository.findByRestaurantIdAndAvailableTrue(restaurantId)
                .stream().map(MenuItemResponse::fromEntity).toList();
    }

    @Transactional
    public MenuItemResponse updateMenuItem(Long itemId, String ownerUsername, MenuItemRequest request) {
        MenuItem item = menuItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("MenuItem", "id", itemId));

        // DECOUPLED: Check ownership via Feign call
        validateOwnership(item.getRestaurant().getOwnerId(), ownerUsername);

        if (request.getName() != null) item.setName(request.getName());
        if (request.getDescription() != null) item.setDescription(request.getDescription());
        if (request.getPrice() != null) item.setPrice(request.getPrice());
        if (request.getCategory() != null) item.setCategory(request.getCategory());

        return MenuItemResponse.fromEntity(menuItemRepository.save(item));
    }

    @Transactional
    public void toggleMenuItemAvailability(Long itemId, String ownerUsername) {
        MenuItem item = menuItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("MenuItem", "id", itemId));

        // DECOUPLED: Check ownership via Feign call
        validateOwnership(item.getRestaurant().getOwnerId(), ownerUsername);

        item.setAvailable(!item.isAvailable());
        menuItemRepository.save(item);
    }

    private RestaurantResponse enrichOwnerName(RestaurantResponse response) {
        try {
            CustomerDto owner = customerClient.getCustomerById(response.getOwnerId());
            response.setOwnerName(buildOwnerName(owner));
        } catch (FeignException e) {
            // owner lookup is best-effort; leave ownerName null rather than failing the request
        }
        return response;
    }

    private String buildOwnerName(CustomerDto owner) {
        if (owner.getFirstName() != null && owner.getLastName() != null) {
            return owner.getFirstName() + " " + owner.getLastName();
        }
        if (owner.getFirstName() != null) return owner.getFirstName();
        return owner.getUsername();
    }

    private void validateOwnership(Long ownerId, String ownerUsername) {
        CustomerDto owner = getCustomer(ownerUsername);
        if (owner == null || !owner.getId().equals(ownerId)) {
            throw new UnauthorizedException("You don't own this restaurant");
        }
    }

    private CustomerDto getCustomer(String username) {
        try {
            return customerClient.getCustomerByUsername(username);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Customer", "username", username);
        }
    }

    // Used by OrderService — This might also need decoupling in the future
    public Restaurant findEntityById(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", "id", id));
    }

    public MenuItem findMenuItemById(Long id) {
        return menuItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MenuItem", "id", id));
    }
}
