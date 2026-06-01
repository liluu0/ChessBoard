package com.goai.chessboard.service;

import com.goai.chessboard.dto.GameView;
import com.goai.chessboard.dto.HistoryItem;
import com.goai.chessboard.model.AppliedMove;
import com.goai.chessboard.model.GameState;
import com.goai.chessboard.model.Move;
import com.goai.chessboard.model.StoneColor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameService {
    private final Map<String, GameState> games = new ConcurrentHashMap<>();
    private final GoRuleService ruleService;
    private final AiAnalysisService aiAnalysisService;
    private final TutorialService tutorialService;
    private final AiEngineRouter aiEngineRouter;

    public GameService(
            GoRuleService ruleService,
            AiAnalysisService aiAnalysisService,
            TutorialService tutorialService,
            AiEngineRouter aiEngineRouter
    ) {
        this.ruleService = ruleService;
        this.aiAnalysisService = aiAnalysisService;
        this.tutorialService = tutorialService;
        this.aiEngineRouter = aiEngineRouter;
    }

    public GameView createGame(int boardSize) {
        GameState game = new GameState(boardSize);
        games.put(game.getGameId(), game);
        return toView(game, aiAnalysisService.buildAdvice(game, null), "heuristic");
    }

    public GameView getGame(String gameId) {
        GameState game = requireGame(gameId);
        return toView(game, aiAnalysisService.buildAdvice(game, findLastAiMove(game)), "heuristic");
    }

    public GameView playerMove(String gameId, int row, int col) {
        GameState game = requireGame(gameId);
        if (game.isPaused()) {
            throw new IllegalStateException("对局已暂停，无法落子");
        }

        MoveResult playerResult = applyOneMove(game, row, col, StoneColor.BLACK);
        tutorialService.onPlayerMove(game, row, col, playerResult.capturedStones().size(), playerResult.newKoPoint() != null);

        AiMoveDecision decision = aiEngineRouter.chooseMove(game, StoneColor.WHITE);
        int[] aiMove = decision.move();
        String engineUsed = decision.engineUsed();
        Move lastAiMove = null;
        if (aiMove != null) {
            applyOneMove(game, aiMove[0], aiMove[1], StoneColor.WHITE);
            lastAiMove = new Move(aiMove[0], aiMove[1], StoneColor.WHITE);
        }
        return toView(game, aiAnalysisService.buildAdvice(game, lastAiMove), engineUsed);
    }

    public GameView undo(String gameId) {
        GameState game = requireGame(gameId);
        if (game.getAppliedMoves().size() < 2) {
            throw new IllegalStateException("当前无法悔棋");
        }
        rollbackLastMove(game);
        rollbackLastMove(game);
        game.setCurrentTurn(StoneColor.BLACK);
        return toView(game, aiAnalysisService.buildAdvice(game, findLastAiMove(game)), "heuristic");
    }

    public GameView pause(String gameId) {
        GameState game = requireGame(gameId);
        game.setPaused(true);
        return toView(game, aiAnalysisService.buildAdvice(game, findLastAiMove(game)), "heuristic");
    }

    public GameView resume(String gameId) {
        GameState game = requireGame(gameId);
        game.setPaused(false);
        return toView(game, aiAnalysisService.buildAdvice(game, findLastAiMove(game)), "heuristic");
    }

    public GameView refreshCommentary(String gameId) {
        GameState game = requireGame(gameId);
        return toView(game, aiAnalysisService.buildAdvice(game, findLastAiMove(game)), "heuristic");
    }

    public List<HistoryItem> listHistory() {
        return List.of();
    }

    private MoveResult applyOneMove(GameState game, int row, int col, StoneColor color) {
        String previousKoPoint = game.getKoPoint();
        MoveResult result = ruleService.applyMove(game, row, col, color);
        Move move = new Move(row, col, color);
        game.getMoves().add(move);
        game.getAppliedMoves().add(new AppliedMove(move, result.capturedStones(), previousKoPoint));
        game.setKoPoint(result.newKoPoint());
        game.setCurrentTurn(color.opposite());
        return result;
    }

    private void rollbackLastMove(GameState game) {
        AppliedMove applied = game.getAppliedMoves().remove(game.getAppliedMoves().size() - 1);
        Move move = applied.move();
        game.getBoard()[move.row()][move.col()] = null;
        game.getMoves().remove(game.getMoves().size() - 1);
        for (Move captured : applied.capturedStones()) {
            game.getBoard()[captured.row()][captured.col()] = captured.color();
        }
        game.setKoPoint(applied.previousKoPoint());
    }

    private GameState requireGame(String gameId) {
        GameState game = games.get(gameId);
        if (game == null) {
            throw new IllegalArgumentException("对局不存在");
        }
        return game;
    }

    private Move findLastAiMove(GameState game) {
        for (int i = game.getMoves().size() - 1; i >= 0; i--) {
            Move move = game.getMoves().get(i);
            if (move.color() == StoneColor.WHITE) return move;
        }
        return null;
    }

    private GameView toView(GameState game, CoachAdvice advice, String aiEngineUsed) {
        return new GameView(
                game.getGameId(),
                game.getBoardSize(),
                game.getCurrentTurn(),
                game.isPaused(),
                game.getBoard(),
                game.getMoves(),
                advice.commentary(),
                advice.aiMoveEvaluation(),
                advice.recommendedRow(),
                advice.recommendedCol(),
                aiEngineUsed,
                advice.playerMoveLabel(),
                advice.playerMoveIssue(),
                advice.playerMoveSuggestion()
        );
    }
}
