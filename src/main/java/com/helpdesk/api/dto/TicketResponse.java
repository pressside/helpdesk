package com.helpdesk.api.dto;

import com.helpdesk.domain.entity.Comment;
import com.helpdesk.domain.entity.Ticket;
import com.helpdesk.domain.enums.Priority;
import com.helpdesk.domain.enums.Status;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "Тікет")
public record TicketResponse(
        Long id,
        String title,
        String description,
        Status status,
        Priority priority,
        String ownerEmail,
        String assigneeEmail,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        List<CommentResponse> comments
) {
    public static TicketResponse from(Ticket ticket, List<Comment> comments) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getOwnerEmail(),
                ticket.getAssigneeEmail(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                comments.stream().map(CommentResponse::from).toList()
        );
    }

    public static TicketResponse from(Ticket ticket) {
        return from(ticket, List.of());
    }
}
