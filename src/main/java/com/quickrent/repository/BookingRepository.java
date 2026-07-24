package com.quickrent.repository;

import com.quickrent.model.Booking;
import com.quickrent.model.Item;
import com.quickrent.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByRenter(User renter);
    List<Booking> findByItem(Item item);
    List<Booking> findByStatus(Booking.BookingStatus status);
    List<Booking> findByRenterOrderByCreatedAtDesc(User renter);

    @Query("SELECT b FROM Booking b WHERE b.item.owner = :owner ORDER BY b.createdAt DESC")
    List<Booking> findByItemOwner(@Param("owner") User owner);

    @Query("SELECT b FROM Booking b WHERE b.item = :item " +
           "AND b.status NOT IN ('CANCELLED', 'COMPLETED') " +
           "AND NOT (b.endDate < :startDate OR b.startDate > :endDate)")
    List<Booking> findConflictingBookings(@Param("item") Item item,
                                          @Param("startDate") LocalDate startDate,
                                          @Param("endDate") LocalDate endDate);

    long countByStatus(Booking.BookingStatus status);
    long countByPaymentStatus(Booking.PaymentStatus status);
}
