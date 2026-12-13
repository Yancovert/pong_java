package com.ponggame;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

public class GamePanel extends JPanel implements KeyListener {

    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;

    private static final Color BACKGROUND = new Color(0x0B1218);
    private static final Color COURT = new Color(0x111D25);
    private static final Color COURT_LINE = new Color(0x2A3A43);
    private static final Color MUTED = new Color(0x80919A);
    private static final Color TEXT = new Color(0xE9EEE9);
    private static final Color ACCENT = new Color(0x73D5C2);
    private static final Color SELECTION = new Color(0x1B2A31);
    private static final Color MENU_CARD = new Color(0xE610171C, true);
    private static final Color OPTION_TEXT = new Color(0xB8C2C5);
    private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 44);
    private static final Font SCORE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 42);
    private static final Font OPTION_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    private static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 11);
    private static final Font SUBTITLE_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 14);

    private Paddle p1, p2;
    private Ball ball;
    private final BufferedImage courtBackground;
    private final Timer gameTimer;

    private boolean wPressed, sPressed, upPressed, downPressed;

    private int p1Score = 0;
    private int p2Score = 0;

    private boolean inMenu = true;
    private int selectedMode = 0;  // 0 = 1P Easy, 1 = 1P Hard, 2 = 2P

    private MusicPlayer music;

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(BACKGROUND);
        setFocusable(true);
        addKeyListener(this);
        courtBackground = createCourtBackground();

        music = new MusicPlayer();
        music.playLoop();

        resetGame();
        gameTimer = new Timer(16, e -> {
            if (!inMenu) {
                update();
                repaint();
            }
        });
        gameTimer.setCoalesce(true);
        gameTimer.start();
    }

    public void resetGame() {
        p1 = new Paddle(50, HEIGHT / 2 - 40, 10, 80, true);
        p2 = new Paddle(WIDTH - 60, HEIGHT / 2 - 40, 10, 80, false);
        ball = new Ball(20);

        p1Score = 0;
        p2Score = 0;
    }

    private BufferedImage createCourtBackground() {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setPaint(new GradientPaint(0, 0, BACKGROUND, WIDTH, HEIGHT, new Color(0x101A20)));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        int inset = 24;
        g.setColor(COURT);
        g.fillRect(inset, inset, WIDTH - inset * 2, HEIGHT - inset * 2);
        g.setColor(COURT_LINE);
        g.drawRect(inset, inset, WIDTH - inset * 2 - 1, HEIGHT - inset * 2 - 1);
        g.drawOval(WIDTH / 2 - 46, HEIGHT / 2 - 46, 92, 92);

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
        super.paintComponent(g);
        Graphics2D graphics = (Graphics2D) g.create();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.drawImage(courtBackground, 0, 0, null);

        if (inMenu) {
            drawMenu(graphics);
        } else {
            drawGame(graphics);
        }
        graphics.dispose();
    }

    private void drawMenu(Graphics2D g) {
        int cardX = 168;
        int cardY = 108;
        int cardWidth = 464;
        int cardHeight = 384;

        g.setColor(MENU_CARD);
        g.fillRoundRect(cardX, cardY, cardWidth, cardHeight, 12, 12);
        g.setColor(COURT_LINE);
        g.drawRoundRect(cardX, cardY, cardWidth, cardHeight, 12, 12);

        g.setFont(LABEL_FONT);
        g.setColor(ACCENT);
        drawCentered(g, "A SMALL GAME OF TIMING", WIDTH / 2, 151);

        g.setFont(TITLE_FONT);
        g.setColor(TEXT);
        drawCentered(g, "PONG", WIDTH / 2, 202);

        g.setFont(SUBTITLE_FONT);
        g.setColor(MUTED);
        drawCentered(g, "Choose a match", WIDTH / 2, 226);

        String[] names = {"1 PLAYER", "1 PLAYER", "2 PLAYERS"};
        String[] details = {"EASY", "HARD", "LOCAL MATCH"};
        for (int i = 0; i < names.length; i++) {
            int rowY = 244 + i * 58;
            boolean selected = i == selectedMode;
            if (selected) {
                g.setColor(SELECTION);
                g.fillRoundRect(222, rowY, 356, 46, 7, 7);
                g.setColor(ACCENT);
                g.fillRoundRect(222, rowY + 9, 3, 28, 3, 3);
            }

            g.setFont(LABEL_FONT);
            g.setColor(selected ? ACCENT : MUTED);
            g.drawString(String.format("%02d", i + 1), 242, rowY + 28);
            g.setFont(OPTION_FONT);
            g.setColor(selected ? TEXT : OPTION_TEXT);
            g.drawString(names[i], 278, rowY + 21);
            g.setFont(LABEL_FONT);
            g.setColor(MUTED);
            g.drawString(details[i], 278, rowY + 36);
        }

        g.setFont(LABEL_FONT);
        g.setColor(MUTED);
        drawCentered(g, "UP / DOWN  SELECT     ENTER  START", WIDTH / 2, 438);
        drawCentered(g, "W / S  PLAYER 1     ARROWS  PLAYER 2", WIDTH / 2, 462);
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
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int baseline) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, centerX - metrics.stringWidth(text) / 2, baseline);
    }

    // KeyListener methods

    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();

        if (inMenu) {
            if (key == KeyEvent.VK_UP) {
                selectedMode = (selectedMode - 1 + 3) % 3;
            } else if (key == KeyEvent.VK_DOWN) {
                selectedMode = (selectedMode + 1) % 3;
            } else if (key == KeyEvent.VK_ENTER) {
                inMenu = false;
                resetGame();
            }
            repaint();
        } else {
            switch (key) {
                case KeyEvent.VK_W -> wPressed = true;
                case KeyEvent.VK_S -> sPressed = true;
                case KeyEvent.VK_UP -> upPressed = true;
                case KeyEvent.VK_DOWN -> downPressed = true;
                case KeyEvent.VK_ESCAPE -> {
                    inMenu = true;
                    repaint();
                }
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        int key = e.getKeyCode();

        switch (key) {
            case KeyEvent.VK_W -> wPressed = false;
            case KeyEvent.VK_S -> sPressed = false;
            case KeyEvent.VK_UP -> upPressed = false;
            case KeyEvent.VK_DOWN -> downPressed = false;
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
    }
}
