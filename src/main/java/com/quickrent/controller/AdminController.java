package com.quickrent.controller;

import com.quickrent.dto.DTOs.*;
import com.quickrent.model.*;
import com.quickrent.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserRepository userRepository;
    private final ItemRepository itemRepository;
    private final BookingRepository bookingRepository;
    private final ComplaintRepository complaintRepository;
    private final PasswordEncoder passwordEncoder;

    // ====================== DASHBOARD ======================

    @GetMapping("/dashboard")
    public ResponseEntity<?> getDashboard() {
        AdminStats stats = new AdminStats(
                userRepository.countByRoleNot(User.Role.ADMIN),
                itemRepository.count(),
                itemRepository.countByAvailabilityStatus(Item.ItemStatus.AVAILABLE),
                bookingRepository.count(),
                bookingRepository.countByStatus(Booking.BookingStatus.PENDING),
                complaintRepository.countByStatus(Complaint.ComplaintStatus.OPEN)
        );
        return ResponseEntity.ok(ApiResponse.ok("Dashboard stats", stats));
    }

    // ====================== USER MANAGEMENT ======================

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        List<UserProfileDTO> users = userRepository.findByRole(User.Role.CUSTOMER)
                .stream().map(UserProfileDTO::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("All users", users));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(u -> ResponseEntity.ok(ApiResponse.ok("User found", UserProfileDTO.from(u))))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/users")
    public ResponseEntity<?> createUser(@RequestBody RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername()))
            return ResponseEntity.badRequest().body(ApiResponse.error("Username already exists"));
        if (userRepository.existsByEmail(request.getEmail()))
            return ResponseEntity.badRequest().body(ApiResponse.error("Email already registered"));

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName())
                .phone(request.getPhone())
                .address(request.getAddress())
                .role(User.Role.CUSTOMER)
                .status(User.UserStatus.ACTIVE)
                .build();
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.ok("User created", UserProfileDTO.from(user)));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id,
                                         @RequestBody UpdateProfileRequest request) {
        return userRepository.findById(id).map(user -> {
            if (request.getFullName() != null) user.setFullName(request.getFullName());
            if (request.getPhone() != null)    user.setPhone(request.getPhone());
            if (request.getAddress() != null)  user.setAddress(request.getAddress());
            if (request.getEmail() != null)    user.setEmail(request.getEmail());
            userRepository.save(user);
            return ResponseEntity.ok(ApiResponse.ok("User updated", UserProfileDTO.from(user)));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/users/{id}/block")
    public ResponseEntity<?> blockUser(@PathVariable Long id) {
        return userRepository.findById(id).map(user -> {
            user.setStatus(User.UserStatus.BLOCKED);
            userRepository.save(user);
            return ResponseEntity.ok(ApiResponse.ok("User blocked"));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/users/{id}/unblock")
    public ResponseEntity<?> unblockUser(@PathVariable Long id) {
        return userRepository.findById(id).map(user -> {
            user.setStatus(User.UserStatus.ACTIVE);
            userRepository.save(user);
            return ResponseEntity.ok(ApiResponse.ok("User unblocked"));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        if (!userRepository.existsById(id))
            return ResponseEntity.notFound().build();
        userRepository.deleteById(id);
        return ResponseEntity.ok(ApiResponse.ok("User deleted"));
    }

    // ====================== ITEM MANAGEMENT ======================

    @GetMapping("/items")
    public ResponseEntity<?> getAllItems() {
        List<ItemResponse> items = itemRepository.findAll()
                .stream().map(ItemResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("All items", items));
    }

    @PutMapping("/items/{id}/remove")
    public ResponseEntity<?> removeItem(@PathVariable Long id) {
        return itemRepository.findById(id).map(item -> {
            item.setAvailabilityStatus(Item.ItemStatus.REMOVED);
            itemRepository.save(item);
            return ResponseEntity.ok(ApiResponse.ok("Item removed from platform"));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/items/{id}/restore")
    public ResponseEntity<?> restoreItem(@PathVariable Long id) {
        return itemRepository.findById(id).map(item -> {
            item.setAvailabilityStatus(Item.ItemStatus.AVAILABLE);
            itemRepository.save(item);
            return ResponseEntity.ok(ApiResponse.ok("Item restored to listings"));
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/items/{id}")
    public ResponseEntity<?> deleteItem(@PathVariable Long id) {
        if (!itemRepository.existsById(id))
            return ResponseEntity.notFound().build();
        itemRepository.deleteById(id);
        return ResponseEntity.ok(ApiResponse.ok("Item permanently deleted"));
    }

    // ====================== BOOKING MANAGEMENT ======================

    @GetMapping("/bookings")
    public ResponseEntity<?> getAllBookings() {
        List<BookingResponse> bookings = bookingRepository.findAll()
                .stream().map(BookingResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("All bookings", bookings));
    }

    @PutMapping("/bookings/{id}/cancel")
    public ResponseEntity<?> adminCancelBooking(@PathVariable Long id) {
        return bookingRepository.findById(id).map(booking -> {
            booking.setStatus(Booking.BookingStatus.CANCELLED);
            booking.getItem().setAvailabilityStatus(Item.ItemStatus.AVAILABLE);
            itemRepository.save(booking.getItem());
            bookingRepository.save(booking);
            return ResponseEntity.ok(ApiResponse.ok("Booking cancelled by admin"));
        }).orElse(ResponseEntity.notFound().build());
    }

    // ====================== COMPLAINT MANAGEMENT ======================

    @GetMapping("/complaints")
    public ResponseEntity<?> getAllComplaints() {
        List<ComplaintResponse> complaints = complaintRepository.findAll()
                .stream().map(ComplaintResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("All complaints", complaints));
    }

    @PutMapping("/complaints/{id}/resolve")
    public ResponseEntity<?> resolveComplaint(@PathVariable Long id,
                                               @RequestBody Map<String, String> body) {
        return complaintRepository.findById(id).map(complaint -> {
            complaint.setStatus(Complaint.ComplaintStatus.RESOLVED);
            complaint.setAdminNotes(body.getOrDefault("adminNotes", "Resolved by admin"));
            complaintRepository.save(complaint);
            return ResponseEntity.ok(ApiResponse.ok("Complaint resolved", ComplaintResponse.from(complaint)));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/complaints/{id}/close")
    public ResponseEntity<?> closeComplaint(@PathVariable Long id,
                                             @RequestBody Map<String, String> body) {
        return complaintRepository.findById(id).map(complaint -> {
            complaint.setStatus(Complaint.ComplaintStatus.CLOSED);
            complaint.setAdminNotes(body.getOrDefault("adminNotes", "Closed by admin"));
            complaintRepository.save(complaint);
            return ResponseEntity.ok(ApiResponse.ok("Complaint closed", ComplaintResponse.from(complaint)));
        }).orElse(ResponseEntity.notFound().build());
    }
}
