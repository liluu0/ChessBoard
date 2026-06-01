package com.goai.chessboard.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class GameState {
    private final String gameId;
    private final int boardSize;
    private final StoneColor[][] board;
    private final List<Move> moves;
    private final List<AppliedMove> appliedMoves;
    private StoneColor currentTurn;
    private boolean paused;
    private String koPoint;
    private final Instant createdAt;

    public GameState(int boardSize) {
        this.gameId = UUID.randomUUID().toString();
        this.boardSize = boardSize;
        this.board = new StoneColor[boardSize][boardSize];
        this.moves = new ArrayList<>();
        this.appliedMoves = new ArrayList<>();
        this.currentTurn = StoneColor.BLACK;
        this.paused = false;
        this.koPoint = null;
        this.createdAt = Instant.now();
    }

    public String getGameId() { return gameId; }
    public int getBoardSize() { return boardSize; }
    public StoneColor[][] getBoard() { return board; }
    public List<Move> getMoves() { return moves; }
    public List<AppliedMove> getAppliedMoves() { return appliedMoves; }
    public StoneColor getCurrentTurn() { return currentTurn; }
    public void setCurrentTurn(StoneColor currentTurn) { this.currentTurn = currentTurn; }
    public boolean isPaused() { return paused; }
    public void setPaused(boolean paused) { this.paused = paused; }
    public String getKoPoint() { return koPoint; }
    public void setKoPoint(String koPoint) { this.koPoint = koPoint; }
    public Instant getCreatedAt() { return createdAt; }
}
