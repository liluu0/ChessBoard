package com.goai.chessboard.dto;

import com.goai.chessboard.model.Move;
import com.goai.chessboard.model.StoneColor;

import java.util.List;

public record GameView(
        String gameId,
        int boardSize,
        StoneColor currentTurn,
        boolean paused,
        StoneColor[][] board,
        List<Move> moves,
        String aiCommentary,
        String aiMoveEvaluation,
        Integer recommendedRow,
        Integer recommendedCol,
        String aiEngineUsed,
        String playerMoveLabel,
        String playerMoveIssue,
        String playerMoveSuggestion
) {
}
