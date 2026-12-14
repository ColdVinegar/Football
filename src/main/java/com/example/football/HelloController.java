package com.example.football;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;

public class HelloController {
    @FXML private Canvas fieldCanvas;
    @FXML private ComboBox<String> sizeBox;
    @FXML private ComboBox<String> algorithmBox;
    @FXML private Slider speedSlider;
    @FXML private Label scoreLabel;
    @FXML private Button playButton;
    @FXML private TextField stepsField, alphaField, gammaField, epsilonField, decayField, minEpsilonField;
    @FXML private Label statusLabel;
    @FXML private TableView<EvaluationResult> resultsTable;
    @FXML private TableColumn<EvaluationResult, String> strategyCol;
    @FXML private TableColumn<EvaluationResult, Number> stepsCol, gamesCol, winsCol, lossesCol, drawsCol, winPctCol, lossPctCol;
    @FXML private Button trainButton, evaluateButton;

    private FootballGame game;
    private Timeline timeline;
    private final double cell = 76;

    @FXML
    private void initialize() {
        sizeBox.getItems().setAll("5 × 4", "7 × 6");
        sizeBox.setValue("5 × 4");
        algorithmBox.getItems().setAll("MR", "QR", "MR vs QR");
        algorithmBox.setValue("MR");
        algorithmBox.valueProperty().addListener((o, oldValue, newValue) -> draw());
        speedSlider.setMin(1);
        speedSlider.setMax(10);
        speedSlider.setValue(5);
        speedSlider.valueProperty().addListener((o, a, b) -> {
            if (timeline != null && timeline.getStatus() == Animation.Status.RUNNING)
                timeline.setRate(0.35 + b.doubleValue() * 0.35);
        });
        strategyCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().strategy()));
        stepsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleLongProperty(c.getValue().steps()));
        gamesCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().games()));
        winsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().wins()));
        lossesCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().losses()));
        drawsCol.setCellValueFactory(c -> new javafx.beans.property.SimpleIntegerProperty(c.getValue().draws()));
        winPctCol.setCellValueFactory(c -> new javafx.beans.property.SimpleDoubleProperty(c.getValue().winPercent()));
        lossPctCol.setCellValueFactory(c -> new javafx.beans.property.SimpleDoubleProperty(c.getValue().lossPercent()));
        winPctCol.setCellFactory(col -> percentCell());
        lossPctCol.setCellFactory(col -> percentCell());
        createGame();
        draw();
    }

    private TableCell<EvaluationResult, Number> percentCell() {
        return new TableCell<>() {
            @Override protected void updateItem(Number value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty || value == null ? null : String.format(java.util.Locale.US, "%.2f%%", value.doubleValue()));
            }
        };
    }

    @FXML private void onGenerateClicked() { stop(); createGame(); draw(); }
    @FXML private void onPlayClicked() {
        if (timeline != null && timeline.getStatus() == Animation.Status.RUNNING) {
            stop(); playButton.setText("▶"); return;
        }
        if (timeline == null) {
            timeline = new Timeline(new KeyFrame(Duration.millis(360), e -> tick()));
            timeline.setCycleCount(Animation.INDEFINITE);
        }
        timeline.setRate(0.35 + speedSlider.getValue() * 0.35);
        timeline.play();
        playButton.setText("⏸");
    }
    @FXML private void onStepClicked() { stop(); tick(); playButton.setText("▶"); }
    @FXML private void onResetClicked() { stop(); createGame(); draw(); playButton.setText("▶"); }

    @FXML
    private void onTrainClicked() {
        stop();
        final int steps;
        final double alpha, gamma, epsilon, decay, minEpsilon;
        try {
            steps = Integer.parseInt(stepsField.getText());
            alpha = Double.parseDouble(alphaField.getText());
            gamma = Double.parseDouble(gammaField.getText());
            epsilon = Double.parseDouble(epsilonField.getText());
            decay = Double.parseDouble(decayField.getText());
            minEpsilon = Double.parseDouble(minEpsilonField.getText());
            if (steps < 1 || alpha <= 0 || alpha > 1 || gamma < 0 || gamma > 1 ||
                    epsilon < 0 || epsilon > 1 || decay <= 0 || decay > 1 ||
                    minEpsilon < 0 || minEpsilon > 1) throw new IllegalArgumentException();
        } catch (RuntimeException ex) {
            statusLabel.setText("Проверьте параметры");
            return;
        }
        trainButton.setDisable(true);
        statusLabel.setText("Обучение…");
        String selected = algorithmBox.getValue();
        Task<Void> task = new Task<>() {
            @Override protected Void call() {
                if ("MR vs QR".equals(selected)) {
                    FootballTrainer.train(game, Algorithm.MR, Algorithm.QR, steps,
                            alpha, gamma, epsilon, decay, minEpsilon);
                } else {
                    FootballTrainer.train(game, Algorithm.valueOf(selected), steps,
                            alpha, gamma, epsilon, decay, minEpsilon);
                }
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            trainButton.setDisable(false);
            statusLabel.setText("Обучение завершено · " + steps + " шагов");
            draw();
        });
        task.setOnFailed(e -> {
            trainButton.setDisable(false);
            statusLabel.setText("Ошибка обучения");
        });
        Thread thread = new Thread(task, "football-training");
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void onEvaluateClicked() {
        stop();
        final int steps;
        final double alpha, gamma, epsilon, decay, minEpsilon;
        try {
            steps = Integer.parseInt(stepsField.getText());
            alpha = Double.parseDouble(alphaField.getText());
            gamma = Double.parseDouble(gammaField.getText());
            epsilon = Double.parseDouble(epsilonField.getText());
            decay = Double.parseDouble(decayField.getText());
            minEpsilon = Double.parseDouble(minEpsilonField.getText());
            if (steps < 1 || alpha <= 0 || alpha > 1 || gamma < 0 || gamma > 1 ||
                    epsilon < 0 || epsilon > 1 || decay <= 0 || decay > 1 ||
                    minEpsilon < 0 || minEpsilon > 1) throw new IllegalArgumentException();
        } catch (RuntimeException ex) {
            statusLabel.setText("Проверьте параметры");
            return;
        }
        evaluateButton.setDisable(true);
        statusLabel.setText("Тестирование против случайной стратегии…");
        int width = "7 × 6".equals(sizeBox.getValue()) ? 7 : 5;
        int height = width == 7 ? 6 : 4;
        Task<java.util.List<EvaluationResult>> task = new Task<>() {
            @Override protected java.util.List<EvaluationResult> call() {
                return FootballTrainer.evaluate(width, height, steps, alpha, gamma, epsilon, decay, minEpsilon);
            }
        };
        task.setOnSucceeded(e -> {
            resultsTable.setItems(FXCollections.observableArrayList(task.getValue()));
            evaluateButton.setDisable(false);
            statusLabel.setText("Тестирование завершено");
        });
        task.setOnFailed(e -> {
            evaluateButton.setDisable(false);
            statusLabel.setText("Ошибка тестирования");
        });
        Thread thread = new Thread(task, "football-evaluation");
        thread.setDaemon(true);
        thread.start();
    }

    @FXML
    private void onHeadToHeadClicked() {
        stop();
        final int steps;
        final double alpha, gamma, epsilon, decay, minEpsilon;
        try {
            steps = Integer.parseInt(stepsField.getText());
            alpha = Double.parseDouble(alphaField.getText());
            gamma = Double.parseDouble(gammaField.getText());
            epsilon = Double.parseDouble(epsilonField.getText());
            decay = Double.parseDouble(decayField.getText());
            minEpsilon = Double.parseDouble(minEpsilonField.getText());
            if (steps < 1 || alpha <= 0 || alpha > 1 || gamma < 0 || gamma > 1 ||
                    epsilon < 0 || epsilon > 1 || decay <= 0 || decay > 1 ||
                    minEpsilon < 0 || minEpsilon > 1) throw new IllegalArgumentException();
        } catch (RuntimeException ex) {
            statusLabel.setText("Проверьте параметры");
            return;
        }

        evaluateButton.setDisable(true);
        statusLabel.setText("Сравнение MR против QR…");
        int width = "7 × 6".equals(sizeBox.getValue()) ? 7 : 5;
        int height = width == 7 ? 6 : 4;
        Task<EvaluationResult> task = new Task<>() {
            @Override protected EvaluationResult call() {
                return FootballTrainer.evaluateHeadToHead(width, height, steps,
                        alpha, gamma, epsilon, decay, minEpsilon);
            }
        };
        task.setOnSucceeded(e -> {
            var rows = FXCollections.observableArrayList(resultsTable.getItems());
            rows.removeIf(row -> "MR vs QR".equals(row.strategy()));
            rows.add(task.getValue());
            resultsTable.setItems(rows);
            evaluateButton.setDisable(false);
            statusLabel.setText("Очное сравнение завершено");
        });
        task.setOnFailed(e -> {
            evaluateButton.setDisable(false);
            statusLabel.setText("Ошибка сравнения MR и QR");
        });
        Thread thread = new Thread(task, "football-head-to-head");
        thread.setDaemon(true);
        thread.start();
    }

    private void createGame() {
        boolean large = "7 × 6".equals(sizeBox.getValue());
        game = new FootballGame(large ? 7 : 5, large ? 6 : 4);
        fieldCanvas.setWidth(game.getWidth() * cell);
        fieldCanvas.setHeight(game.getHeight() * cell);
    }
    private void tick() {
        if ("MR vs QR".equals(algorithmBox.getValue())) {
            game.step(Algorithm.MR, Algorithm.QR, true);
        } else {
            game.step(Algorithm.valueOf(algorithmBox.getValue()));
        }
        draw();
    }
    private void stop() { if (timeline != null) timeline.stop(); }

    private void draw() {
        if (game == null) return;
        GraphicsContext g = fieldCanvas.getGraphicsContext2D();
        double w = game.getWidth() * cell, h = game.getHeight() * cell;
        g.setFill(Color.web("#183d32")); g.fillRect(0, 0, w, h);
        int firstGoalRow = (game.getHeight() - 2) / 2;
        g.setFill(Color.web("#e7f3ec"));
        g.fillRect(0, firstGoalRow * cell, cell * 0.16, cell * 2);
        g.fillRect(w - cell * 0.16, firstGoalRow * cell, cell * 0.16, cell * 2);
        g.setStroke(Color.web("#dce9df", 0.75)); g.setLineWidth(2);
        g.strokeRect(2, 2, w - 4, h - 4); g.strokeLine(w / 2, 0, w / 2, h);
        g.strokeOval(w / 2 - cell * 0.65, h / 2 - cell * 0.65, cell * 1.3, cell * 1.3);
        g.setStroke(Color.web("#b9d0c4", 0.45)); g.setLineWidth(1);
        for (int x = 1; x < game.getWidth(); x++) g.strokeLine(x * cell, 0, x * cell, h);
        for (int y = 1; y < game.getHeight(); y++) g.strokeLine(0, y * cell, w, y * cell);
        for (Agent a : game.getAgents()) {
            double cx = a.getX() * cell + cell / 2, cy = a.getY() * cell + cell / 2;
            Color color = a.getTeam() == Team.A ? Color.web("#f2f4f7") : Color.web("#e5b64d");
            g.setFill(color); g.fillOval(cx - 21, cy - 21, 42, 42);
            g.setStroke(a.getTeam() == Team.A ? Color.web("#9ba8b5") : Color.web("#9b7024"));
            g.setLineWidth(2); g.strokeOval(cx - 21, cy - 21, 42, 42);
            g.setFill(Color.web("#24332d"));
            boolean duelMode = "MR vs QR".equals(algorithmBox.getValue());
            String playerLabel = duelMode
                    ? (a.getTeam() == Team.A ? "MR" : "QR") + (a.getId() + 1)
                    : a.getTeam().name() + (a.getId() + 1);
            g.fillText(playerLabel, cx - (duelMode ? 14 : 10), cy + 5);
        }
        Agent owner = game.getAgents().get(game.getBallOwner());
        double bx = owner.getX() * cell + cell / 2, by = owner.getY() * cell + cell / 2;
        g.setFill(Color.WHITE); g.fillOval(bx + 12, by - 25, 18, 18);
        g.setStroke(Color.web("#1b2420")); g.setLineWidth(1); g.strokeOval(bx + 12, by - 25, 18, 18);
        g.setFill(Color.web("#1b2420")); g.fillOval(bx + 18, by - 19, 5, 5);
        if ("MR vs QR".equals(algorithmBox.getValue())) {
            scoreLabel.setText("MR  " + game.getScoreA() + " : " + game.getScoreB() + "  QR");
        } else {
            scoreLabel.setText(game.getScoreA() + " : " + game.getScoreB());
        }
    }
}
