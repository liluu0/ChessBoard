package com.goai.chessboard.service;

import com.goai.chessboard.model.GameState;
import com.goai.chessboard.model.Move;
import com.goai.chessboard.model.StoneColor;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class GoRuleService {
    public boolean isLegalMove(GameState game, int row, int col, StoneColor color) {
        return isLegalMoveOnState(game.getBoard(), game.getKoPoint(), game.getBoardSize(), row, col, color);
    }

    public MoveResult applyMove(GameState game, int row, int col, StoneColor color) {
        SimResult sim = simulateMove(game.getBoard(), game.getKoPoint(), game.getBoardSize(), row, col, color);
        if (!sim.legal) {
            throw new IllegalArgumentException("当前位置不可落子");
        }

        StoneColor[][] board = game.getBoard();
        board[row][col] = color;
        for (Move captured : sim.captured) {
            board[captured.row()][captured.col()] = null;
        }
        return new MoveResult(sim.captured, sim.newKoPoint);
    }

    public int[] findBestMove(GameState game, StoneColor color) {
        Set<String> candidates = generateCandidates(game.getBoard(), game.getBoardSize());
        int[] forced = findForcedTacticalMove(game, color, candidates);
        if (forced != null) {
            return forced;
        }

        int[] best = null;
        int bestScore = Integer.MIN_VALUE;

        for (String p : candidates) {
            int[] rc = parsePoint(p);
            int r = rc[0], c = rc[1];
            SimResult first = simulateMove(game.getBoard(), game.getKoPoint(), game.getBoardSize(), r, c, color);
            if (!first.legal) continue;

            int myScore = evaluateBoard(first.boardAfter, game.getBoardSize(), color);
            int oppBest = opponentBestScore(first.boardAfter, first.newKoPoint, game.getBoardSize(), color.opposite());
            int score = myScore - (int) (0.65 * oppBest);

            // Tactical bias: immediate captures and atari pressure.
            score += first.captured.size() * 55;
            score += localAtariPressure(first.boardAfter, game.getBoardSize(), r, c, color) * 12;
            score += defendUrgentGroups(game, r, c, color) * 25;
            score -= selfDangerPenalty(first.boardAfter, game.getBoardSize(), r, c, color);

            if (score > bestScore) {
                bestScore = score;
                best = new int[]{r, c};
            }
        }
        return best;
    }

    public int countAdjacent(GameState game, int row, int col, StoneColor color) {
        int count = 0;
        for (int[] p : adjacent(game.getBoardSize(), row, col)) {
            if (game.getBoard()[p[0]][p[1]] == color) count++;
        }
        return count;
    }

    public boolean isInside(GameState game, int row, int col) {
        return row >= 0 && row < game.getBoardSize() && col >= 0 && col < game.getBoardSize();
    }

    public boolean isEmpty(GameState game, int row, int col) {
        return game.getBoard()[row][col] == null;
    }

    private int opponentBestScore(StoneColor[][] board, String koPoint, int size, StoneColor opponent) {
        Set<String> candidates = generateCandidates(board, size);
        int best = Integer.MIN_VALUE;
        for (String p : candidates) {
            int[] rc = parsePoint(p);
            SimResult sim = simulateMove(board, koPoint, size, rc[0], rc[1], opponent);
            if (!sim.legal) continue;
            int score = evaluateBoard(sim.boardAfter, size, opponent) + sim.captured.size() * 35;
            if (score > best) best = score;
        }
        return best == Integer.MIN_VALUE ? 0 : best;
    }

    private int evaluateBoard(StoneColor[][] board, int size, StoneColor me) {
        StoneColor opp = me.opposite();
        int score = 0;
        int center = size / 2;

        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                StoneColor at = board[r][c];
                if (at == null) continue;
                int centerWeight = Math.max(0, 8 - (Math.abs(r - center) + Math.abs(c - center)));
                int adjFriend = countAdjacentOnBoard(board, size, r, c, at);
                int libs = countLiberties(board, r, c);

                int stoneScore = 8 + centerWeight + adjFriend * 2 + libs * 2;
                if (libs == 1) stoneScore -= 18;
                if (libs == 2) stoneScore -= 6;

                if (at == me) score += stoneScore;
                else if (at == opp) score -= stoneScore;
            }
        }

        // Opening structure bonus for corners and side extensions.
        score += openingPatternBonus(board, size, me);
        score -= openingPatternBonus(board, size, opp);
        return score;
    }

    private int openingPatternBonus(StoneColor[][] board, int size, StoneColor color) {
        int[][] key = {{3, 3}, {3, size - 4}, {size - 4, 3}, {size - 4, size - 4}, {size / 2, size / 2}};
        int bonus = 0;
        for (int i = 0; i < key.length; i++) {
            int r = key[i][0], c = key[i][1];
            if (r < 0 || c < 0 || r >= size || c >= size) continue;
            if (board[r][c] == color) {
                bonus += (i < 4 ? 12 : 8);
            }
        }
        return bonus;
    }

    private int localAtariPressure(StoneColor[][] board, int size, int row, int col, StoneColor me) {
        int value = 0;
        StoneColor enemy = me.opposite();
        for (int[] p : adjacent(size, row, col)) {
            if (board[p[0]][p[1]] == enemy) {
                int libs = countLiberties(board, p[0], p[1]);
                if (libs == 1) value += 3;
                else if (libs == 2) value += 1;
            }
        }
        return value;
    }

    private boolean isLegalMoveOnState(StoneColor[][] board, String koPoint, int size, int row, int col, StoneColor color) {
        SimResult sim = simulateMove(board, koPoint, size, row, col, color);
        return sim.legal;
    }

    private SimResult simulateMove(StoneColor[][] source, String koPoint, int size, int row, int col, StoneColor color) {
        if (row < 0 || row >= size || col < 0 || col >= size) {
            return SimResult.illegal();
        }
        if (source[row][col] != null) {
            return SimResult.illegal();
        }
        if (toPoint(row, col).equals(koPoint)) {
            return SimResult.illegal();
        }

        StoneColor[][] board = cloneBoard(source);
        board[row][col] = color;
        StoneColor enemy = color.opposite();

        List<Move> captured = new ArrayList<>();
        for (int[] n : adjacent(size, row, col)) {
            if (board[n[0]][n[1]] == enemy && countLiberties(board, n[0], n[1]) == 0) {
                captured.addAll(removeGroup(board, n[0], n[1]));
            }
        }
        if (countLiberties(board, row, col) <= 0) {
            return SimResult.illegal();
        }

        String newKoPoint = null;
        if (captured.size() == 1) {
            Group own = collectGroup(board, row, col);
            if (own.stones().size() == 1 && own.liberties() == 1) {
                Move one = captured.get(0);
                newKoPoint = toPoint(one.row(), one.col());
            }
        }
        return SimResult.legal(board, captured, newKoPoint);
    }

    private Set<String> generateCandidates(StoneColor[][] board, int size) {
        Set<String> set = new HashSet<>();
        boolean hasStone = false;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (board[r][c] == null) continue;
                hasStone = true;
                for (int dr = -2; dr <= 2; dr++) {
                    for (int dc = -2; dc <= 2; dc++) {
                        int nr = r + dr, nc = c + dc;
                        if (nr < 0 || nr >= size || nc < 0 || nc >= size) continue;
                        if (board[nr][nc] == null) set.add(toPoint(nr, nc));
                    }
                }
            }
        }
        if (!hasStone) {
            set.add(toPoint(size / 2, size / 2));
            set.add(toPoint(3, 3));
            set.add(toPoint(3, size - 4));
            set.add(toPoint(size - 4, 3));
            set.add(toPoint(size - 4, size - 4));
        }
        return set;
    }

    private int[] findForcedTacticalMove(GameState game, StoneColor color, Set<String> candidates) {
        int[] bestCapture = null;
        int bestCaptured = 0;
        // 1) Immediate biggest capture.
        for (String p : candidates) {
            int[] rc = parsePoint(p);
            SimResult sim = simulateMove(game.getBoard(), game.getKoPoint(), game.getBoardSize(), rc[0], rc[1], color);
            if (!sim.legal) continue;
            int cap = sim.captured.size();
            if (cap > bestCaptured) {
                bestCaptured = cap;
                bestCapture = rc;
            }
        }
        if (bestCaptured >= 2) return bestCapture;

        // 2) Save own stones in atari if possible.
        int[] rescue = findRescueMove(game, color, candidates);
        if (rescue != null) return rescue;

        // 3) Put enemy in atari with shape gain.
        int[] atariAttack = findAtariAttackMove(game, color, candidates);
        if (atariAttack != null) return atariAttack;

        return bestCapture; // maybe single capture
    }

    private int[] findRescueMove(GameState game, StoneColor color, Set<String> candidates) {
        StoneColor[][] board = game.getBoard();
        int size = game.getBoardSize();
        int bestScore = Integer.MIN_VALUE;
        int[] best = null;
        for (String p : candidates) {
            int[] rc = parsePoint(p);
            SimResult sim = simulateMove(board, game.getKoPoint(), size, rc[0], rc[1], color);
            if (!sim.legal) continue;
            int score = defendUrgentGroups(game, rc[0], rc[1], color) * 30 + sim.captured.size() * 10;
            if (score > bestScore) {
                bestScore = score;
                best = rc;
            }
        }
        return bestScore >= 60 ? best : null;
    }

    private int[] findAtariAttackMove(GameState game, StoneColor color, Set<String> candidates) {
        StoneColor enemy = color.opposite();
        int[] best = null;
        int bestScore = Integer.MIN_VALUE;
        for (String p : candidates) {
            int[] rc = parsePoint(p);
            SimResult sim = simulateMove(game.getBoard(), game.getKoPoint(), game.getBoardSize(), rc[0], rc[1], color);
            if (!sim.legal) continue;
            int atari = 0;
            for (int[] n : adjacent(game.getBoardSize(), rc[0], rc[1])) {
                if (sim.boardAfter[n[0]][n[1]] == enemy) {
                    int libs = countLiberties(sim.boardAfter, n[0], n[1]);
                    if (libs == 1) atari++;
                }
            }
            int score = atari * 20 + sim.captured.size() * 12;
            if (score > bestScore) {
                bestScore = score;
                best = rc;
            }
        }
        return bestScore >= 20 ? best : null;
    }

    private int defendUrgentGroups(GameState game, int row, int col, StoneColor color) {
        int value = 0;
        for (int[] n : adjacent(game.getBoardSize(), row, col)) {
            if (game.getBoard()[n[0]][n[1]] == color) {
                int libs = countLiberties(game.getBoard(), n[0], n[1]);
                if (libs == 1) value += 3;
                else if (libs == 2) value += 1;
            }
        }
        return value;
    }

    private int selfDangerPenalty(StoneColor[][] boardAfter, int size, int row, int col, StoneColor color) {
        if (boardAfter[row][col] != color) return 0;
        int libs = countLiberties(boardAfter, row, col);
        if (libs <= 1) return 120;
        if (libs == 2) return 35;
        return 0;
    }

    private int[] parsePoint(String point) {
        String[] arr = point.split(",");
        return new int[]{Integer.parseInt(arr[0]), Integer.parseInt(arr[1])};
    }

    private int countAdjacentOnBoard(StoneColor[][] board, int size, int row, int col, StoneColor color) {
        int count = 0;
        for (int[] p : adjacent(size, row, col)) {
            if (board[p[0]][p[1]] == color) count++;
        }
        return count;
    }

    private StoneColor[][] cloneBoard(StoneColor[][] source) {
        int size = source.length;
        StoneColor[][] copy = new StoneColor[size][size];
        for (int r = 0; r < size; r++) {
            System.arraycopy(source[r], 0, copy[r], 0, size);
        }
        return copy;
    }

    private int countLiberties(StoneColor[][] board, int row, int col) {
        Group group = collectGroup(board, row, col);
        return group.liberties();
    }

    private Group collectGroup(StoneColor[][] board, int row, int col) {
        StoneColor color = board[row][col];
        if (color == null) return new Group(List.of(), 0);

        int size = board.length;
        boolean[][] visited = new boolean[size][size];
        boolean[][] libertySeen = new boolean[size][size];
        Deque<int[]> queue = new ArrayDeque<>();
        List<int[]> stones = new ArrayList<>();
        int liberties = 0;

        visited[row][col] = true;
        queue.add(new int[]{row, col});

        while (!queue.isEmpty()) {
            int[] cur = queue.poll();
            stones.add(cur);
            for (int[] n : adjacent(size, cur[0], cur[1])) {
                int nr = n[0], nc = n[1];
                StoneColor at = board[nr][nc];
                if (at == null) {
                    if (!libertySeen[nr][nc]) {
                        libertySeen[nr][nc] = true;
                        liberties++;
                    }
                } else if (at == color && !visited[nr][nc]) {
                    visited[nr][nc] = true;
                    queue.add(new int[]{nr, nc});
                }
            }
        }
        return new Group(stones, liberties);
    }

    private List<Move> removeGroup(StoneColor[][] board, int row, int col) {
        StoneColor color = board[row][col];
        if (color == null) return List.of();
        Group group = collectGroup(board, row, col);
        List<Move> removed = new ArrayList<>();
        for (int[] p : group.stones()) {
            board[p[0]][p[1]] = null;
            removed.add(new Move(p[0], p[1], color));
        }
        return removed;
    }

    private List<int[]> adjacent(int size, int row, int col) {
        List<int[]> points = new ArrayList<>(4);
        if (row + 1 < size) points.add(new int[]{row + 1, col});
        if (row - 1 >= 0) points.add(new int[]{row - 1, col});
        if (col + 1 < size) points.add(new int[]{row, col + 1});
        if (col - 1 >= 0) points.add(new int[]{row, col - 1});
        return points;
    }

    private String toPoint(int row, int col) {
        return row + "," + col;
    }

    private record Group(List<int[]> stones, int liberties) {}

    private static final class SimResult {
        private final boolean legal;
        private final StoneColor[][] boardAfter;
        private final List<Move> captured;
        private final String newKoPoint;

        private SimResult(boolean legal, StoneColor[][] boardAfter, List<Move> captured, String newKoPoint) {
            this.legal = legal;
            this.boardAfter = boardAfter;
            this.captured = captured;
            this.newKoPoint = newKoPoint;
        }

        static SimResult illegal() {
            return new SimResult(false, null, List.of(), null);
        }

        static SimResult legal(StoneColor[][] boardAfter, List<Move> captured, String newKoPoint) {
            return new SimResult(true, boardAfter, captured, newKoPoint);
        }
    }
}
