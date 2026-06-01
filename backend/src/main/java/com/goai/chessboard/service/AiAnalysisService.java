package com.goai.chessboard.service;

import com.goai.chessboard.model.GameState;
import com.goai.chessboard.model.Move;
import com.goai.chessboard.model.StoneColor;
import org.springframework.stereotype.Service;

@Service
public class AiAnalysisService {
    private final GoRuleService goRuleService;

    public AiAnalysisService(GoRuleService goRuleService) {
        this.goRuleService = goRuleService;
    }

    public CoachAdvice buildAdvice(GameState game, Move lastAiMove) {
        int[] next = goRuleService.findBestMove(game, StoneColor.BLACK);
        Move lastPlayerMove = findLastPlayerMove(game);

        String eval = buildAiEval(game, lastAiMove);
        String commentary = buildCommentary(game, next);
        PlayerMoveReview review = reviewPlayerMove(game, lastPlayerMove, next);

        return new CoachAdvice(
                commentary,
                eval,
                next == null ? null : next[0],
                next == null ? null : next[1],
                review.label(),
                review.issue(),
                review.suggestion()
        );
    }

    private String buildCommentary(GameState game, int[] next) {
        int moveCount = game.getMoves().size();
        String stage = moveCount < 20 ? "布局阶段" : (moveCount < 140 ? "中盘阶段" : "官子阶段");
        if (next == null) {
            return "第" + moveCount + "手，" + stage + "建议先补强薄弱棋块，稳住形状再找先手。";
        }
        int enemyAdj = goRuleService.countAdjacent(game, next[0], next[1], StoneColor.WHITE);
        String reason = enemyAdj >= 2 ? "可直接施压对手" : "方向更好且效率更高";
        return "第" + moveCount + "手，" + stage + "建议考虑(" + next[0] + "," + next[1] + ")，此点" + reason + "。";
    }

    private String buildAiEval(GameState game, Move lastAiMove) {
        if (lastAiMove == null) return "对局刚开始，AI尚未落子。";
        int blackAdj = goRuleService.countAdjacent(game, lastAiMove.row(), lastAiMove.col(), StoneColor.BLACK);
        int whiteAdj = goRuleService.countAdjacent(game, lastAiMove.row(), lastAiMove.col(), StoneColor.WHITE);
        if (blackAdj >= 2 && whiteAdj <= 1) return "AI上一手偏强硬，在压缩你方出头空间。";
        if (whiteAdj >= 2) return "AI上一手以连络为主，先加固自身阵型。";
        return "AI上一手偏均衡，兼顾限制你方与保持弹性。";
    }

    private PlayerMoveReview reviewPlayerMove(GameState game, Move lastPlayerMove, int[] recommended) {
        if (lastPlayerMove == null) {
            return new PlayerMoveReview("待评估", "你还没有有效落子。", "先在角或边的要点落子，建立方向感。");
        }

        int selfAdj = goRuleService.countAdjacent(game, lastPlayerMove.row(), lastPlayerMove.col(), StoneColor.BLACK);
        int enemyAdj = goRuleService.countAdjacent(game, lastPlayerMove.row(), lastPlayerMove.col(), StoneColor.WHITE);

        if (recommended != null && close(lastPlayerMove, recommended, 1)) {
            return new PlayerMoveReview(
                    "好手",
                    "这手与推荐方向一致，兼顾效率与后续发展。",
                    "可继续沿此方向扩张，优先抢先手要点。"
            );
        }
        if (enemyAdj >= 3 && selfAdj == 0) {
            return new PlayerMoveReview(
                    "坏手",
                    "这手过深且缺少接应，容易被对手围攻。",
                    suggestionByRecommended(recommended, "建议先补形或连络，再考虑深入。")
            );
        }
        if (selfAdj == 0 && enemyAdj == 0) {
            return new PlayerMoveReview(
                    "疑问手",
                    "这手偏空，未形成实质攻守价值。",
                    suggestionByRecommended(recommended, "建议走向对抗点或连络点。")
            );
        }
        if (selfAdj >= 2) {
            return new PlayerMoveReview(
                    "好手",
                    "这手连络性好，提升了整体厚度。",
                    "下一步可考虑从厚势向外施压。"
            );
        }
        return new PlayerMoveReview(
                "疑问手",
                "这手可下，但效率一般，后续需要补强。",
                suggestionByRecommended(recommended, "可尝试更主动的方向点。")
        );
    }

    private String suggestionByRecommended(int[] recommended, String fallback) {
        if (recommended == null) return fallback;
        return "如果重下，优先考虑(" + recommended[0] + "," + recommended[1] + ")。";
    }

    private boolean close(Move move, int[] point, int d) {
        return Math.abs(move.row() - point[0]) <= d && Math.abs(move.col() - point[1]) <= d;
    }

    private Move findLastPlayerMove(GameState game) {
        for (int i = game.getMoves().size() - 1; i >= 0; i--) {
            Move move = game.getMoves().get(i);
            if (move.color() == StoneColor.BLACK) return move;
        }
        return null;
    }

    private record PlayerMoveReview(String label, String issue, String suggestion) {
    }
}
