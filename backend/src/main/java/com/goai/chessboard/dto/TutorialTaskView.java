package com.goai.chessboard.dto;

public record TutorialTaskView(
        int id,
        String title,
        String goal,
        String ruleTip,
        boolean started,
        boolean completed
) {
}
