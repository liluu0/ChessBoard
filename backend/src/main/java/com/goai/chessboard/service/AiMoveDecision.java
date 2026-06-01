package com.goai.chessboard.service;

public record AiMoveDecision(
        int[] move,
        String engineUsed
) {
}
