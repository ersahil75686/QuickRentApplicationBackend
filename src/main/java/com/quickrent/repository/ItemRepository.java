package com.quickrent.repository;

import com.quickrent.model.Item;
import com.quickrent.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {
    List<Item> findByOwner(User owner);
    List<Item> findByAvailabilityStatus(Item.ItemStatus status);
    List<Item> findByCategory(String category);

    @Query("SELECT i FROM Item i WHERE " +
           "(LOWER(i.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(i.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(i.category) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND i.availabilityStatus = 'AVAILABLE'")
    List<Item> searchItems(@Param("keyword") String keyword);

    @Query("SELECT i FROM Item i WHERE i.availabilityStatus = 'AVAILABLE' ORDER BY i.createdAt DESC")
    List<Item> findAllAvailable();

    long countByAvailabilityStatus(Item.ItemStatus status);
}
