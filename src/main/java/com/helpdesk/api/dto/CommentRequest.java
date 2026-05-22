package com.helpdesk.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Запит на додавання коментаря")
public record CommentRequest(

        @NotBlank(message = "Текст коментаря не може бути порожнім")
        @Size(max = 4000, message = "Коментар не може перевищувати 4000 символів")
        @Schema(description = "Текст коментаря", example = "Перевірте кабель підключення")
        String content
) {}
