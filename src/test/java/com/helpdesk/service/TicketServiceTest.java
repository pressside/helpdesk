package com.helpdesk.service;

import com.helpdesk.domain.entity.Ticket;
import com.helpdesk.domain.enums.Priority;
import com.helpdesk.domain.enums.Status;
import com.helpdesk.domain.repository.TicketRepository;
import com.helpdesk.exception.InvalidStatusTransitionException;
import com.helpdesk.exception.TicketNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @InjectMocks
    private TicketService ticketService;

    private Ticket openTicket;
    private static final String USER_EMAIL = "user@gmail.com";
    private static final String AGENT_EMAIL = "agent@support.com";

    @BeforeEach
    void setUp() {
        openTicket = new Ticket();
        openTicket.setId(1L);
        openTicket.setTitle("Test ticket");
        openTicket.setDescription("Description");
        openTicket.setStatus(Status.OPEN);
        openTicket.setPriority(Priority.MEDIUM);
        openTicket.setOwnerEmail(USER_EMAIL);
    }

    // --- create ---

    @Test
    void create_shouldPersistAndReturnTicket() {
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.create("Title", "Desc", Priority.HIGH, USER_EMAIL);

        assertThat(result.getTitle()).isEqualTo("Title");
        assertThat(result.getDescription()).isEqualTo("Desc");
        assertThat(result.getPriority()).isEqualTo(Priority.HIGH);
        assertThat(result.getStatus()).isEqualTo(Status.OPEN);
        assertThat(result.getOwnerEmail()).isEqualTo(USER_EMAIL);
        verify(ticketRepository).save(any(Ticket.class));
    }

    // --- findAll ---

    @Test
    void findAll_asAgent_shouldReturnAllTickets() {
        when(ticketRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(openTicket));

        List<Ticket> result = ticketService.findAll(AGENT_EMAIL, true);

        assertThat(result).hasSize(1);
        verify(ticketRepository).findAllByOrderByCreatedAtDesc();
        verify(ticketRepository, never()).findByOwnerEmailOrderByCreatedAtDesc(any());
    }

    @Test
    void findAll_asUser_shouldReturnOnlyOwnTickets() {
        when(ticketRepository.findByOwnerEmailOrderByCreatedAtDesc(USER_EMAIL))
                .thenReturn(List.of(openTicket));

        List<Ticket> result = ticketService.findAll(USER_EMAIL, false);

        assertThat(result).hasSize(1);
        verify(ticketRepository).findByOwnerEmailOrderByCreatedAtDesc(USER_EMAIL);
        verify(ticketRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    // --- findById ---

    @Test
    void findById_asOwner_shouldReturnTicket() {
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));

        Ticket result = ticketService.findById(1L, USER_EMAIL, false);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void findById_asAgent_shouldReturnAnyTicket() {
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));

        Ticket result = ticketService.findById(1L, AGENT_EMAIL, true);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void findById_asOtherUser_shouldThrowAccessDeniedException() {
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));

        assertThatThrownBy(() -> ticketService.findById(1L, "other@gmail.com", false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void findById_notFound_shouldThrowTicketNotFoundException() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.findById(99L, USER_EMAIL, false))
                .isInstanceOf(TicketNotFoundException.class);
    }

    // --- updateStatus ---

    @Test
    void updateStatus_validTransition_OPEN_to_IN_PROGRESS_shouldSucceed() {
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.updateStatus(1L, Status.IN_PROGRESS, AGENT_EMAIL, true);

        assertThat(result.getStatus()).isEqualTo(Status.IN_PROGRESS);
    }

    @Test
    void updateStatus_validTransition_IN_PROGRESS_to_RESOLVED_shouldSucceed() {
        openTicket.setStatus(Status.IN_PROGRESS);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.updateStatus(1L, Status.RESOLVED, AGENT_EMAIL, true);

        assertThat(result.getStatus()).isEqualTo(Status.RESOLVED);
    }

    @Test
    void updateStatus_validTransition_RESOLVED_to_IN_PROGRESS_shouldSucceed() {
        openTicket.setStatus(Status.RESOLVED);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.updateStatus(1L, Status.IN_PROGRESS, AGENT_EMAIL, true);

        assertThat(result.getStatus()).isEqualTo(Status.IN_PROGRESS);
    }

    @Test
    void updateStatus_validTransition_RESOLVED_to_CLOSED_shouldSucceed() {
        openTicket.setStatus(Status.RESOLVED);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.updateStatus(1L, Status.CLOSED, AGENT_EMAIL, true);

        assertThat(result.getStatus()).isEqualTo(Status.CLOSED);
    }

    @Test
    void updateStatus_invalidTransition_OPEN_to_RESOLVED_shouldThrow409() {
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));

        assertThatThrownBy(() -> ticketService.updateStatus(1L, Status.RESOLVED, AGENT_EMAIL, true))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("OPEN")
                .hasMessageContaining("RESOLVED");
    }

    @Test
    void updateStatus_CLOSED_terminal_shouldThrow409() {
        openTicket.setStatus(Status.CLOSED);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));

        assertThatThrownBy(() -> ticketService.updateStatus(1L, Status.OPEN, AGENT_EMAIL, true))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void updateStatus_byUser_shouldThrowAccessDeniedException() {
        assertThatThrownBy(() -> ticketService.updateStatus(1L, Status.IN_PROGRESS, USER_EMAIL, false))
                .isInstanceOf(AccessDeniedException.class);
    }

    // --- updatePriority ---

    @Test
    void updatePriority_byAgent_shouldSucceed() {
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.updatePriority(1L, Priority.CRITICAL, AGENT_EMAIL, true);

        assertThat(result.getPriority()).isEqualTo(Priority.CRITICAL);
    }

    @Test
    void updatePriority_byUser_shouldThrowAccessDeniedException() {
        assertThatThrownBy(() -> ticketService.updatePriority(1L, Priority.CRITICAL, USER_EMAIL, false))
                .isInstanceOf(AccessDeniedException.class);
    }

    // --- assignToSelf ---

    @Test
    void assignToSelf_byAgent_shouldSetAssigneeEmail() {
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(openTicket));
        when(ticketRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Ticket result = ticketService.assignToSelf(1L, AGENT_EMAIL, true);

        assertThat(result.getAssigneeEmail()).isEqualTo(AGENT_EMAIL);
    }

    @Test
    void assignToSelf_byUser_shouldThrowAccessDeniedException() {
        assertThatThrownBy(() -> ticketService.assignToSelf(1L, USER_EMAIL, false))
                .isInstanceOf(AccessDeniedException.class);
    }

    // --- Status transitions validation ---

    @Test
    void statusTransition_OPEN_canOnlyGoTo_IN_PROGRESS() {
        assertThat(Status.OPEN.canTransitionTo(Status.IN_PROGRESS)).isTrue();
        assertThat(Status.OPEN.canTransitionTo(Status.RESOLVED)).isFalse();
        assertThat(Status.OPEN.canTransitionTo(Status.CLOSED)).isFalse();
        assertThat(Status.OPEN.canTransitionTo(Status.OPEN)).isFalse();
    }

    @Test
    void statusTransition_CLOSED_isTerminal() {
        assertThat(Status.CLOSED.canTransitionTo(Status.OPEN)).isFalse();
        assertThat(Status.CLOSED.canTransitionTo(Status.IN_PROGRESS)).isFalse();
        assertThat(Status.CLOSED.canTransitionTo(Status.RESOLVED)).isFalse();
        assertThat(Status.CLOSED.canTransitionTo(Status.CLOSED)).isFalse();
    }
}
