package com.goai.chessboard.service;

public record CoachAdvice(
        String commentary,
        String aiMoveEvaluation,
        Integer recommendedRow,
        Integer recommendedCol,
        String playerMoveLabel,
        String playerMoveIssue,
        String playerMoveSuggestion
) {
}
