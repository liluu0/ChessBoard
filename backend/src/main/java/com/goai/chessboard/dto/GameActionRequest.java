package com.goai.chessboard.dto;

import jakarta.validation.constraints.NotBlank;

public record GameActionRequest(@NotBlank String gameId) {
}
