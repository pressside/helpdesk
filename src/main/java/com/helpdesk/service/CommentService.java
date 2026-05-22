package com.helpdesk.service;

import com.helpdesk.domain.entity.Comment;
import com.helpdesk.domain.entity.Ticket;
import com.helpdesk.domain.repository.CommentRepository;
import com.helpdesk.domain.repository.TicketRepository;
import com.helpdesk.exception.TicketNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CommentService {

    private final CommentRepository commentRepository;
    private final TicketRepository ticketRepository;

    public CommentService(CommentRepository commentRepository, TicketRepository ticketRepository) {
        this.commentRepository = commentRepository;
        this.ticketRepository = ticketRepository;
    }

    @Transactional(readOnly = true)
    public List<Comment> findByTicketId(Long ticketId, String email, boolean isAgent) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException(ticketId));
        if (!isAgent && !ticket.getOwnerEmail().equals(email)) {
            throw new AccessDeniedException("Немає доступу до коментарів цього тікету");
        }
        return commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId);
    }

    public Comment addComment(Long ticketId, String content, String authorEmail, boolean isAgent) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new TicketNotFoundException(ticketId));
        if (!isAgent && !ticket.getOwnerEmail().equals(authorEmail)) {
            throw new AccessDeniedException("Коментувати можна лише власні тікети");
        }
        Comment comment = new Comment();
        comment.setContent(content);
        comment.setAuthorEmail(authorEmail);
        comment.setTicket(ticket);
        return commentRepository.save(comment);
    }
}
