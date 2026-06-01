package com.goai.chessboard.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record CreateGameRequest(
        @Min(19) @Max(19) int boardSize
) {
}
