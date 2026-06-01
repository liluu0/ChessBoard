package com.goai.chessboard.dto;

import java.util.List;

public record EngineModeView(
        String currentMode,
        List<String> availableModes
) {
}
