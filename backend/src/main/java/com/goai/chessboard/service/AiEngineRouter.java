package com.goai.chessboard.service;

import com.goai.chessboard.model.GameState;
import com.goai.chessboard.model.StoneColor;
import org.springframework.stereotype.Component;

import java.util.concurrent.*;

@Component
public class AiEngineRouter {
    private final KataGoAiEngine kataGoAiEngine;
    private final HeuristicAiEngine heuristicAiEngine;
    private final AiEngineProperties properties;
    private volatile String preferredMode = "heuristic";
    private final ExecutorService aiExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "katago-call");
        t.setDaemon(true);
        return t;
    });

    public AiEngineRouter(KataGoAiEngine kataGoAiEngine, HeuristicAiEngine heuristicAiEngine, AiEngineProperties properties) {
        this.kataGoAiEngine = kataGoAiEngine;
        this.heuristicAiEngine = heuristicAiEngine;
        this.properties = properties;
    }

    public AiMoveDecision chooseMove(GameState game, StoneColor color) {
        if ("heuristic".equalsIgnoreCase(preferredMode)) {
            return new AiMoveDecision(heuristicAiEngine.chooseMove(game, color), heuristicAiEngine.name());
        }

        try {
            if (kataGoAiEngine.isReady()) {
                Future<int[]> fut = aiExecutor.submit(() -> kataGoAiEngine.chooseMove(game, color));
                int[] move = fut.get(Math.max(300, properties.getHardTimeoutMs()), TimeUnit.MILLISECONDS);
                if (move != null) {
                    return new AiMoveDecision(move, kataGoAiEngine.name());
                }
            }
        } catch (TimeoutException ignored) {
            // Hard timeout: fallback immediately.
        } catch (Exception ignored) {
            // Fallback to heuristic engine on any KataGo adapter failure.
        }
        return new AiMoveDecision(heuristicAiEngine.chooseMove(game, color), heuristicAiEngine.name());
    }

    public String getPreferredMode() {
        return preferredMode;
    }

    public void setPreferredMode(String mode) {
        if (mode == null) return;
        String m = mode.trim().toLowerCase();
        if ("heuristic".equals(m) || "katago".equals(m)) {
            this.preferredMode = m;
        }
    }
}
