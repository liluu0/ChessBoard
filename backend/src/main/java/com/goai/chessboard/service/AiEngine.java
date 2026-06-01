package com.goai.chessboard.service;

import com.goai.chessboard.model.GameState;
import com.goai.chessboard.model.StoneColor;

public interface AiEngine {
    String name();

    int[] chooseMove(GameState game, StoneColor color);
}
