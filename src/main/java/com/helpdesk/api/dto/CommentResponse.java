package com.helpdesk.api.dto;

import com.helpdesk.domain.entity.Comment;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Коментар до тікету")
public record CommentResponse(
        Long id,
        String content,
        String authorEmail,
        LocalDateTime createdAt
) {
    public static CommentResponse from(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getContent(),
                comment.getAuthorEmail(),
                comment.getCreatedAt()
        );
    }
}
