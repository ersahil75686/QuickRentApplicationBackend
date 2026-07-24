package com.quickrent.controller;

import com.quickrent.dto.DTOs.*;
import com.quickrent.model.*;
import com.quickrent.repository.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ComplaintController {

    private final ComplaintRepository complaintRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    private User getCurrentUser(Authentication auth) {
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @GetMapping("/my-complaints")
    public ResponseEntity<?> getMyComplaints(Authentication auth) {
        User user = getCurrentUser(auth);
        List<ComplaintResponse> list = complaintRepository
                .findByComplainantOrderByCreatedAtDesc(user)
                .stream().map(ComplaintResponse::from).collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok("Your complaints", list));
    }

    @PostMapping
    public ResponseEntity<?> fileComplaint(@Valid @RequestBody ComplaintRequest request,
                                            Authentication auth) {
        User complainant = getCurrentUser(auth);

        User againstUser = userRepository.findById(request.getAgainstUserId()).orElse(null);
        if (againstUser == null)
            return ResponseEntity.badRequest().body(ApiResponse.error("User not found"));

        Booking booking = null;
        if (request.getBookingId() != null) {
            booking = bookingRepository.findById(request.getBookingId()).orElse(null);
        }

        Complaint complaint = Complaint.builder()
                .complainant(complainant)
                .againstUser(againstUser)
                .booking(booking)
                .subject(request.getSubject())
                .description(request.getDescription())
                .status(Complaint.ComplaintStatus.OPEN)
                .build();

        complaintRepository.save(complaint);
        return ResponseEntity.ok(ApiResponse.ok("Complaint filed successfully", ComplaintResponse.from(complaint)));
    }
}
