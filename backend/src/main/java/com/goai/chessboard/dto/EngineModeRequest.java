package com.goai.chessboard.dto;

import jakarta.validation.constraints.NotBlank;

public record EngineModeRequest(@NotBlank String mode) {
}
