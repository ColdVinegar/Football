package com.example.football;

public record EvaluationResult(String strategy, long steps, int games,
                               int wins, int losses, int draws,
                               double winPercent, double lossPercent) { }
