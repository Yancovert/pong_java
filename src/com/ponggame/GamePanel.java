package com.ponggame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class GamePanel extends JPanel {

    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;
    private static final long FRAME_INTERVAL_NANOS = 1_000_000_000L / 60;

    private static final Color BACKGROUND = new Color(0x101214);
    private static final Color COURT = new Color(0x141719);
    private static final Color COURT_LINE = new Color(0x343A3D);
    private static final Color MUTED = new Color(0x929896);
    private static final Color TEXT = new Color(0xE8E7DE);
    private static final Color ACCENT = new Color(0xC7D5B3);
    private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 52);
    private static final Font SCORE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 42);
    private static final Font OPTION_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 18);
    private static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 11);

    private Paddle p1, p2;
    private Ball ball;
    private final BufferedImage courtBackground;
    private final ScheduledExecutorService gameLoop;
    private final JButton backButton;
    private final Object stateLock = new Object();

    private volatile boolean wPressed, sPressed, upPressed, downPressed;

    private int p1Score = 0;
    private int p2Score = 0;

    private volatile boolean inMenu = true;
    private volatile int selectedMode = 0;  // 0 = 1P Easy, 1 = 1P Hard, 2 = 2P

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(BACKGROUND);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);
        setLayout(null);
        courtBackground = createCourtBackground();

        MusicPlayer music = new MusicPlayer();
        music.playLoop();

        backButton = createBackButton();
        add(backButton);
        bindControls();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (!inMenu || e.getX() < 260 || e.getX() > 540) {
                    return;
                }
                for (int i = 0; i < 3; i++) {
                    if (new Rectangle(260, 242 + i * 54, 280, 42).contains(e.getPoint())) {
                        selectedMode = i;
                        startGame();
                        break;
                    }
                }
            }
        });

        resetGame();
        gameLoop = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "pong-game-loop");
            thread.setDaemon(true);
            return thread;
        });
        gameLoop.scheduleAtFixedRate(() -> {
            if (!inMenu) {
                synchronized (stateLock) {
                    update();
                }
                repaint();
            }
        }, 0, FRAME_INTERVAL_NANOS, TimeUnit.NANOSECONDS);
    }

    private JButton createBackButton() {
        JButton button = new JButton("BACK  [ESC]");
        button.setBounds(WIDTH - 158, 34, 128, 32);
        button.setFont(LABEL_FONT);
        button.setForeground(MUTED);
        button.setBackground(BACKGROUND);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(COURT_LINE),
                BorderFactory.createEmptyBorder(0, 8, 0, 8)));
        button.setOpaque(false);
        button.setFocusPainted(false);
        button.setFocusable(false);
        button.setContentAreaFilled(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setVisible(false);
        button.addActionListener(e -> returnToMenu());
        return button;
    }

    private void bindControls() {
        bindKey("pressed UP", "up-pressed", () -> {
            if (inMenu) {
                selectedMode = (selectedMode - 1 + 3) % 3;
                repaint();
            } else {
                upPressed = true;
            }
        });
        bindKey("released UP", "up-released", () -> upPressed = false);
        bindKey("pressed DOWN", "down-pressed", () -> {
            if (inMenu) {
                selectedMode = (selectedMode + 1) % 3;
                repaint();
            } else {
                downPressed = true;
            }
        });
        bindKey("released DOWN", "down-released", () -> downPressed = false);
        bindKey("pressed W", "w-pressed", () -> wPressed = true);
        bindKey("released W", "w-released", () -> wPressed = false);
        bindKey("pressed S", "s-pressed", () -> sPressed = true);
        bindKey("released S", "s-released", () -> sPressed = false);
        bindKey("pressed ENTER", "enter-pressed", () -> {
            if (inMenu) {
                startGame();
            }
        });
        bindKey("pressed ESCAPE", "escape-pressed", () -> {
            if (!inMenu) {
                returnToMenu();
            }
        });
    }

    private void bindKey(String keyStroke, String actionName, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyStroke), actionName);
        getActionMap().put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private void startGame() {
        resetGame();
        inMenu = false;
        backButton.setVisible(true);
        repaint();
    }

    private void returnToMenu() {
        inMenu = true;
        wPressed = false;
        sPressed = false;
        upPressed = false;
        downPressed = false;
        backButton.setVisible(false);
        repaint();
    }

    public void resetGame() {
        synchronized (stateLock) {
            p1 = new Paddle(50, HEIGHT / 2 - 40, 10, 80, true);
            p2 = new Paddle(WIDTH - 60, HEIGHT / 2 - 40, 10, 80, false);
            ball = new Ball(20);

            p1Score = 0;
            p2Score = 0;
        }
    }

    private BufferedImage createCourtBackground() {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(BACKGROUND);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        int inset = 24;
        g.setColor(COURT);
        g.fillRect(inset, inset, WIDTH - inset * 2, HEIGHT - inset * 2);
        g.setColor(COURT_LINE);
        g.drawRect(inset, inset, WIDTH - inset * 2 - 1, HEIGHT - inset * 2 - 1);
        g.drawOval(WIDTH / 2 - 42, HEIGHT / 2 - 42, 84, 84);

        for (int y = inset + 8; y < HEIGHT - inset - 8; y += 20) {
            g.fillRect(WIDTH / 2 - 1, y, 2, 10);
        }
        g.dispose();
        return image;
    }

    private void update() {
        // Player 1 movement
        if (wPressed) p1.moveUp();
        if (sPressed) p1.moveDown();

        // Player 2 movement or AI
        if (selectedMode == 2) { // 2P mode
            if (upPressed) p2.moveUp();
            if (downPressed) p2.moveDown();
        } else { // AI
            aiMove();
        }

        ball.move();

        // Ball collision with top/bottom
        if (ball.getY() <= 0 || ball.getY() + ball.getDiameter() >= HEIGHT) {
            ball.reverseY();
        }

        // Ball collision with paddles
        if (ball.intersects(p1)) {
            ball.setX(p1.getX() + p1.getWidth());
            ball.reverseX();
            ball.adjustY(p1.getY(), p1.getHeight());
        } else if (ball.intersects(p2)) {
            ball.setX(p2.getX() - ball.getDiameter());
            ball.reverseX();
            ball.adjustY(p2.getY(), p2.getHeight());
        }

        // Score update
        if (ball.getX() < 0) {
            p2Score++;
            ball.resetPosition();
        } else if (ball.getX() > WIDTH) {
            p1Score++;
            ball.resetPosition();
        }
    }

    private void aiMove() {
        // Easy AI: just follow the ball's y position with some tolerance
        int paddleCenter = p2.getY() + p2.getHeight() / 2;
        if (ball.getY() < paddleCenter - 10) {
            p2.moveUp();
        } else if (ball.getY() > paddleCenter + 10) {
            p2.moveDown();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D graphics = (Graphics2D) g.create();
        synchronized (stateLock) {
            if (inMenu) {
                graphics.setColor(BACKGROUND);
                graphics.fillRect(0, 0, WIDTH, HEIGHT);
                drawMenu(graphics);
            } else {
                graphics.drawImage(courtBackground, 0, 0, null);
                drawGame(graphics);
            }
        }
        graphics.dispose();
    }

    private void drawMenu(Graphics2D g) {
        g.setFont(TITLE_FONT);
        g.setColor(TEXT);
        drawCentered(g, "PONG", WIDTH / 2, 190);

        String[] options = {"1 PLAYER  /  EASY", "1 PLAYER  /  HARD", "2 PLAYERS"};
        for (int i = 0; i < options.length; i++) {
            int rowY = 242 + i * 54;
            boolean selected = i == selectedMode;
            g.setFont(OPTION_FONT);
            g.setColor(selected ? ACCENT : MUTED);
            g.drawString(selected ? ">" : "", 270, rowY + 30);
            g.setColor(selected ? TEXT : MUTED);
            g.drawString(options[i], 296, rowY + 30);
        }

        g.setFont(LABEL_FONT);
        g.setColor(MUTED);
        drawCentered(g, "UP / DOWN  SELECT     ENTER  START", WIDTH / 2, 452);
        drawCentered(g, "W / S  PLAYER 1     ARROWS  PLAYER 2 IN TWO-PLAYER", WIDTH / 2, 476);
    }

    private void drawGame(Graphics2D g) {
        p1.draw(g);
        p2.draw(g);
        ball.draw(g);

        g.setFont(LABEL_FONT);
        g.setColor(MUTED);
        drawCentered(g, "PLAYER 01", WIDTH / 2 - 52, 83);
        drawCentered(g, selectedMode == 2 ? "PLAYER 02" : "CPU", WIDTH / 2 + 52, 83);

        g.setFont(SCORE_FONT);
        g.setColor(TEXT);
        drawCentered(g, Integer.toString(p1Score), WIDTH / 2 - 44, 132);
        drawCentered(g, Integer.toString(p2Score), WIDTH / 2 + 44, 132);

        g.setFont(LABEL_FONT);
        g.setColor(MUTED);
        drawCentered(g, "W / S  MOVE", 150, 555);
        drawCentered(g, selectedMode == 2 ? "ARROWS  MOVE" : "ARROWS  MOVE IN TWO-PLAYER", 650, 555);
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baseline) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, centerX - metrics.stringWidth(text) / 2, baseline);
    }

}
