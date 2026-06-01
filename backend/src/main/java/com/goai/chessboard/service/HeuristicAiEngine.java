package com.goai.chessboard.service;

import com.goai.chessboard.model.GameState;
import com.goai.chessboard.model.StoneColor;
import org.springframework.stereotype.Component;

@Component
public class HeuristicAiEngine implements AiEngine {
    private final GoRuleService goRuleService;

    public HeuristicAiEngine(GoRuleService goRuleService) {
        this.goRuleService = goRuleService;
    }

    @Override
    public String name() {
        return "heuristic";
    }

    @Override
    public int[] chooseMove(GameState game, StoneColor color) {
        return goRuleService.findBestMove(game, color);
    }
}
