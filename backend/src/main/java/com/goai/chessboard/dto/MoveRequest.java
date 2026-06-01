package com.goai.chessboard.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record MoveRequest(
        @NotBlank String gameId,
        @Min(0) @Max(18) int row,
        @Min(0) @Max(18) int col
) {
}
