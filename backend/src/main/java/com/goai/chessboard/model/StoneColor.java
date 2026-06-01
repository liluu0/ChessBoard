package com.goai.chessboard.model;

public enum StoneColor {
    BLACK,
    WHITE;

    public StoneColor opposite() {
        return this == BLACK ? WHITE : BLACK;
    }
}
