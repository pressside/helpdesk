package com.helpdesk.ui;

import com.helpdesk.domain.entity.Ticket;
import com.helpdesk.domain.enums.Priority;
import com.helpdesk.domain.enums.Status;
import com.helpdesk.domain.repository.CommentRepository;
import com.helpdesk.domain.repository.TicketRepository;
import com.helpdesk.exception.InvalidStatusTransitionException;
import com.helpdesk.exception.TicketNotFoundException;
import com.helpdesk.security.SecurityUtils;
import com.helpdesk.service.CommentService;
import com.helpdesk.service.TicketService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;
import java.util.List;

@Controller
public class TicketUiController {

    private final TicketService ticketService;
    private final CommentService commentService;
    private final CommentRepository commentRepository;
    private final TicketRepository ticketRepository;

    public TicketUiController(TicketService ticketService, CommentService commentService,
                               CommentRepository commentRepository, TicketRepository ticketRepository) {
        this.ticketService = ticketService;
        this.commentService = commentService;
        this.commentRepository = commentRepository;
        this.ticketRepository = ticketRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(required = false) Status status,
                            Authentication auth, Model model) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        model.addAttribute("tickets", ticketService.findAll(email, isAgent, status));
        model.addAttribute("isAgent", isAgent);
        model.addAttribute("allStatuses", Status.values());
        model.addAttribute("selectedStatus", status);
        // counts per status for badges on tabs
        java.util.Map<Status, Long> counts = new java.util.LinkedHashMap<>();
        for (Status s : Status.values()) {
            counts.put(s, isAgent
                    ? ticketRepository.countByStatus(s)
                    : ticketRepository.countByOwnerEmailAndStatus(email, s));
        }
        model.addAttribute("statusCounts", counts);
        return "dashboard";
    }

    @GetMapping("/tickets/new")
    public String showCreateForm(Model model) {
        model.addAttribute("priorities", Priority.values());
        return "ticket-create";
    }

    @PostMapping("/tickets")
    public String createTicket(@RequestParam String title,
                                @RequestParam String description,
                                @RequestParam Priority priority,
                                Authentication auth,
                                RedirectAttributes redirectAttributes) {
        try {
            String email = SecurityUtils.getEmail(auth);
            Ticket ticket = ticketService.create(title, description, priority, email);
            redirectAttributes.addFlashAttribute("success", "Тікет успішно створено");
            return "redirect:/tickets/" + ticket.getId();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Помилка створення тікету: " + e.getMessage());
            return "redirect:/tickets/new";
        }
    }

    @GetMapping("/tickets/{id}")
    public String showTicket(@PathVariable Long id, Authentication auth, Model model,
                              RedirectAttributes redirectAttributes) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        try {
            Ticket ticket = ticketService.findById(id, email, isAgent);
            List<Status> availableStatuses = Arrays.stream(Status.values())
                    .filter(s -> ticket.getStatus().canTransitionTo(s))
                    .toList();

            model.addAttribute("ticket", ticket);
            model.addAttribute("comments", commentRepository.findByTicketIdOrderByCreatedAtAsc(id));
            model.addAttribute("allStatuses", Status.values());
            model.addAttribute("availableStatuses", availableStatuses);
            model.addAttribute("allPriorities", Priority.values());
            model.addAttribute("isAgent", isAgent);
            model.addAttribute("currentEmail", email);
            return "ticket-detail";
        } catch (TicketNotFoundException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/dashboard";
        } catch (AccessDeniedException e) {
            redirectAttributes.addFlashAttribute("error", "Доступ до цього тікету заборонено");
            return "redirect:/dashboard";
        }
    }

    @PostMapping("/tickets/{id}/status")
    public String updateStatus(@PathVariable Long id,
                                @RequestParam Status status,
                                Authentication auth,
                                RedirectAttributes redirectAttributes) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        try {
            ticketService.updateStatus(id, status, email, isAgent);
            redirectAttributes.addFlashAttribute("success", "Статус оновлено");
        } catch (InvalidStatusTransitionException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (AccessDeniedException e) {
            redirectAttributes.addFlashAttribute("error", "Доступ заборонено");
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/priority")
    public String updatePriority(@PathVariable Long id,
                                  @RequestParam Priority priority,
                                  Authentication auth,
                                  RedirectAttributes redirectAttributes) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        try {
            ticketService.updatePriority(id, priority, email, isAgent);
            redirectAttributes.addFlashAttribute("success", "Пріоритет оновлено");
        } catch (AccessDeniedException e) {
            redirectAttributes.addFlashAttribute("error", "Доступ заборонено");
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/assign")
    public String assignToSelf(@PathVariable Long id,
                                Authentication auth,
                                RedirectAttributes redirectAttributes) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        try {
            ticketService.assignToSelf(id, email, isAgent);
            redirectAttributes.addFlashAttribute("success", "Тікет призначено вам");
        } catch (AccessDeniedException e) {
            redirectAttributes.addFlashAttribute("error", "Доступ заборонено");
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/comments")
    public String addComment(@PathVariable Long id,
                              @RequestParam String content,
                              Authentication auth,
                              RedirectAttributes redirectAttributes) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        try {
            commentService.addComment(id, content, email, isAgent);
            redirectAttributes.addFlashAttribute("success", "Коментар додано");
        } catch (AccessDeniedException e) {
            redirectAttributes.addFlashAttribute("error", "Ви можете коментувати лише власні тікети");
        }
        return "redirect:/tickets/" + id;
    }

    @PostMapping("/tickets/{id}/delete")
    public String deleteTicket(@PathVariable Long id,
                                Authentication auth,
                                RedirectAttributes redirectAttributes) {
        String email = SecurityUtils.getEmail(auth);
        boolean isAgent = SecurityUtils.isAgent(auth);
        try {
            ticketService.delete(id, email, isAgent);
            redirectAttributes.addFlashAttribute("success", "Тікет видалено");
        } catch (AccessDeniedException e) {
            redirectAttributes.addFlashAttribute("error", "Немає дозволу на видалення");
            return "redirect:/tickets/" + id;
        }
        return "redirect:/dashboard";
    }
}
