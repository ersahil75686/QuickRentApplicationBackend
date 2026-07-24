package com.quickrent.repository;

import com.quickrent.model.Complaint;
import com.quickrent.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findByComplainant(User complainant);
    List<Complaint> findByStatus(Complaint.ComplaintStatus status);
    List<Complaint> findByComplainantOrderByCreatedAtDesc(User complainant);
    long countByStatus(Complaint.ComplaintStatus status);
}
