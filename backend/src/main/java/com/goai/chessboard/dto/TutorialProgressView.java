package com.goai.chessboard.dto;

import java.util.List;

public record TutorialProgressView(
        int completedCount,
        int totalCount,
        List<TutorialTaskView> tasks
) {
}
