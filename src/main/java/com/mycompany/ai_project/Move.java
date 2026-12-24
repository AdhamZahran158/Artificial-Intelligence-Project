package com.mycompany.ai_project;

import java.util.Objects;

/** A pawn destination or an anchored, two-edge wall. Coordinates are zero-based. */
public final class Move {
    public enum Kind { PAWN, HORIZONTAL, VERTICAL }
    public final Kind kind;
    public final int row, col;

    public Move(Kind kind, int row, int col) {
        this.kind = Objects.requireNonNull(kind);
        this.row = row;
        this.col = col;
    }

    public boolean isWall() { return kind != Kind.PAWN; }

    @Override public boolean equals(Object other) {
        if (!(other instanceof Move)) return false;
        Move m = (Move) other;
        return kind == m.kind && row == m.row && col == m.col;
    }

    @Override public int hashCode() { return Objects.hash(kind, row, col); }

    @Override public String toString() {
        return kind + " " + row + " " + col;
    }
}
