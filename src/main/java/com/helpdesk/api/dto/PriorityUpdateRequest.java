package com.helpdesk.api.dto;

import com.helpdesk.domain.enums.Priority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Запит на зміну пріоритету тікету")
public record PriorityUpdateRequest(

        @NotNull(message = "Пріоритет обов'язковий")
        @Schema(description = "Новий пріоритет", example = "CRITICAL")
        Priority priority
) {}
