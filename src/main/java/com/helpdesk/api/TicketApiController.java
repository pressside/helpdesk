package com.helpdesk.api;

import com.helpdesk.api.dto.*;
import com.helpdesk.domain.entity.Ticket;
import com.helpdesk.domain.repository.CommentRepository;
import com.helpdesk.security.SecurityUtils;
import com.helpdesk.service.TicketService;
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
@RequestMapping("/api/tickets")
@Tag(name = "Тікети", description = "Управління тікетами техпідтримки")
public class TicketApiController {

    private final TicketService ticketService;
    private final CommentRepository commentRepository;

    public TicketApiController(TicketService ticketService, CommentRepository commentRepository) {
        this.ticketService = ticketService;
        this.commentRepository = commentRepository;
    }

    @GetMapping
    @Operation(summary = "Список тікетів", description = "AGENT бачить усі; USER — тільки свої")
    public List<TicketResponse> list(Authentication auth) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        return ticketService.findAll(email, isAgent).stream()
                .map(TicketResponse::from)
                .toList();
    }

    @PostMapping
    @Operation(summary = "Створити тікет")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Тікет створено"),
        @ApiResponse(responseCode = "400", description = "Помилка валідації")
    })
    public ResponseEntity<TicketResponse> create(@Valid @RequestBody TicketRequest request,
                                                  Authentication auth) {
        String email = SecurityUtils.getEmail(auth);
        Ticket ticket = ticketService.create(request.title(), request.description(),
                request.priority(), email);
        return ResponseEntity.status(HttpStatus.CREATED).body(TicketResponse.from(ticket));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Деталі тікету (з коментарями)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Тікет знайдено"),
        @ApiResponse(responseCode = "404", description = "Тікет не знайдено"),
        @ApiResponse(responseCode = "403", description = "Доступ заборонено")
    })
    public TicketResponse getById(@PathVariable Long id, Authentication auth) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        Ticket ticket = ticketService.findById(id, email, isAgent);
        return TicketResponse.from(ticket, commentRepository.findByTicketIdOrderByCreatedAtAsc(id));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Змінити статус тікету (тільки AGENT)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Статус оновлено"),
        @ApiResponse(responseCode = "403", description = "Доступ заборонено"),
        @ApiResponse(responseCode = "409", description = "Недозволений перехід статусу")
    })
    public TicketResponse updateStatus(@PathVariable Long id,
                                        @Valid @RequestBody StatusUpdateRequest request,
                                        Authentication auth) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        return TicketResponse.from(ticketService.updateStatus(id, request.status(), email, isAgent));
    }

    @PatchMapping("/{id}/priority")
    @Operation(summary = "Змінити пріоритет тікету (тільки AGENT)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Пріоритет оновлено"),
        @ApiResponse(responseCode = "403", description = "Доступ заборонено")
    })
    public TicketResponse updatePriority(@PathVariable Long id,
                                          @Valid @RequestBody PriorityUpdateRequest request,
                                          Authentication auth) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        return TicketResponse.from(ticketService.updatePriority(id, request.priority(), email, isAgent));
    }

    @PatchMapping("/{id}/assign")
    @Operation(summary = "Призначити тікет собі (тільки AGENT)")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Тікет призначено"),
        @ApiResponse(responseCode = "403", description = "Доступ заборонено")
    })
    public TicketResponse assignToSelf(@PathVariable Long id, Authentication auth) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        return TicketResponse.from(ticketService.assignToSelf(id, email, isAgent));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Видалити тікет")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Тікет видалено"),
        @ApiResponse(responseCode = "403", description = "Доступ заборонено"),
        @ApiResponse(responseCode = "404", description = "Тікет не знайдено")
    })
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication auth) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        ticketService.delete(id, email, isAgent);
    }
}
