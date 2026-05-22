package com.helpdesk.api.dto;

import com.helpdesk.domain.enums.Priority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Запит на створення тікету")
public record TicketRequest(

        @NotBlank(message = "Назва не може бути порожньою")
        @Size(max = 255, message = "Назва не може перевищувати 255 символів")
        @Schema(description = "Назва тікету", example = "Не працює принтер")
        String title,

        @NotBlank(message = "Опис не може бути порожнім")
        @Schema(description = "Опис проблеми", example = "Принтер не друкує документи")
        String description,

        @NotNull(message = "Пріоритет обов'язковий")
        @Schema(description = "Пріоритет", example = "HIGH")
        Priority priority
) {}
