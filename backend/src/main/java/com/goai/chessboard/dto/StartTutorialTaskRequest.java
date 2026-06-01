package com.goai.chessboard.dto;

import jakarta.validation.constraints.Min;

public record StartTutorialTaskRequest(
        @Min(1) int taskId
) {
}
