package com.goai.chessboard.dto;

public record HistoryItem(
        String gameId,
        String createdAt,
        String result,
        String sgfPath
) {
}
