package com.helpdesk.api.dto;

import com.helpdesk.domain.enums.Status;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Запит на зміну статусу тікету")
public record StatusUpdateRequest(

        @NotNull(message = "Статус обов'язковий")
        @Schema(description = "Новий статус", example = "IN_PROGRESS")
        Status status
) {}
