package com.example.football;

public enum Action {
    NORTH(0, -1), SOUTH(0, 1), EAST(1, 0), WEST(-1, 0), STAY(0, 0);

    public final int dx;
    public final int dy;

    Action(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }
}
