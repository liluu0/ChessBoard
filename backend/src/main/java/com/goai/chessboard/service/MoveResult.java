package com.goai.chessboard.service;

import com.goai.chessboard.model.Move;

import java.util.List;

public record MoveResult(
        List<Move> capturedStones,
        String newKoPoint
) {
}
