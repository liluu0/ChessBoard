package com.goai.chessboard.model;

import java.util.List;

public record AppliedMove(
        Move move,
        List<Move> capturedStones,
        String previousKoPoint
) {
}
