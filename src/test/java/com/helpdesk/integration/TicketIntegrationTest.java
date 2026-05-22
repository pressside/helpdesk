package com.helpdesk.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.helpdesk.domain.entity.Ticket;
import com.helpdesk.domain.enums.Priority;
import com.helpdesk.domain.enums.Status;
import com.helpdesk.domain.repository.CommentRepository;
import com.helpdesk.domain.repository.TicketRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Testcontainers
@TestMethodOrder(MethodOrderer.DisplayName.class)
class TicketIntegrationTest {

    // Docker Desktop 29.x requires API 1.44+. TestContainers uses a shaded docker-java
    // that reads "api.version" system property — set it before containers start.
    static {
        System.setProperty("api.version", "1.44");
    }

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("helpdesk_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired TicketRepository ticketRepository;
    @Autowired CommentRepository commentRepository;

    @BeforeEach
    void cleanDatabase() {
        commentRepository.deleteAll();
        ticketRepository.deleteAll();
    }

    // ─── helpers ──────────────────────────────────────────────────────────────

    private Ticket savedTicket(String ownerEmail, Status status) {
        Ticket t = new Ticket();
        t.setTitle("Test ticket");
        t.setDescription("Test description");
        t.setPriority(Priority.MEDIUM);
        t.setStatus(status);
        t.setOwnerEmail(ownerEmail);
        return ticketRepository.save(t);
    }

    private String json(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    // ─── US1: Create ticket ───────────────────────────────────────────────────

    @Test
    @DisplayName("US1 [+] User creates a ticket → 201")
    @WithMockUser(username = "user@gmail.com", roles = "USER")
    void us1_createTicket_shouldReturn201() throws Exception {
        String body = json(Map.of("title", "Не працює принтер",
                "description", "Принтер видає помилку",
                "priority", "HIGH"));

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Не працює принтер"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.ownerEmail").value("user@gmail.com"));

        assertThat(ticketRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("US1 [-] Unauthenticated request → 401")
    void us1_createTicket_withoutAuth_shouldReturn401() throws Exception {
        String body = json(Map.of("title", "T", "description", "D", "priority", "LOW"));

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("US1 [-] Missing required field → 400")
    @WithMockUser(username = "user@gmail.com", roles = "USER")
    void us1_createTicket_missingTitle_shouldReturn400() throws Exception {
        String body = json(Map.of("description", "Desc", "priority", "LOW"));

        mockMvc.perform(post("/api/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    // ─── US2: List tickets ────────────────────────────────────────────────────

    @Test
    @DisplayName("US2 [+] User sees only own tickets")
    @WithMockUser(username = "user@gmail.com", roles = "USER")
    void us2_listTickets_userSeesOnlyOwn() throws Exception {
        savedTicket("user@gmail.com", Status.OPEN);
        savedTicket("other@gmail.com", Status.OPEN);

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ownerEmail").value("user@gmail.com"));
    }

    @Test
    @DisplayName("US2 [+] Agent sees all tickets")
    @WithMockUser(username = "agent@support.com", roles = "AGENT")
    void us2_listTickets_agentSeesAll() throws Exception {
        savedTicket("user@gmail.com", Status.OPEN);
        savedTicket("other@gmail.com", Status.OPEN);

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    // ─── US3: Change status ───────────────────────────────────────────────────

    @Test
    @DisplayName("US3 [+] Agent changes status OPEN → IN_PROGRESS → 200")
    @WithMockUser(username = "agent@support.com", roles = "AGENT")
    void us3_changeStatus_validTransition_shouldReturn200() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);
        String body = json(Map.of("status", "IN_PROGRESS"));

        mockMvc.perform(patch("/api/tickets/" + t.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    @DisplayName("US3 [-] Invalid transition OPEN → CLOSED → 409")
    @WithMockUser(username = "agent@support.com", roles = "AGENT")
    void us3_changeStatus_invalidTransition_shouldReturn409() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);
        String body = json(Map.of("status", "CLOSED"));

        mockMvc.perform(patch("/api/tickets/" + t.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    @DisplayName("US3 [-] User tries to change status → 403")
    @WithMockUser(username = "user@gmail.com", roles = "USER")
    void us3_changeStatus_byUser_shouldReturn403() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);
        String body = json(Map.of("status", "IN_PROGRESS"));

        mockMvc.perform(patch("/api/tickets/" + t.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    // ─── US4: Change priority ─────────────────────────────────────────────────

    @Test
    @DisplayName("US4 [+] Agent changes priority → 200")
    @WithMockUser(username = "agent@support.com", roles = "AGENT")
    void us4_changePriority_byAgent_shouldReturn200() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);
        String body = json(Map.of("priority", "CRITICAL"));

        mockMvc.perform(patch("/api/tickets/" + t.getId() + "/priority")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priority").value("CRITICAL"));
    }

    @Test
    @DisplayName("US4 [-] User tries to change priority → 403")
    @WithMockUser(username = "user@gmail.com", roles = "USER")
    void us4_changePriority_byUser_shouldReturn403() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);
        String body = json(Map.of("priority", "CRITICAL"));

        mockMvc.perform(patch("/api/tickets/" + t.getId() + "/priority")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    // ─── US5: Assign ticket ───────────────────────────────────────────────────

    @Test
    @DisplayName("US5 [+] Agent assigns ticket to self → 200")
    @WithMockUser(username = "agent@support.com", roles = "AGENT")
    void us5_assignToSelf_byAgent_shouldReturn200() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);

        mockMvc.perform(patch("/api/tickets/" + t.getId() + "/assign"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeEmail").value("agent@support.com"));
    }

    @Test
    @DisplayName("US5 [-] User tries to assign → 403")
    @WithMockUser(username = "user@gmail.com", roles = "USER")
    void us5_assignToSelf_byUser_shouldReturn403() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);

        mockMvc.perform(patch("/api/tickets/" + t.getId() + "/assign"))
                .andExpect(status().isForbidden());
    }

    // ─── US6: Add comment ─────────────────────────────────────────────────────

    @Test
    @DisplayName("US6 [+] User adds comment to own ticket → 201")
    @WithMockUser(username = "user@gmail.com", roles = "USER")
    void us6_addComment_toOwnTicket_shouldReturn201() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);
        String body = json(Map.of("content", "Проблема ще не вирішена"));

        mockMvc.perform(post("/api/tickets/" + t.getId() + "/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value("Проблема ще не вирішена"))
                .andExpect(jsonPath("$.authorEmail").value("user@gmail.com"));
    }

    @Test
    @DisplayName("US6 [+] Agent adds comment to any ticket → 201")
    @WithMockUser(username = "agent@support.com", roles = "AGENT")
    void us6_addComment_agentToAnyTicket_shouldReturn201() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);
        String body = json(Map.of("content", "Розглядаємо вашу заявку"));

        mockMvc.perform(post("/api/tickets/" + t.getId() + "/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorEmail").value("agent@support.com"));
    }

    @Test
    @DisplayName("US6 [-] User adds comment to someone else's ticket → 403")
    @WithMockUser(username = "other@gmail.com", roles = "USER")
    void us6_addComment_toOtherUsersTicket_shouldReturn403() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);
        String body = json(Map.of("content", "Мій коментар"));

        mockMvc.perform(post("/api/tickets/" + t.getId() + "/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    // ─── US7: Ticket details ──────────────────────────────────────────────────

    @Test
    @DisplayName("US7 [+] Owner views own ticket with comments → 200")
    @WithMockUser(username = "user@gmail.com", roles = "USER")
    void us7_viewTicketDetail_asOwner_shouldReturn200() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);

        mockMvc.perform(get("/api/tickets/" + t.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(t.getId()))
                .andExpect(jsonPath("$.title").value("Test ticket"))
                .andExpect(jsonPath("$.comments").isArray());
    }

    @Test
    @DisplayName("US7 [-] User views someone else's ticket → 403")
    @WithMockUser(username = "other@gmail.com", roles = "USER")
    void us7_viewTicketDetail_asOtherUser_shouldReturn403() throws Exception {
        Ticket t = savedTicket("user@gmail.com", Status.OPEN);

        mockMvc.perform(get("/api/tickets/" + t.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("US7 [-] Ticket not found → 404")
    @WithMockUser(username = "user@gmail.com", roles = "USER")
    void us7_viewTicketDetail_notFound_shouldReturn404() throws Exception {
        mockMvc.perform(get("/api/tickets/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
