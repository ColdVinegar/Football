package com.example.football;

import java.util.*;

public class FootballGame {
    private final int width;
    private final int height;
    private final List<Agent> agents = new ArrayList<>();
    private final Random random = new Random();
    private int ballOwner;
    private int scoreA;
    private int scoreB;
    private long turns;
    private boolean finishedGoal;
    private double alpha = 0.18;
    private double gamma = 0.9;
    private double epsilon = 0.18;
    private double epsilonDecay = 0.9997;
    private double minEpsilon = 0.025;

    public FootballGame(int width, int height) {
        this.width = width;
        this.height = height;
        resetPositions();
    }

    private void resetPositions() {
        agents.clear();
        if (width == 5) {
            agents.add(new Agent(0, Team.A, 1, height / 2, 11));
            agents.add(new Agent(1, Team.B, width - 2, height / 2, 29));
        } else {
            agents.add(new Agent(0, Team.A, 1, 1, 11));
            agents.add(new Agent(1, Team.A, 1, height - 2, 17));
            agents.add(new Agent(2, Team.B, width - 2, 1, 29));
            agents.add(new Agent(3, Team.B, width - 2, height - 2, 37));
        }
        ballOwner = 0;
    }

    public void reset() {
        scoreA = scoreB = 0;
        turns = 0;
        resetPositions();
    }

    public void setTrainingParameters(double alpha, double gamma, double epsilon,
                                      double epsilonDecay, double minEpsilon) {
        this.alpha = alpha;
        this.gamma = gamma;
        this.epsilon = epsilon;
        this.epsilonDecay = epsilonDecay;
        this.minEpsilon = minEpsilon;
        for (Agent agent : agents) agent.configure(alpha, gamma, epsilon);
    }

    public void step(Algorithm algorithm) {
        step(algorithm, algorithm, false, true);
    }

    public void step(Algorithm algorithm, boolean randomTeamB) {
        step(algorithm, algorithm, randomTeamB, true);
    }

    public void step(Algorithm algorithm, boolean randomTeamB, boolean learning) {
        step(algorithm, algorithm, randomTeamB, learning);
    }

    public void step(Algorithm teamAAlgorithm, Algorithm teamBAlgorithm, boolean learning) {
        step(teamAAlgorithm, teamBAlgorithm, false, learning);
    }

    public void step(Algorithm teamAAlgorithm, Algorithm teamBAlgorithm,
                     boolean randomTeamB, boolean learning) {
        if (agents.isEmpty()) return;
        String[] states = new String[agents.size()];
        Action[] actions = new Action[agents.size()];
        for (int i = 0; i < agents.size(); i++) {
            Agent a = agents.get(i);
            states[i] = stateFor(a);
            if (randomTeamB && a.getTeam() == Team.B) {
                actions[i] = Action.values()[random.nextInt(Action.values().length)];
            } else {
                Algorithm selectedAlgorithm = a.getTeam() == Team.A ? teamAAlgorithm : teamBAlgorithm;
                actions[i] = a.choose(states[i], selectedAlgorithm, agents, width, height,
                        ballOwner == a.getId());
            }
        }

        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < agents.size(); i++) order.add(i);
        Collections.shuffle(order, random);
        double[] rewards = new double[agents.size()];
        for (int index : order) {
            Agent moving = agents.get(index);
            Action action = actions[index];
            int nx = moving.getX() + action.dx;
            int ny = moving.getY() + action.dy;
            if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;

            Agent blocker = agentAt(nx, ny, moving);
            if (blocker != null) {
                if (ballOwner == moving.getId()) ballOwner = blocker.getId();
                else if (ballOwner == blocker.getId()) ballOwner = moving.getId();
                continue;
            }
            moving.setPosition(nx, ny);
            if (ballOwner == moving.getId() && isGoal(moving.getTeam(), nx, ny)) {
                if (moving.getTeam() == Team.A) { scoreA++; rewards[index] += 1; }
                else { scoreB++; rewards[index] += 1; }
                finishedGoal = true;
                break;
            }
        }

        if (finishedGoal) {
            randomizeBallOwner();
            resetPositionsOnly();
            finishedGoal = false;
        }
        turns++;
        if (learning) {
            for (int i = 0; i < agents.size(); i++) {
                Agent a = agents.get(i);
                a.learn(states[i], actions[i], rewards[i], stateFor(a), epsilonDecay, minEpsilon);
            }
        }
    }

    private void resetPositionsOnly() {
        if (width == 5) {
            agents.get(0).setPosition(1, height / 2);
            agents.get(1).setPosition(width - 2, height / 2);
        } else {
            agents.get(0).setPosition(1, 1);
            agents.get(1).setPosition(1, height - 2);
            agents.get(2).setPosition(width - 2, 1);
            agents.get(3).setPosition(width - 2, height - 2);
        }
    }

    private void randomizeBallOwner() {
        ballOwner = random.nextInt(agents.size());
    }

    /** Завершает текущий раунд ничьей, не сбрасывая накопленный счёт и Q-таблицы. */
    public void finishRoundAsDraw() {
        randomizeBallOwner();
        resetPositionsOnly();
        finishedGoal = false;
    }

    private Agent agentAt(int x, int y, Agent except) {
        for (Agent agent : agents)
            if (agent != except && agent.getX() == x && agent.getY() == y) return agent;
        return null;
    }

    private boolean isGoal(Team team, int x, int y) {
        int first = (height - 2) / 2;
        boolean goalRow = y == first || y == first + 1;
        return goalRow && ((team == Team.A && x == width - 1) || (team == Team.B && x == 0));
    }

    private String stateFor(Agent a) {
        Agent ball = agents.get(ballOwner);
        StringBuilder s = new StringBuilder();
        s.append(a.getTeam()).append(':').append(a.getX()).append(',').append(a.getY())
         .append(':').append(ball.getId()).append(':');
        for (Agent other : agents) {
            if (other != a) s.append(other.getId()).append('@')
                    .append(other.getX() - a.getX()).append(',')
                    .append(other.getY() - a.getY()).append(';');
        }
        return s.toString();
    }

    public List<Agent> getAgents() { return Collections.unmodifiableList(agents); }
    public int getBallOwner() { return ballOwner; }
    public int getScoreA() { return scoreA; }
    public int getScoreB() { return scoreB; }
    public long getTurns() { return turns; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
}
