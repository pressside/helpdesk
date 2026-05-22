package com.helpdesk.api;

import com.helpdesk.api.dto.CommentRequest;
import com.helpdesk.api.dto.CommentResponse;
import com.helpdesk.security.SecurityUtils;
import com.helpdesk.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets/{ticketId}/comments")
@Tag(name = "Коментарі", description = "Управління коментарями до тікетів")
public class CommentApiController {

    private final CommentService commentService;

    public CommentApiController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    @Operation(summary = "Список коментарів до тікету")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Коментарі отримано"),
        @ApiResponse(responseCode = "403", description = "Доступ заборонено"),
        @ApiResponse(responseCode = "404", description = "Тікет не знайдено")
    })
    public List<CommentResponse> list(@PathVariable Long ticketId, Authentication auth) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        return commentService.findByTicketId(ticketId, email, isAgent)
                .stream().map(CommentResponse::from).toList();
    }

    @PostMapping
    @Operation(summary = "Додати коментар до тікету")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Коментар додано"),
        @ApiResponse(responseCode = "403", description = "Доступ заборонено"),
        @ApiResponse(responseCode = "404", description = "Тікет не знайдено")
    })
    public ResponseEntity<CommentResponse> add(@PathVariable Long ticketId,
                                                @Valid @RequestBody CommentRequest request,
                                                Authentication auth) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        CommentResponse response = CommentResponse.from(
                commentService.addComment(ticketId, request.content(), email, isAgent)
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
