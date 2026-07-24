package com.quickrent.controller;

import com.quickrent.dto.DTOs.*;
import com.quickrent.model.*;
import com.quickrent.repository.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class BookingController {

    private final BookingRepository bookingRepository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    private User getCurrentUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    /** Get all bookings made by the current user (as renter) */
    @GetMapping("/my-bookings")
    public ResponseEntity<?> getMyBookings(Authentication auth) {
        User user = getCurrentUser(auth);
        List<BookingResponse> bookings = bookingRepository
                .findByRenterOrderByCreatedAtDesc(user)
                .stream().map(BookingResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("Your bookings", bookings));
    }

    /** Get all bookings for items that the current user owns (as lender) */
    @GetMapping("/received")
    public ResponseEntity<?> getReceivedBookings(Authentication auth) {
        User user = getCurrentUser(auth);
        List<BookingResponse> bookings = bookingRepository
                .findByItemOwner(user)
                .stream().map(BookingResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("Received booking requests", bookings));
    }

    /** Get a single booking by ID */
    @GetMapping("/{id}")
    public ResponseEntity<?> getBookingById(@PathVariable Long id, Authentication auth) {
        User user = getCurrentUser(auth);
        return bookingRepository.findById(id).map(booking -> {
            boolean isRenter = booking.getRenter().getId().equals(user.getId());
            boolean isOwner  = booking.getItem().getOwner().getId().equals(user.getId());
            if (!isRenter && !isOwner) {
                return ResponseEntity.status(403)
                        .<ApiResponse>body(ApiResponse.error("Access denied"));
            }
            return ResponseEntity.ok(ApiResponse.ok("Booking details", BookingResponse.from(booking)));
        }).orElse(ResponseEntity.notFound().build());
    }

    /** Create a new booking */
    @PostMapping
    public ResponseEntity<?> createBooking(@Valid @RequestBody BookingRequest request,
                                            Authentication auth) {
        User renter = getCurrentUser(auth);

        Item item = itemRepository.findById(request.getItemId())
                .orElse(null);
        if (item == null) return ResponseEntity.badRequest().body(ApiResponse.error("Item not found"));
        if (item.getAvailabilityStatus() != Item.ItemStatus.AVAILABLE)
            return ResponseEntity.badRequest().body(ApiResponse.error("Item is not available for rent"));
        if (item.getOwner().getId().equals(renter.getId()))
            return ResponseEntity.badRequest().body(ApiResponse.error("You cannot rent your own item"));

        LocalDate start = request.getStartDate();
        LocalDate end   = request.getEndDate();
        if (!end.isAfter(start))
            return ResponseEntity.badRequest().body(ApiResponse.error("End date must be after start date"));
        if (start.isBefore(LocalDate.now()))
            return ResponseEntity.badRequest().body(ApiResponse.error("Start date cannot be in the past"));

        List<Booking> conflicts = bookingRepository.findConflictingBookings(item, start, end);
        if (!conflicts.isEmpty())
            return ResponseEntity.badRequest().body(ApiResponse.error("Item is already booked for the selected dates"));

        Booking booking = Booking.builder()
                .item(item)
                .renter(renter)
                .startDate(start)
                .endDate(end)
                .status(Booking.BookingStatus.PENDING)
                .paymentStatus(Booking.PaymentStatus.UNPAID)
                .build();
        booking.calculateTotalAmount();
        bookingRepository.save(booking);

        return ResponseEntity.ok(ApiResponse.ok("Booking created successfully", BookingResponse.from(booking)));
    }

    /** Item owner confirms a pending booking */
    @PutMapping("/{id}/confirm")
    public ResponseEntity<?> confirmBooking(@PathVariable Long id, Authentication auth) {
        User user = getCurrentUser(auth);
        return bookingRepository.findById(id).map(booking -> {
            if (!booking.getItem().getOwner().getId().equals(user.getId()))
                return ResponseEntity.status(403).<ApiResponse>body(ApiResponse.error("Only the item owner can confirm bookings"));
            if (booking.getStatus() != Booking.BookingStatus.PENDING)
                return ResponseEntity.badRequest().<ApiResponse>body(ApiResponse.error("Only PENDING bookings can be confirmed"));

            booking.setStatus(Booking.BookingStatus.CONFIRMED);
            booking.getItem().setAvailabilityStatus(Item.ItemStatus.RENTED);
            itemRepository.save(booking.getItem());
            bookingRepository.save(booking);
            return ResponseEntity.ok(ApiResponse.ok("Booking confirmed", BookingResponse.from(booking)));
        }).orElse(ResponseEntity.notFound().build());
    }

    /** Renter cancels their booking */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<?> cancelBooking(@PathVariable Long id, Authentication auth) {
        User user = getCurrentUser(auth);
        return bookingRepository.findById(id).map(booking -> {
            if (!booking.getRenter().getId().equals(user.getId()))
                return ResponseEntity.status(403).<ApiResponse>body(ApiResponse.error("Only the renter can cancel this booking"));
            if (booking.getStatus() == Booking.BookingStatus.COMPLETED ||
                booking.getStatus() == Booking.BookingStatus.CANCELLED)
                return ResponseEntity.badRequest().<ApiResponse>body(ApiResponse.error("Booking cannot be cancelled at this stage"));

            booking.setStatus(Booking.BookingStatus.CANCELLED);
            booking.getItem().setAvailabilityStatus(Item.ItemStatus.AVAILABLE);
            itemRepository.save(booking.getItem());
            bookingRepository.save(booking);
            return ResponseEntity.ok(ApiResponse.ok("Booking cancelled", BookingResponse.from(booking)));
        }).orElse(ResponseEntity.notFound().build());
    }

    /** Mark booking as complete (item owner) */
    @PutMapping("/{id}/complete")
    public ResponseEntity<?> completeBooking(@PathVariable Long id, Authentication auth) {
        User user = getCurrentUser(auth);
        return bookingRepository.findById(id).map(booking -> {
            if (!booking.getItem().getOwner().getId().equals(user.getId()))
                return ResponseEntity.status(403).<ApiResponse>body(ApiResponse.error("Only the item owner can complete a booking"));

            booking.setStatus(Booking.BookingStatus.COMPLETED);
            booking.getItem().setAvailabilityStatus(Item.ItemStatus.AVAILABLE);
            itemRepository.save(booking.getItem());
            bookingRepository.save(booking);
            return ResponseEntity.ok(ApiResponse.ok("Booking completed", BookingResponse.from(booking)));
        }).orElse(ResponseEntity.notFound().build());
    }

    /** Pay for a booking */
    @PutMapping("/{id}/pay")
    public ResponseEntity<?> payBooking(@PathVariable Long id, Authentication auth) {
        User user = getCurrentUser(auth);
        return bookingRepository.findById(id).map(booking -> {
            if (!booking.getRenter().getId().equals(user.getId()))
                return ResponseEntity.status(403).<ApiResponse>body(ApiResponse.error("Only the renter can pay for this booking"));
            if (booking.getPaymentStatus() == Booking.PaymentStatus.PAID)
                return ResponseEntity.badRequest().<ApiResponse>body(ApiResponse.error("Booking already paid"));

            booking.setPaymentStatus(Booking.PaymentStatus.PAID);
            bookingRepository.save(booking);
            return ResponseEntity.ok(ApiResponse.ok("Payment successful", BookingResponse.from(booking)));
        }).orElse(ResponseEntity.notFound().build());
    }
}
