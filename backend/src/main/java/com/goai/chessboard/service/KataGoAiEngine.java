package com.goai.chessboard.service;

import com.goai.chessboard.model.GameState;
import com.goai.chessboard.model.Move;
import com.goai.chessboard.model.StoneColor;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

@Component
public class KataGoAiEngine implements AiEngine {
    private static final String GTP_COLS = "ABCDEFGHJKLMNOPQRST";
    private final AiEngineProperties properties;
    private final Object lock = new Object();

    private Process process;
    private BufferedWriter writer;
    private BufferedReader reader;
    private boolean ready;

    public KataGoAiEngine(AiEngineProperties properties) {
        this.properties = properties;
    }

    @Override
    public String name() {
        return "katago";
    }

    @Override
    public int[] chooseMove(GameState game, StoneColor color) {
        if (!isReady()) return null;
        synchronized (lock) {
            try {
                if (!ensureStarted()) return null;

                if (sendGtp("boardsize " + game.getBoardSize()) == null) return null;
                if (sendGtp("komi 7.5") == null) return null;
                if (sendGtp("clear_board") == null) return null;

                // Dynamic budget: faster in late game, stronger in mid game.
                int moveCount = game.getMoves().size();
                int baseVisits = Math.max(70, properties.getThinkTimeMs() / 18);
                int maxVisits = moveCount > 120 ? Math.max(55, baseVisits - 35) : baseVisits;
                sendGtp("kata-set-param maxVisits " + maxVisits);
                double maxTimeSec = Math.max(0.6, properties.getThinkTimeMs() / 1000.0);
                sendGtp("kata-set-param maxTime " + String.format(java.util.Locale.US, "%.2f", maxTimeSec));

                for (Move mv : game.getMoves()) {
                    String gtpMove = toGtp(game.getBoardSize(), mv.row(), mv.col());
                    if (sendGtp("play " + toGtpColor(mv.color()) + " " + gtpMove) == null) return null;
                }

                String reply = sendGtp("genmove " + toGtpColor(color));
                if (reply == null || reply.isBlank()) return null;
                String normalized = reply.trim().toUpperCase(Locale.ROOT);
                if ("PASS".equals(normalized) || "RESIGN".equals(normalized)) return null;
                return fromGtp(game.getBoardSize(), normalized);
            } catch (Exception e) {
                restart();
                return null;
            }
        }
    }

    public boolean isReady() {
        if (!properties.isEnableKataGo()) return false;
        if (isBlank(properties.getKataGoPath()) || isBlank(properties.getModelPath()) || isBlank(properties.getConfigPath())) {
            return false;
        }
        ready = Files.exists(Path.of(properties.getKataGoPath()))
                && Files.exists(Path.of(properties.getModelPath()))
                && Files.exists(Path.of(properties.getConfigPath()));
        if (ready && !isBlank(properties.getHumanModelPath())) {
            ready = Files.exists(Path.of(properties.getHumanModelPath()));
        }
        return ready;
    }

    private boolean ensureStarted() {
        if (process != null && process.isAlive()) return true;
        return startProcess();
    }

    private boolean startProcess() {
        try {
            List<String> command = new ArrayList<>();
            command.add(properties.getKataGoPath());
            command.add("gtp");
            command.add("-config");
            command.add(properties.getConfigPath());
            command.add("-model");
            command.add(properties.getModelPath());
            if (!isBlank(properties.getHumanModelPath())) {
                command.add("-human-model");
                command.add(properties.getHumanModelPath());
            }

            process = new ProcessBuilder(command).start();
            writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));
            reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            return true;
        } catch (Exception e) {
            stopProcess();
            return false;
        }
    }

    private String sendGtp(String cmd) throws Exception {
        writer.write(cmd);
        writer.newLine();
        writer.newLine();
        writer.flush();

        String first = null;
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.startsWith("=") || line.startsWith("?")) {
                first = line;
                break;
            }
        }
        if (first == null) return null;
        String payload = first.substring(1).trim();
        while ((line = reader.readLine()) != null) {
            if (line.isBlank()) break;
        }
        return first.startsWith("?") ? null : payload;
    }

    private void restart() {
        stopProcess();
    }

    @PreDestroy
    public void shutdown() {
        stopProcess();
    }

    private void stopProcess() {
        try {
            if (writer != null) {
                try {
                    writer.write("quit");
                    writer.newLine();
                    writer.newLine();
                    writer.flush();
                } catch (Exception ignored) {
                }
            }
        } finally {
            writer = null;
            reader = null;
            if (process != null) {
                process.destroy();
                try {
                    process.waitFor(700, TimeUnit.MILLISECONDS);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
            process = null;
        }
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private String toGtpColor(StoneColor color) {
        return color == StoneColor.BLACK ? "b" : "w";
    }

    private String toGtp(int boardSize, int row, int col) {
        char c = GTP_COLS.charAt(col);
        int r = boardSize - row;
        return c + String.valueOf(r);
    }

    private int[] fromGtp(int boardSize, String gtp) {
        if (gtp.length() < 2) return null;
        char c = gtp.charAt(0);
        int col = GTP_COLS.indexOf(c);
        if (col < 0) return null;
        int r = Integer.parseInt(gtp.substring(1));
        int row = boardSize - r;
        if (row < 0 || row >= boardSize || col >= boardSize) return null;
        return new int[]{row, col};
    }
}
