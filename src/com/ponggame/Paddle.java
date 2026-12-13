package com.ponggame;

import java.awt.Graphics;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.Graphics2D;

public class Paddle {

    private static final Color PLAYER_COLOR = new Color(0xE8E7DE);
    private static final Color CPU_COLOR = new Color(0x9FA9A2);

    private int x, y;
    private int width, height;
    private int speed = 5;
    private boolean isPlayer;

    public Paddle(int x, int y, int width, int height, boolean isPlayer) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.isPlayer = isPlayer;
    }

    public void moveUp() {
        if (y - speed > 0) {
            y -= speed;
        }
    }

    public void moveDown() {
        if (y + height + speed < GamePanel.HEIGHT) {
            y += speed;
        }
    }

    public void draw(Graphics g) {
        Graphics2D graphics = (Graphics2D) g;
        graphics.setColor(isPlayer ? PLAYER_COLOR : CPU_COLOR);
        graphics.fillRect(x, y, width, height);
    }

    public Rectangle getBounds() {
        return new Rectangle(x, y, width, height);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}
