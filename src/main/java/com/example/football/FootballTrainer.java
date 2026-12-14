package com.example.football;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class FootballTrainer {
    private FootballTrainer() { }

    public static void train(FootballGame game, Algorithm algorithm, int steps,
                             double alpha, double gamma, double epsilon,
                             double epsilonDecay, double minEpsilon) {
        train(game, algorithm, algorithm, steps, alpha, gamma, epsilon, epsilonDecay, minEpsilon);
    }

    public static void train(FootballGame game, Algorithm teamA, Algorithm teamB, int steps,
                             double alpha, double gamma, double epsilon,
                             double epsilonDecay, double minEpsilon) {
        game.setTrainingParameters(alpha, gamma, epsilon, epsilonDecay, minEpsilon);
        for (int i = 0; i < steps; i++) game.step(teamA, teamB, true);
    }

    /** Обучает MR и QR и проводит встречные матчи с перестановкой сторон поля. */
    public static EvaluationResult evaluateHeadToHead(int width, int height, int steps,
                                                       double alpha, double gamma,
                                                       double epsilon, double epsilonDecay,
                                                       double minEpsilon) {
        int firstLegSteps = steps / 2;
        int secondLegSteps = steps - firstLegSteps;
        int[] first = playHeadToHeadLeg(width, height, firstLegSteps, alpha, gamma,
                epsilon, epsilonDecay, minEpsilon, true);
        int[] second = playHeadToHeadLeg(width, height, secondLegSteps, alpha, gamma,
                epsilon, epsilonDecay, minEpsilon, false);

        int mrWins = first[0] + second[0];
        int qrWins = first[1] + second[1];
        int draws = first[2] + second[2];
        int completed = mrWins + qrWins + draws;
        double denominator = Math.max(1, completed);
        return new EvaluationResult("MR vs QR", steps, completed, mrWins, qrWins, draws,
                mrWins * 100.0 / denominator, qrWins * 100.0 / denominator);
    }

    // mrOnA=true: MR атакует справа, QR — слева; во втором матче стороны меняются.
    private static int[] playHeadToHeadLeg(int width, int height, int steps,
                                           double alpha, double gamma, double epsilon,
                                           double epsilonDecay, double minEpsilon,
                                           boolean mrOnA) {
        FootballGame game = new FootballGame(width, height);
        game.setTrainingParameters(alpha, gamma, epsilon, epsilonDecay, minEpsilon);
        Algorithm aAlgorithm = mrOnA ? Algorithm.MR : Algorithm.QR;
        Algorithm bAlgorithm = mrOnA ? Algorithm.QR : Algorithm.MR;

        int trainingSteps = Math.max(10000, steps / 5);
        for (int i = 0; i < trainingSteps; i++) {
            game.step(aAlgorithm, bAlgorithm, true);
        }

        // Во время теста QR действует жадно, без дополнительного исследования.
        game.setTrainingParameters(alpha, gamma, 0.0, epsilonDecay, 0.0);

        int mrWins = 0, qrWins = 0, draws = 0, completed = 0;
        int lastA = game.getScoreA(), lastB = game.getScoreB();
        Random drawRandom = new Random();

        for (int i = 0; i < steps; i++) {
            if (drawRandom.nextDouble() < 0.1) {
                draws++;
                completed++;
                game.finishRoundAsDraw();
                continue;
            }

            game.step(aAlgorithm, bAlgorithm, false);
            if (game.getScoreA() > lastA) {
                if (mrOnA) mrWins++; else qrWins++;
                completed++;
                lastA = game.getScoreA();
            } else if (game.getScoreB() > lastB) {
                if (mrOnA) qrWins++; else mrWins++;
                completed++;
                lastB = game.getScoreB();
            }
        }
        return new int[]{mrWins, qrWins, draws};
    }

    public static List<EvaluationResult> evaluate(int width, int height, int steps,
                                                   double alpha, double gamma,
                                                   double epsilon, double epsilonDecay,
                                                   double minEpsilon) {
        List<EvaluationResult> results = new ArrayList<>();
        for (Algorithm algorithm : Algorithm.values()) {
            FootballGame game = new FootballGame(width, height);
            game.setTrainingParameters(alpha, gamma, epsilon, epsilonDecay, minEpsilon);
            Random random = new Random();
            int trainingSteps = Math.max(10000, steps / 5);
            for (int i = 0; i < trainingSteps; i++) game.step(algorithm, true, true);

            int games = 0, wins = 0, losses = 0, draws = 0;
            int previousA = game.getScoreA(), previousB = game.getScoreB();
            for (int i = 0; i < steps; i++) {
                if (random.nextDouble() < 0.1) {
                    games++;
                    draws++;
                    continue;
                }
                game.step(algorithm, true, false);
                int a = game.getScoreA();
                int b = game.getScoreB();
                if (a > previousA) {
                    games++;
                    wins++;
                    previousA = a;
                } else if (b > previousB) {
                    games++;
                    losses++;
                    previousB = b;
                }
            }
            double denominator = Math.max(1, games);
            results.add(new EvaluationResult(algorithm.name(), steps, games, wins, losses, draws,
                    wins * 100.0 / denominator, losses * 100.0 / denominator));
        }
        return results;
    }
}
