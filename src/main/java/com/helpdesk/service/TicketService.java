package com.helpdesk.service;

import com.helpdesk.domain.entity.Ticket;
import com.helpdesk.domain.enums.Priority;
import com.helpdesk.domain.enums.Status;
import com.helpdesk.domain.repository.TicketRepository;
import com.helpdesk.exception.InvalidStatusTransitionException;
import com.helpdesk.exception.TicketNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class TicketService {

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Transactional(readOnly = true)
    public List<Ticket> findAll(String email, boolean isAgent) {
        return findAll(email, isAgent, null);
    }

    @Transactional(readOnly = true)
    public List<Ticket> findAll(String email, boolean isAgent, Status statusFilter) {
        if (statusFilter != null) {
            if (isAgent) return ticketRepository.findByStatusOrderByCreatedAtDesc(statusFilter);
            return ticketRepository.findByOwnerEmailAndStatusOrderByCreatedAtDesc(email, statusFilter);
        }
        if (isAgent) return ticketRepository.findAllByOrderByCreatedAtDesc();
        return ticketRepository.findByOwnerEmailOrderByCreatedAtDesc(email);
    }

    @Transactional(readOnly = true)
    public Ticket findById(Long id, String email, boolean isAgent) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
        if (!isAgent && !ticket.getOwnerEmail().equals(email)) {
            throw new AccessDeniedException("Немає доступу до цього тікету");
        }
        return ticket;
    }

    public Ticket create(String title, String description, Priority priority, String ownerEmail) {
        Ticket ticket = new Ticket();
        ticket.setTitle(title);
        ticket.setDescription(description);
        ticket.setPriority(priority);
        ticket.setStatus(Status.OPEN);
        ticket.setOwnerEmail(ownerEmail);
        return ticketRepository.save(ticket);
    }

    public Ticket updateStatus(Long id, Status newStatus, String email, boolean isAgent) {
        if (!isAgent) {
            throw new AccessDeniedException("Тільки агенти можуть змінювати статус");
        }
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
        if (!ticket.getStatus().canTransitionTo(newStatus)) {
            throw new InvalidStatusTransitionException(ticket.getStatus(), newStatus);
        }
        ticket.setStatus(newStatus);
        return ticketRepository.save(ticket);
    }

    public Ticket updatePriority(Long id, Priority newPriority, String email, boolean isAgent) {
        if (!isAgent) {
            throw new AccessDeniedException("Тільки агенти можуть змінювати пріоритет");
        }
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
        ticket.setPriority(newPriority);
        return ticketRepository.save(ticket);
    }

    public Ticket assignToSelf(Long id, String agentEmail, boolean isAgent) {
        if (!isAgent) {
            throw new AccessDeniedException("Тільки агенти можуть призначати тікети");
        }
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
        if (ticket.getAssigneeEmail() != null) {
            throw new IllegalStateException("Тікет вже призначено на " + ticket.getAssigneeEmail());
        }
        ticket.setAssigneeEmail(agentEmail);
        return ticketRepository.save(ticket);
    }

    public void delete(Long id, String email, boolean isAgent) {
        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
        if (!isAgent && !ticket.getOwnerEmail().equals(email)) {
            throw new AccessDeniedException("Немає дозволу на видалення цього тікету");
        }
        ticketRepository.delete(ticket);
    }
}
