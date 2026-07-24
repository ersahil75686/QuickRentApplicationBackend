package com.quickrent.controller;

import com.quickrent.dto.DTOs.*;
import com.quickrent.model.Item;
import com.quickrent.model.User;
import com.quickrent.repository.ItemRepository;
import com.quickrent.repository.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemController {

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    private User getCurrentUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    // ---- Public endpoints ----

    @GetMapping("/available")
    public ResponseEntity<?> getAllAvailable() {
        List<ItemResponse> items = itemRepository.findAllAvailable()
                .stream().map(ItemResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("Items fetched", items));
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(@RequestParam String keyword) {
        List<ItemResponse> items = itemRepository.searchItems(keyword)
                .stream().map(ItemResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("Search results", items));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable Long id) {
        return itemRepository.findById(id)
                .map(item -> ResponseEntity.ok(ApiResponse.ok("Item found", ItemResponse.from(item))))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<?> getByCategory(@PathVariable String category) {
        List<ItemResponse> items = itemRepository.findByCategory(category)
                .stream()
                .filter(i -> i.getAvailabilityStatus() == Item.ItemStatus.AVAILABLE)
                .map(ItemResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("Items by category", items));
    }

    // ---- Authenticated endpoints ----

    @GetMapping("/my-listings")
    public ResponseEntity<?> getMyListings(Authentication auth) {
        User user = getCurrentUser(auth);
        List<ItemResponse> items = itemRepository.findByOwner(user)
                .stream().map(ItemResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("Your listings", items));
    }

    @PostMapping
    public ResponseEntity<?> createItem(@Valid @RequestBody ItemRequest request,
                                         Authentication auth) {
        User owner = getCurrentUser(auth);
        Item item = Item.builder()
                .owner(owner)
                .title(request.getTitle())
                .description(request.getDescription())
                .category(request.getCategory())
                .pricePerDay(request.getPricePerDay())
                .imageUrl(request.getImageUrl())
                .availabilityStatus(Item.ItemStatus.AVAILABLE)
                .build();
        itemRepository.save(item);
        return ResponseEntity.ok(ApiResponse.ok("Item listed successfully", ItemResponse.from(item)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateItem(@PathVariable Long id,
                                         @Valid @RequestBody ItemRequest request,
                                         Authentication auth) {
        User user = getCurrentUser(auth);
        return itemRepository.findById(id).map(item -> {
            if (!item.getOwner().getId().equals(user.getId())) {
                return ResponseEntity.status(403)
                        .<ApiResponse>body(ApiResponse.error("You don't own this item"));
            }
            item.setTitle(request.getTitle());
            item.setDescription(request.getDescription());
            item.setCategory(request.getCategory());
            item.setPricePerDay(request.getPricePerDay());
            if (request.getImageUrl() != null) item.setImageUrl(request.getImageUrl());
            itemRepository.save(item);
            return ResponseEntity.ok(ApiResponse.ok("Item updated", ItemResponse.from(item)));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteItem(@PathVariable Long id, Authentication auth) {
        User user = getCurrentUser(auth);
        return itemRepository.findById(id).map(item -> {
            if (!item.getOwner().getId().equals(user.getId())) {
                return ResponseEntity.status(403)
                        .<ApiResponse>body(ApiResponse.error("You don't own this item"));
            }
            item.setAvailabilityStatus(Item.ItemStatus.REMOVED);
            itemRepository.save(item);
            return ResponseEntity.ok(ApiResponse.ok("Item removed from listings"));
        }).orElse(ResponseEntity.notFound().build());
    }
}
