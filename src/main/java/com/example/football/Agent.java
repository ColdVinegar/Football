package com.example.football;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class Agent {
    private final int id;
    private final Team team;
    private int x;
    private int y;
    private final Map<String, double[]> q = new HashMap<>();
    private final Random random;
    private double epsilon;
    private double alpha;
    private double gamma;

    public void configure(double alpha, double gamma, double epsilon) {
        this.alpha = alpha;
        this.gamma = gamma;
        this.epsilon = epsilon;
    }

    public Agent(int id, Team team, int x, int y, long seed) {
        this.id = id;
        this.team = team;
        this.x = x;
        this.y = y;
        this.random = new Random();
        configure(0.18, 0.9, 0.18);
    }

    public Action choose(String state, Algorithm algorithm, java.util.List<Agent> agents,
                         int width, int height, boolean hasBall) {
        if (algorithm == Algorithm.QR && random.nextDouble() < epsilon) {
            return Action.values()[random.nextInt(Action.values().length)];
        }
        double[] values = q.computeIfAbsent(state, k -> new double[5]);
        if (algorithm == Algorithm.MR) {
            double best = -Double.MAX_VALUE;
            Action selected = Action.STAY;
            for (Action action : Action.values()) {
                int nx = Math.max(0, Math.min(width - 1, x + action.dx));
                int ny = Math.max(0, Math.min(height - 1, y + action.dy));
                int oldDistance = team == Team.A ? width - 1 - x : x;
                int newDistance = team == Team.A ? width - 1 - nx : nx;
                double attackGain = hasBall ? (oldDistance - newDistance) : -0.04 * newDistance;
                double worstBlock = 0.0;
                for (Agent other : agents) {
                    if (other == this || other.team == team) continue;
                    int distance = Math.abs(other.x - nx) + Math.abs(other.y - ny);
                    // The opponent may choose the action that occupies the intended cell.
                    if (distance <= 1) worstBlock = Math.max(worstBlock, 0.8);
                }
                double value = values[action.ordinal()] + attackGain - worstBlock;
                if (nx == x && ny == y && action != Action.STAY) value -= 0.2;
                value += random.nextDouble() * 0.015;
                if (value > best) { best = value; selected = action; }
            }
            return selected;
        }
        int best = 0;
        for (int i = 1; i < values.length; i++) if (values[i] > values[best]) best = i;
        return Action.values()[best];
    }

    public void learn(String state, Action action, double reward, String nextState, double epsilonDecay, double minEpsilon) {
        double[] current = q.computeIfAbsent(state, k -> new double[5]);
        double[] next = q.computeIfAbsent(nextState, k -> new double[5]);
        double maxNext = next[0];
        for (double value : next) maxNext = Math.max(maxNext, value);
        int index = action.ordinal();
        current[index] += alpha * (reward + gamma * maxNext - current[index]);
        epsilon = Math.max(minEpsilon, epsilon * epsilonDecay);
    }

    public int getId() { return id; }
    public Team getTeam() { return team; }
    public int getX() { return x; }
    public int getY() { return y; }
    public void setPosition(int x, int y) { this.x = x; this.y = y; }
}
