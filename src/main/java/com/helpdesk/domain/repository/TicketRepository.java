package com.helpdesk.domain.repository;

import com.helpdesk.domain.entity.Ticket;
import com.helpdesk.domain.enums.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByOwnerEmailOrderByCreatedAtDesc(String ownerEmail);

    List<Ticket> findAllByOrderByCreatedAtDesc();

    List<Ticket> findByOwnerEmailAndStatusOrderByCreatedAtDesc(String ownerEmail, Status status);

    List<Ticket> findByStatusOrderByCreatedAtDesc(Status status);

    long countByStatus(Status status);

    long countByOwnerEmailAndStatus(String ownerEmail, Status status);
}
