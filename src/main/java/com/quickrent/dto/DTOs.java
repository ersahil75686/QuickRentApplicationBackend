package com.quickrent.dto;

import com.quickrent.model.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class DTOs {

    // ==================== AUTH ====================
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class LoginRequest {
        @NotBlank private String username;
        @NotBlank private String password;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class RegisterRequest {
        @NotBlank @Size(min=3, max=50) private String username;
        @NotBlank @Email private String email;
        @NotBlank @Size(min=6) private String password;
        @NotBlank private String fullName;
        private String phone;
        private String address;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class AuthResponse {
        private String token;
        private String username;
        private String role;
        private Long userId;
        private String fullName;
    }

    // ==================== USER ====================
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class UserProfileDTO {
        private Long id;
        private String username;
        private String email;
        private String fullName;
        private String phone;
        private String address;
        private String role;
        private String status;
        private LocalDateTime createdAt;

        public static UserProfileDTO from(User u) {
            UserProfileDTO d = new UserProfileDTO();
            d.id = u.getId(); d.username = u.getUsername(); d.email = u.getEmail();
            d.fullName = u.getFullName(); d.phone = u.getPhone(); d.address = u.getAddress();
            d.role = u.getRole().name(); d.status = u.getStatus().name(); d.createdAt = u.getCreatedAt();
            return d;
        }
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class UpdateProfileRequest {
        private String fullName;
        private String phone;
        private String address;
        @Email private String email;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ChangePasswordRequest {
        @NotBlank private String oldPassword;
        @NotBlank @Size(min=6) private String newPassword;
    }

    // ==================== ITEM ====================
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ItemRequest {
        @NotBlank @Size(max=100) private String title;
        private String description;
        @NotBlank private String category;
        @NotNull @DecimalMin("0.01") private BigDecimal pricePerDay;
        private String imageUrl;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ItemResponse {
        private Long id;
        private String title;
        private String description;
        private String category;
        private BigDecimal pricePerDay;
        private String availabilityStatus;
        private String imageUrl;
        private LocalDateTime createdAt;
        private String ownerName;
        private Long ownerId;

        public static ItemResponse from(Item i) {
            ItemResponse d = new ItemResponse();
            d.id = i.getId(); d.title = i.getTitle(); d.description = i.getDescription();
            d.category = i.getCategory(); d.pricePerDay = i.getPricePerDay();
            d.availabilityStatus = i.getAvailabilityStatus().name();
            d.imageUrl = i.getImageUrl(); d.createdAt = i.getCreatedAt();
            if (i.getOwner() != null) { d.ownerName = i.getOwner().getFullName(); d.ownerId = i.getOwner().getId(); }
            return d;
        }
    }

    // ==================== BOOKING ====================
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class BookingRequest {
        @NotNull private Long itemId;
        @NotNull private LocalDate startDate;
        @NotNull private LocalDate endDate;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class BookingResponse {
        private Long id;
        private Long itemId;
        private String itemTitle;
        private String itemCategory;
        private BigDecimal pricePerDay;
        private Long renterId;
        private String renterName;
        private LocalDate startDate;
        private LocalDate endDate;
        private BigDecimal totalAmount;
        private String status;
        private String paymentStatus;
        private LocalDateTime createdAt;

        public static BookingResponse from(Booking b) {
            BookingResponse d = new BookingResponse();
            d.id = b.getId(); d.startDate = b.getStartDate(); d.endDate = b.getEndDate();
            d.totalAmount = b.getTotalAmount(); d.status = b.getStatus().name();
            d.paymentStatus = b.getPaymentStatus().name(); d.createdAt = b.getCreatedAt();
            if (b.getItem() != null) {
                d.itemId = b.getItem().getId(); d.itemTitle = b.getItem().getTitle();
                d.itemCategory = b.getItem().getCategory(); d.pricePerDay = b.getItem().getPricePerDay();
            }
            if (b.getRenter() != null) { d.renterId = b.getRenter().getId(); d.renterName = b.getRenter().getFullName(); }
            return d;
        }
    }

    // ==================== COMPLAINT ====================
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ComplaintRequest {
        @NotNull private Long againstUserId;
        private Long bookingId;
        @NotBlank @Size(max=200) private String subject;
        @NotBlank private String description;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ComplaintResponse {
        private Long id;
        private Long complainantId;
        private String complainantName;
        private Long againstUserId;
        private String againstUserName;
        private Long bookingId;
        private String subject;
        private String description;
        private String status;
        private String adminNotes;
        private LocalDateTime createdAt;

        public static ComplaintResponse from(Complaint c) {
            ComplaintResponse d = new ComplaintResponse();
            d.id = c.getId(); d.subject = c.getSubject(); d.description = c.getDescription();
            d.status = c.getStatus().name(); d.adminNotes = c.getAdminNotes(); d.createdAt = c.getCreatedAt();
            if (c.getComplainant() != null) { d.complainantId = c.getComplainant().getId(); d.complainantName = c.getComplainant().getFullName(); }
            if (c.getAgainstUser() != null) { d.againstUserId = c.getAgainstUser().getId(); d.againstUserName = c.getAgainstUser().getFullName(); }
            if (c.getBooking() != null) { d.bookingId = c.getBooking().getId(); }
            return d;
        }
    }

    // ==================== STATS ====================
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class AdminStats {
        private long totalUsers;
        private long totalItems;
        private long availableItems;
        private long totalBookings;
        private long pendingBookings;
        private long openComplaints;
    }

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ApiResponse {
        private boolean success;
        private String message;
        private Object data;

        public static ApiResponse ok(String msg, Object data) { return new ApiResponse(true, msg, data); }
        public static ApiResponse ok(String msg) { return new ApiResponse(true, msg, null); }
        public static ApiResponse error(String msg) { return new ApiResponse(false, msg, null); }
    }
}
