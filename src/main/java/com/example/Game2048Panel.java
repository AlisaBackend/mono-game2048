package com.example;

import java.awt.BorderLayout;
// import java.util.Color;
// import javax.swing.Color;
// import java.util.Color;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
// import java.util.Timer;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;



public class Game2048Panel extends JPanel implements ActionListener {

    private static final int SIZE = 4;
    private static final int TILE_GAP = 14;
    private static final int BOARD_PADDING = 16;
    private static final int CANVAS_SIZE = 540;
    private static final int SLIDE_MS = 110;
    private static final int POP_MS = 90;

    /* --- Палитра --- */
    private static final Color BG = new Color(0xFAF8EF);
    private static final Color GRID_BG = new Color(0xBBADA0);
    private static final Color EMPTY_CELL = new Color(0xCDC1B4);
    private static final Color TEXT_DARK = new Color(0x776E65);
    private static final Color TEXT_LIGHT = new Color(0xF9F6F2);
    private static final Color SCORE_BG = new Color(0xBBADA0);
    private static final Color BUTTON_BG = new Color(0x8F7A66);
    private static final Color LABEL_DIM = new Color(0xEEE4DA);
    private static final Color OVERLAY_BG = new Color(255, 255, 255, 230);
    private static final Color TILE_2048 = new Color(0xEDC22E);
    private static final Color TILE_SUPER = new Color(0x3C3A32);

    private static final Map<Integer, Color> TILE_COLORS = new HashMap<>();
    static {
        TILE_COLORS.put(2, new Color(0xEEE4DA));
        TILE_COLORS.put(4, new Color(0xEDE0C8));
        TILE_COLORS.put(8, new Color(0xF2B179));
        TILE_COLORS.put(16, new Color(0xF59563));
        TILE_COLORS.put(32, new Color(0xF67C5F));
        TILE_COLORS.put(64, new Color(0xF65E3B));
        TILE_COLORS.put(128, new Color(0xEDCF72));
        TILE_COLORS.put(256, new Color(0xEDCC61));
        TILE_COLORS.put(512, new Color(0xEDC850));
        TILE_COLORS.put(1024, new Color(0xEDC53F));
        TILE_COLORS.put(2048, new Color(0xEDC22E));

    }

    private static final Random rnd = new Random();
    /* --- Модель плитки --- */
    private static class Tile {
        int value;
        int pendingValue = -1;
        int row, col;
        float fromRow, fromCol;
        float animRow, animCol;
        float scale = 1f;
        boolean isNew = false;
        boolean merged = false;
        boolean dying = false;

        Tile(int value, int row, int col) {
            this.value = value;
            this.row = row;
            this.col = col;
            this.animRow = row;
            this.animCol = col;
            this.fromRow = row;
            this.fromCol = col;
        }
    }

    /* --- Состояние --- */
    private final Tile[][] grid = new Tile[SIZE][SIZE];
    private final List<Tile> dyingTiles = new ArrayList<>();
    private final Timer animTimer = new Timer(16, this);

    private int score = 0;
    private int bestScore = 0;
    private boolean won = false;
    private boolean keepPlaying = false;
    private boolean showWinOverlay = false;
    private boolean gameOver = false;

    private boolean animating = false;
    private long animStart = 0;

    /* --- UI --- */
    private final GameCanvas canvas;
    private final JLabel scoreLabel = new JLabel("0");
    private final JLabel bestLabel = new JLabel("0");
    


    /* --- Конструктор --- */
    public Game2048Panel() {
        setLayout(new BorderLayout());
        setBackground(BG);
        setFocusable(true);

        canvas = new GameCanvas();
        canvas.setPreferredSize(new Dimension(CANVAS_SIZE, CANVAS_SIZE));

        add(buildHeader(), BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);

        registerKeyBindings();
        startNewGame();
    }

    /* --- Header --- */
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setBackground(BG);
        header.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));

        JLabel title = new JLabel("2048");
        title.setFont(new Font("SansSerif", Font.BOLD, 40));
        title.setForeground(TEXT_DARK);
        header.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(buildScoreBox("СЧЕТ", scoreLabel));
        right.add(buildScoreBox("РЕКОРД", bestLabel));

        JButton newGame = new JButton("Новая игра");
        newGame.setFocusable(false);
        newGame.setBackground(BUTTON_BG);
        newGame.setForeground(Color.WHITE);
        newGame.setFont(new Font("SansSerif", Font.BOLD, 14));
        newGame.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        newGame.setOpaque(true);
        newGame.setBorderPainted(false);
        newGame.setFocusPainted(false);
        newGame.addActionListener(e -> startNewGame());
        right.add(newGame);

        header.add(right, BorderLayout.EAST);
        return header;

    }

    private JPanel buildScoreBox(String label, JLabel valueLabel) {

        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setBackground(SCORE_BG);
        box.setBorder(BorderFactory.createEmptyBorder(6, 16, 6, 16));

        JLabel lbl = new JLabel(label);
        lbl.setForeground(LABEL_DIM);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        valueLabel.setForeground(Color.WHITE);
        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        valueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(lbl);
        box.add(valueLabel);
        return box;
    }

    /* --- Ввод --- */
    private void registerKeyBindings() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        bind(im, am, "LEFT", "left",      () -> handleDir(0, -1));
        bind(im, am, "A", "left",         () -> handleDir(0, -1));
        bind(im, am, "RIGHT", "right",    () -> handleDir(0, 1));
        bind(im, am, "D", "right",        () -> handleDir(0, 1));
        bind(im, am, "UP", "up",          () -> handleDir(-1, 0));
        bind(im, am, "W", "up",           () -> handleDir(-1, 0));
        bind(im, am, "DOWN", "down",      () -> handleDir(1, 0));
        bind(im, am, "S", "down",         () -> handleDir(1, 0));
        bind(im, am, "R", "restart",      this::startNewGame);
        bind(im, am, "SPACE", "continue", this::handleContinue);
        bind(im, am, "ENTER", "continue", this::handleContinue);

    }

    private void bind(InputMap im, ActionMap am, String key, String name, Runnable action) {
        im.put(KeyStroke.getKeyStroke(key), name);
        if (am.get(name) == null) {
            am.put(name, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    action.run();

                }
            });
        }
    }

    private void handleDir(int dr, int dc) {
        if (animating || gameOver || showWinOverlay) return;
        if (won && !keepPlaying) return;
        doMove(dr, dc);
    }

    private void handleContinue() {
        if (showWinOverlay) {
            showWinOverlay = false;
            keepPlaying = true;
            repaint();

        } else if (gameOver) {
            startNewGame();
        }
    }

    /* --- Игровая логика --- */
    private void startNewGame() {
        for (int r = 0; r < SIZE; r++) Arrays.fill(grid[r], null);
        dyingTiles.clear();
        score = 0;
        won = false;
        keepPlaying = false;
        showWinOverlay = false;
        gameOver = false;
        animating = false;
        animTimer.stop();

        spawnTile();
        spawnTile();

        updateScores();
        repaint();
        requestFocusInWindow();
    }

    private void spawnTile() {
        List<int[]> empty = new ArrayList<>();
        for (int r = 0; r < SIZE; r++) 
            for (int c = 0; c < SIZE; c++) {
                if (grid[r][c] == null) empty.add(new int[]{r, c});

            } 
        if (empty.isEmpty()) return;

        int[] pos = empty.get(rnd.nextInt(empty.size()));
        int value = rnd.nextInt(10) == 0 ? 4 : 2;
        Tile t = new Tile(value, pos[0], pos[1]);
        t.isNew = true;
        t.scale = 0f;
        grid[t.row][t.col] = t;
    }

    private void doMove(int dr, int dc) {
        // Сохраняем стартовые позиции для анимации
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                Tile t = grid[r][c];
                if (t != null) {
                    t.fromRow = t.row;
                    t.fromCol = t.col;
                }
            }
        }

        dyingTiles.clear();
        boolean moved = false;

        for (int lineIdx = 0; lineIdx < SIZE; lineIdx++) {
            // Позиция в порядке "сжатия" - от направления движения
            List<int[]> positions = new ArrayList<>(SIZE);
            for (int j = 0; j < SIZE; j++) {
                int r, c;
                if (dc == -1) {r = lineIdx; c = j; }
                else if (dc == 1) { r = lineIdx; c = SIZE - 1 - j; }
                else if (dr == -1) { r = j; c = lineIdx; }
                else {r = SIZE - 1 - j; c = lineIdx; }
                positions.add(new int[] {r, c});

            }

            // Собираем плитки в порядке обхода
            List<Tile> tiles = new ArrayList<>(SIZE);
            for (int[]  pos : positions) {
                Tile t = grid[pos[0]][pos[1]];
                if (t != null) {
                    tiles.add(t);
                    grid[pos[0]][pos[1]] = null;
                }
            }

            // Слияния: только один раз на плитку за ход
            List<Tile> result = new ArrayList<>(SIZE);
            int i = 0;
            while (i < tiles.size()) {
                Tile a = tiles.get(i);
                if (i + 1 < tiles.size() && tiles.get(i + 1).value == a.value) {
                    Tile b = tiles.get(i + 1);
                    a.pendingValue = a.value * 2;
                    a.merged = true;
                    score += a.pendingValue;

                    b.dying = true;
                    int[] targetPos = positions.get(result.size());
                    b.row = targetPos[0];
                    b.col = targetPos[1];
                    dyingTiles.add(b);

                    moved = true;
                    i += 2;

                } else {
                    i += 1;

                }
                result.add(a);
            }

            // Возвращаем уплотненный ряд на доску
            for (int j = 0; j < result.size(); j++) {
                Tile t = result.get(j);
                int[] pos = positions.get(j);
                if (t.row != pos[0] || t.col != pos[1]) {
                    t.row = pos[0];
                    t.col = pos[1];
                    moved = true;

                }
                grid[pos[0]][pos[1]] = t;
            }
        }

        if (!moved) {
            dyingTiles.clear();
            return;
        }

        spawnTile();
        animating = true;
        animStart = System.currentTimeMillis();
        animTimer.start();
    }

    /* --- Анимация --- */
    @Override
    public void actionPerformed(ActionEvent e) {
        long elapsed = System.currentTimeMillis() - animStart;
        float slideT = Math.min(1f, elapsed / (float) SLIDE_MS);
        float popT = Math.max(0f, Math.min(1f, (elapsed - SLIDE_MS) / (float) POP_MS));
        boolean pop = elapsed >= SLIDE_MS;
        float et = easeOutQuad(slideT);

        for (int i = 0; i < SIZE; i++) 
            for (int j = 0; j < SIZE; j++) {
                Tile t = grid[i][j];
                if (t == null) continue;

                t.animRow = t.fromRow + (t.row - t.fromRow) * et;
                t.animCol = t.fromCol + (t.col - t.fromCol) * et;

                if (pop && t.pendingValue > 0) {
                    t.value = t.pendingValue;
                    t.pendingValue = -1;
                }

                if (t.isNew) {
                    t.scale = popT;
                } else if (t.merged) {
                    t.scale = 1f + 0.18f * (float) Math.sin(popT * Math.PI);

                }
            }

            for (Tile t : dyingTiles) {
                t.animRow = t.fromRow + (t.row - t.fromRow) * et;
                t.animCol = t.fromCol + (t.col - t.fromCol) * et;
            }

            repaint();

            if (elapsed >= SLIDE_MS + POP_MS) endAnimation();
    

    }

    private static float easeOutQuad(float t) {
        return 1f - (1f - t) * (1f - t);
    }

    private void endAnimation() {
        animTimer.stop();
        animating = false;

        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                Tile t = grid[i][j];
                if (t == null) continue;
                if (t.pendingValue > 0) t.value = t.pendingValue;
                t.pendingValue = -1;
                t.merged = false;
                t.isNew = false;
                t.scale = 1f;
                t.animRow = t.row;
                t.animCol = t.col;
                t.fromRow = t.row;
                t.fromCol = t.col;
            }

        }
        dyingTiles.clear();
        updateScores();

        if (!won && hasReached2048()) {
            won = true;
            showWinOverlay = true;
        }
        if (!hasMoves()) gameOver = true;

        repaint();
    }

    private boolean hasReached2048() {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (grid[i][j] != null && grid[i][j].value >= 2048) return true;
            }
        }
        return false;
    }

    private boolean hasMoves() {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (grid[i][j] == null) return  true;
                if (j < SIZE - 1 && grid[i][j + 1] != null
                        && grid[i][j].value == grid[i][j + 1].value
                ) return true;
                if (i < SIZE - 1 && grid[i + 1][j] != null
                        && grid[i][j].value == grid[i + 1][j].value
                ) return true;
            }
        }
        return true;
    } 

    private void updateScores() {
        scoreLabel.setText(String.valueOf(score));
        if (score > bestScore) bestScore = score;
        bestLabel.setText(String.valueOf(bestScore));
    }

    /* ---Canvas --- */
    private class GameCanvas extends JPanel {
        GameCanvas() {
            setBackground(BG);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth(), h = getHeight();
            int boardSize = Math.min(w, h);
            int offX = (w - boardSize) / 2;
            int offY = (h - boardSize) / 2;
            int tileSize = (boardSize - 2 * BOARD_PADDING - (SIZE - 1) * TILE_GAP) / SIZE;

            // Фон поля
            g2.setColor(GRID_BG);
            g2.fillRoundRect(offX, offY, boardSize, boardSize, 20, 20);
            
            // Пустые ячейки
            g2.setColor(EMPTY_CELL);
            for (int i = 0; i < SIZE; i++) {
                for (int j = 0; j < SIZE; j++) {
                    g2.fillRoundRect(
                        offX + BOARD_PADDING + j * (tileSize + TILE_GAP),
                        offY + BOARD_PADDING + i * (tileSize + TILE_GAP),
                        tileSize, tileSize, 10, 10);
                }
            }
            // Погибающие плитки (рисются под активными)
            for (Tile t : dyingTiles) drawTile(g2, t, tileSize, offX, offY);
            
            // Активные плитки
            for (int i = 0; i < SIZE; i++) {
                for (int j = 0; j < SIZE; j++) {
                    if (grid[i][j] != null) drawTile(g2, grid[i][j], tileSize, offX, offY);
                }
            }
            // Оверлеи
            if (showWinOverlay) {
                drawOverlay(g2, offX, offY, boardSize, "ВЫ ВЫЙГРАЛИ!", "SPACE - продолжить R - заново", TILE_2048, TEXT_DARK);
            } else if (gameOver) {
                drawOverlay(g2, offX, offY, boardSize, "ИГРА ОКОНЧЕНА", "R - новая игра", TILE_SUPER, TEXT_LIGHT);
            }
        }

        private void drawTile(Graphics2D g2, Tile t, int tileSize, int offX, int offY) {
            float scale = t.scale;
            if (scale <= 0.01f) return;

            float cx = offX + BOARD_PADDING + t.animCol * (tileSize + TILE_GAP) + tileSize / 2f;
            float cy = offY + BOARD_PADDING + t.animRow * (tileSize + TILE_GAP) + tileSize / 2f;
            float size = tileSize * scale;
            float x = cx - size / 2f;
            float y = cy - size / 2f;

            g2.setColor(TILE_COLORS.getOrDefault(t.value, TILE_SUPER));
            g2.fillRoundRect((int) x, (int) y, (int) size, (int) size, 10, 10);

            String txt = String.valueOf(t.value);
            int digits = txt.length();
            float ratio = digits <= 2 ? 0.44f : digits == 3 ? 0.36f : digits == 4 ? 0.28f : 0.22f;
            int fontSize = Math.max(10, (int) (size * ratio));
            
            g2.setColor(t.value <= 4 ? TEXT_DARK : TEXT_LIGHT);
            g2.setFont(new Font("SansSerif", Font.BOLD, fontSize));
            FontMetrics fm = g2.getFontMetrics();
            int tx = (int) (cx - fm.stringWidth(txt) / 2f);
            int ty = (int) (cy - (fm.getAscent() - fm.getDescent()) / 2f);
            g2.drawString(txt, tx, ty);

        }

        private void drawOverlay(Graphics2D g2, 
                    int offX, int offY, int boardSize, 
                    String title, String subtitle, 
                    Color titleColor, Color subColor) {

                g2.setColor(OVERLAY_BG);
                g2.fillRoundRect(offX, offY, boardSize, boardSize, 20, 20);

                int cx = offX + boardSize /2;
                int cy = offY + boardSize / 2;
                g2.setColor(titleColor);
                g2.setFont(new Font("SansSerif", Font.BOLD, 36));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(title, cx - fm.stringWidth(title) / 2, cy - 10);

                g2.setColor(subColor);
                g2.setFont(new Font("SansSerif", Font.BOLD, 16));
                fm = g2.getFontMetrics();
                g2.drawString(subtitle, cx - fm.stringWidth(subtitle) / 2, cy - 30);


            }
    }
}
