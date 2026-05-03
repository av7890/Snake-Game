package app;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;
import javax.swing.*;

public class Board extends JPanel implements ActionListener {

    private final int B_WIDTH    = 630;
    private final int B_HEIGHT   = 680;
    private final int HUD_HEIGHT = 50;
    private final int PADDING    = 15;
    private final int PLAY_SIZE  = 600;
    private final int DOT_SIZE   = 15;
    private final int ALL_DOTS   = (PLAY_SIZE * PLAY_SIZE) / (DOT_SIZE * DOT_SIZE);
    private final int RAND_CELLS = (PLAY_SIZE / DOT_SIZE) - 1;
    private final int INITIAL_DELAY = 140;
    private final int MIN_DELAY     = 50;

    private final int OFFSET_X = PADDING;
    private final int OFFSET_Y = HUD_HEIGHT + PADDING;

    private final int[] x = new int[ALL_DOTS];
    private final int[] y = new int[ALL_DOTS];
    private int dots;

    private int apple_x, apple_y;
    private int golden_x, golden_y;
    private boolean goldenActive = false;
    private Timer goldenTimer;

    private int poison_x, poison_y;
    private boolean poisonActive     = false;
    private boolean isUncontrollable = false;
    private int uncontrollTimeLeft   = 0;
    private Timer poisonSpawnTimer;
    private Timer uncontrollCountdown;

    private boolean leftDirection  = false;
    private boolean rightDirection = true;
    private boolean upDirection    = false;
    private boolean downDirection  = false;

    private boolean inGame      = false;
    private boolean paused      = false;
    private boolean onStartMenu = true;

    private int score       = 0;
    private int highScore   = 0;
    private int applesEaten = 0;
    private int currentDelay;

    private Timer timer;

    private Image ballImg, appleImg, headImg;
    private Image goldenAppleImg, poisonAppleImg, gameOverImg;

    private final String[] happyEmotes  = { "( \u02d8\u25bd\u02d8)\u3063", "(\uff89\u25d5\u30ee\u25d5)\uff89", "(\u0294\u25e6\u1d25\u25e6\u0294)", "(\u2312\u203f\u2312)" };
    private final String[] sadEmotes    = { "(\uff1b\u03c9\uff1b)", "(\u256e_\u256f)", "(\u0ca5\u2f4f\u0ca5)" };
    private final String[] poisonEmotes = { "(\u2299_\u2299;)", "(\u00d7_\u00d7)", "(\ufe26\u00b0\u1d4c\u03b4\u00b0\u1d45\ufe27)" };
    private String currentEmote = "( \u02d8\u25bd\u02d8)\u3063";

    private final Random rand = new Random();

    private final Color PINK_LIGHT  = new Color(255, 182, 210);
    private final Color PINK_MED    = new Color(255, 105, 161);
    private final Color PINK_DARK   = new Color(200,  60, 110);
    private final Color GREEN_LIGHT = new Color(140, 240, 140);
    private final Color GREEN_MED   = new Color( 60, 200,  80);
    private final Color GREEN_DARK  = new Color( 30, 130,  50);
    private final Color BG_COLOR    = new Color( 18,  18,  28);
    private final Color GRID_COLOR  = new Color( 35,  35,  50);
    private final Color PANEL_BG    = new Color( 28,  28,  42, 210);

    public Board() { initBoard(); }

    private void initBoard() {
        addKeyListener(new TAdapter());
        setBackground(BG_COLOR);
        setFocusable(true);
        setPreferredSize(new Dimension(B_WIDTH, B_HEIGHT));
        loadImages();
        showStartMenu();
    }

    private void loadImages() {
        try { ballImg        = new ImageIcon(getClass().getResource("/resources/dot.png")).getImage();         } catch (Exception ignored) {}
        try { appleImg       = new ImageIcon(getClass().getResource("/resources/apple.png")).getImage();       } catch (Exception ignored) {}
        try { headImg        = new ImageIcon(getClass().getResource("/resources/head.png")).getImage();        } catch (Exception ignored) {}
        try { goldenAppleImg = new ImageIcon(getClass().getResource("/resources/golden_apple.png")).getImage();} catch (Exception ignored) {}
        try { poisonAppleImg = new ImageIcon(getClass().getResource("/resources/poison_apple.png")).getImage();} catch (Exception ignored) {}
        try { gameOverImg    = new ImageIcon(getClass().getResource("/resources/game_over.png")).getImage();   } catch (Exception ignored) {}
    }

    private void showStartMenu() { onStartMenu = true; inGame = false; paused = false; repaint(); }

    private void initGame() {
        onStartMenu = false; inGame = true; paused = false;
        dots = 3; score = 0; applesEaten = 0; currentDelay = INITIAL_DELAY;
        leftDirection = false; rightDirection = true; upDirection = false; downDirection = false;
        currentEmote = happyEmotes[rand.nextInt(happyEmotes.length)];

        for (int z = 0; z < dots; z++) { x[z] = OFFSET_X + (6-z)*DOT_SIZE; y[z] = OFFSET_Y + 6*DOT_SIZE; }

        goldenActive = false; poisonActive = false; isUncontrollable = false;
        stopAllSpecialTimers();
        locateApple();
        scheduleGoldenApple();
        schedulePoisonApple();
        if (timer != null) timer.stop();
        timer = new Timer(currentDelay, this);
        timer.start();
    }

    private void stopAllSpecialTimers() {
        if (goldenTimer         != null) { goldenTimer.stop();         goldenTimer = null; }
        if (poisonSpawnTimer    != null) { poisonSpawnTimer.stop();    poisonSpawnTimer = null; }
        if (uncontrollCountdown != null) { uncontrollCountdown.stop(); uncontrollCountdown = null; }
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        draw(g2);
    }

    private void draw(Graphics2D g) {
        if (onStartMenu) { drawStartMenu(g); return; }
        if (!inGame)      { drawGameOver(g);  return; }
        drawPlayArea(g);
        drawHUD(g);
        if (paused)           drawPauseOverlay(g);
        if (isUncontrollable) drawPoisonOverlay(g);
        Toolkit.getDefaultToolkit().sync();
    }

    // ── START MENU ────────────────────────────
    private void drawStartMenu(Graphics2D g) {
        GradientPaint bg = new GradientPaint(0,0,new Color(18,10,30),0,B_HEIGHT,new Color(10,30,20));
        g.setPaint(bg); g.fillRect(0,0,B_WIDTH,B_HEIGHT);
        g.setColor(new Color(255,105,161,25));
        for (int i=0;i<B_WIDTH;i+=20) for (int j=0;j<B_HEIGHT;j+=20) g.fillOval(i,j,4,4);

        drawCard(g, B_WIDTH/2-220, 75, 440, 160, PANEL_BG, PINK_MED, 3);
        g.setFont(new Font("Monospaced", Font.BOLD, 44));
        drawShadow(g, "~ SNAKE GAME ~", B_WIDTH/2, 148, PINK_LIGHT, PINK_DARK);
        g.setFont(new Font("Monospaced", Font.PLAIN, 15));
        drawShadow(g, "Eat apples. Grow big. Stay cute.", B_WIDTH/2, 196, GREEN_LIGHT, GREEN_DARK);

        drawCard(g, B_WIDTH/2-205, 265, 410, 215, PANEL_BG, GREEN_MED, 2);
        String[] labels = { "Arrow Keys", "P / ESC", "R / ENTER" };
        String[] descs  = { "Move  (o^..^o)", "Pause / Resume", "Restart game" };
        g.setFont(new Font("Monospaced", Font.PLAIN, 14));
        for (int i=0; i<labels.length; i++) {
            int ky = 305 + i*56;
            g.setColor(PINK_MED);
            g.fill(new RoundRectangle2D.Float(B_WIDTH/2-188, ky-18, 112, 26, 10, 10));
            g.setColor(Color.WHITE);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(labels[i], B_WIDTH/2-188+(112-fm.stringWidth(labels[i]))/2, ky);
            g.setColor(GREEN_LIGHT);
            g.setFont(new Font("Monospaced", Font.PLAIN, 13));
            g.drawString(descs[i], B_WIDTH/2-60, ky);
            g.setFont(new Font("Monospaced", Font.PLAIN, 14));
        }

        drawCard(g, B_WIDTH/2-200, 510, 400, 78, PANEL_BG, PINK_LIGHT, 1);
        g.setFont(new Font("Monospaced", Font.BOLD, 13));
        String[] ai = { "Apple +10", "Golden +50", "Poison -20!" };
        Color[] ac  = { new Color(255,120,120), new Color(255,215,80), new Color(200,80,240) };
        for (int i=0; i<ai.length; i++) { g.setColor(ac[i]); g.drawString(ai[i], B_WIDTH/2-178+i*136, 556); }

        g.setFont(new Font("Monospaced", Font.BOLD, 18));
        drawShadow(g, "[ PRESS ENTER TO PLAY ]", B_WIDTH/2, 628, PINK_LIGHT, PINK_DARK);
    }

    // ── GAME OVER ────────────────────────────
    private void drawGameOver(Graphics2D g) {
        GradientPaint bg = new GradientPaint(0,0,new Color(30,5,20),0,B_HEIGHT,new Color(5,20,30));
        g.setPaint(bg); g.fillRect(0,0,B_WIDTH,B_HEIGHT);

        if (gameOverImg != null)
            g.drawImage(gameOverImg, B_WIDTH/2-200, 55, 400, 200, this);
        else {
            g.setFont(new Font("Monospaced", Font.BOLD, 52));
            drawShadow(g, "GAME OVER", B_WIDTH/2, 155, PINK_MED, PINK_DARK);
        }

        g.setFont(new Font("Monospaced", Font.PLAIN, 28));
        drawShadow(g, sadEmotes[rand.nextInt(sadEmotes.length)], B_WIDTH/2, 288, new Color(255,160,200), PINK_DARK);

        drawCard(g, B_WIDTH/2-200, 315, 400, 140, PANEL_BG, PINK_MED, 2);
        g.setFont(new Font("Monospaced", Font.BOLD, 20));
        g.setColor(PINK_LIGHT);  drawCentered(g, "Score:  " + score,     B_WIDTH/2, 365);
        g.setColor(new Color(255,220,80)); drawCentered(g, "Best:   " + highScore, B_WIDTH/2, 400);
        g.setColor(GREEN_LIGHT); g.setFont(new Font("Monospaced", Font.PLAIN, 14));
        drawCentered(g, "Apples eaten: " + applesEaten, B_WIDTH/2, 430);

        g.setFont(new Font("Monospaced", Font.BOLD, 16));
        drawShadow(g, "[ ENTER or R ] to play again", B_WIDTH/2, 515, GREEN_LIGHT, GREEN_DARK);
    }

    // ── PLAY AREA ────────────────────────────
    private void drawPlayArea(Graphics2D g) {
        drawCard(g, OFFSET_X-5, OFFSET_Y-5, PLAY_SIZE+10, PLAY_SIZE+10, new Color(20,20,35), PINK_MED, 2);
        g.setColor(GRID_COLOR);
        for (int row=0; row<PLAY_SIZE; row+=DOT_SIZE)
            for (int col=0; col<PLAY_SIZE; col+=DOT_SIZE)
                g.fillRect(OFFSET_X+col+6, OFFSET_Y+row+6, 2, 2);

        if (appleImg != null) g.drawImage(appleImg, apple_x, apple_y, DOT_SIZE, DOT_SIZE, this);
        else { g.setColor(PINK_MED); g.fillOval(apple_x+1, apple_y+1, DOT_SIZE-2, DOT_SIZE-2); }

        if (goldenActive) {
            if (goldenAppleImg != null) g.drawImage(goldenAppleImg, golden_x, golden_y, DOT_SIZE, DOT_SIZE, this);
            else { g.setColor(new Color(255,215,0)); g.fillOval(golden_x+1, golden_y+1, DOT_SIZE-2, DOT_SIZE-2); }
        }
        if (poisonActive) {
            if (poisonAppleImg != null) g.drawImage(poisonAppleImg, poison_x, poison_y, DOT_SIZE, DOT_SIZE, this);
            else { g.setColor(new Color(160,0,200)); g.fillOval(poison_x+1, poison_y+1, DOT_SIZE-2, DOT_SIZE-2); }
        }

        for (int z=0; z<dots; z++) {
            if (z==0) {
                if (headImg != null) g.drawImage(headImg, x[z], y[z], DOT_SIZE, DOT_SIZE, this);
                else { g.setColor(GREEN_MED); g.fillRoundRect(x[z]+1, y[z]+1, DOT_SIZE-2, DOT_SIZE-2, 6,6); }
            } else {
                if (ballImg != null) g.drawImage(ballImg, x[z], y[z], DOT_SIZE, DOT_SIZE, this);
                else {
                    float t = (float)z/dots;
                    g.setColor(blend(GREEN_MED, GREEN_DARK, t));
                    g.fillRoundRect(x[z]+2, y[z]+2, DOT_SIZE-4, DOT_SIZE-4, 4,4);
                }
            }
        }
    }

    // ── HUD ──────────────────────────────────
    private void drawHUD(Graphics2D g) {
        g.setColor(new Color(15,15,25,230)); g.fillRect(0,0,B_WIDTH,HUD_HEIGHT);
        g.setColor(PINK_MED); g.fillRect(0, HUD_HEIGHT-2, B_WIDTH, 2);
        drawBadge(g, PADDING,       8, "Score " + score,                 PINK_MED,                  Color.WHITE);
        drawBadge(g, PADDING+125,   8, "Best  " + highScore,             new Color(200,160,40),     Color.WHITE);
        int spd = (INITIAL_DELAY - currentDelay)/10 + 1;
        drawBadge(g, PADDING+250,   8, "Speed " + spd,                   GREEN_MED,                 Color.WHITE);
        g.setFont(new Font("Monospaced", Font.PLAIN, 13));
        g.setColor(PINK_LIGHT);
        g.drawString(currentEmote, B_WIDTH-165, 31);
    }

    private void drawBadge(Graphics2D g, int bx, int by, String text, Color bg, Color fg) {
        g.setColor(new Color(bg.getRed(),bg.getGreen(),bg.getBlue(),170));
        g.fill(new RoundRectangle2D.Float(bx,by,110,30,12,12));
        g.setColor(bg); g.setStroke(new BasicStroke(1.5f));
        g.draw(new RoundRectangle2D.Float(bx,by,110,30,12,12));
        g.setStroke(new BasicStroke(1));
        g.setFont(new Font("Monospaced", Font.BOLD, 13));
        g.setColor(fg);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, bx+(110-fm.stringWidth(text))/2, by+20);
    }

    // ── OVERLAYS ─────────────────────────────
    private void drawPauseOverlay(Graphics2D g) {
        g.setColor(new Color(0,0,0,150)); g.fillRect(0,0,B_WIDTH,B_HEIGHT);
        drawCard(g, B_WIDTH/2-165, B_HEIGHT/2-75, 330,150, PANEL_BG, GREEN_MED, 2);
        g.setFont(new Font("Monospaced", Font.BOLD, 28));
        drawShadow(g, "PAUSED  (-_-)zzz", B_WIDTH/2, B_HEIGHT/2-15, GREEN_LIGHT, GREEN_DARK);
        g.setFont(new Font("Monospaced", Font.PLAIN, 14));
        drawShadow(g, "[ P ] or [ ESC ] to resume", B_WIDTH/2, B_HEIGHT/2+32, Color.WHITE, new Color(50,50,50));
    }

    private void drawPoisonOverlay(Graphics2D g) {
        g.setColor(new Color(120,0,160,75)); g.fillRect(0,0,B_WIDTH,B_HEIGHT);
        drawCard(g, B_WIDTH/2-170, OFFSET_Y+4, 340, 42, new Color(60,0,80,200), new Color(180,0,200), 2);
        g.setFont(new Font("Monospaced", Font.BOLD, 14));
        drawShadow(g, "POISONED! " + uncontrollTimeLeft + "s  " + poisonEmotes[rand.nextInt(poisonEmotes.length)],
                B_WIDTH/2, OFFSET_Y+29, new Color(255,120,255), new Color(80,0,80));
    }

    // ── HELPERS ──────────────────────────────
    private void drawCard(Graphics2D g, int cx, int cy, int cw, int ch, Color fill, Color border, int bw) {
        g.setColor(fill); g.fill(new RoundRectangle2D.Float(cx,cy,cw,ch,16,16));
        g.setColor(border); g.setStroke(new BasicStroke(bw));
        g.draw(new RoundRectangle2D.Float(cx,cy,cw,ch,16,16));
        g.setStroke(new BasicStroke(1));
    }

    private void drawShadow(Graphics2D g, String text, int cx, int cy, Color main, Color shadow) {
        FontMetrics fm = g.getFontMetrics();
        int tx = cx - fm.stringWidth(text)/2;
        g.setColor(shadow); g.drawString(text, tx+2, cy+2);
        g.setColor(main);   g.drawString(text, tx, cy);
    }

    private void drawCentered(Graphics2D g, String text, int cx, int cy) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, cx - fm.stringWidth(text)/2, cy);
    }

    private Color blend(Color a, Color b, float t) {
        return new Color(
            (int)(a.getRed()  +(b.getRed()  -a.getRed())  *t),
            (int)(a.getGreen()+(b.getGreen()-a.getGreen())*t),
            (int)(a.getBlue() +(b.getBlue() -a.getBlue()) *t));
    }

    // ── GAME LOGIC ───────────────────────────
    private void checkApple() {
        if (x[0]==apple_x && y[0]==apple_y) {
            dots++; score+=10; applesEaten++;
            updateHighScore(); increaseSpeedIfNeeded(); locateApple();
            currentEmote = happyEmotes[rand.nextInt(happyEmotes.length)];
        }
        if (goldenActive && x[0]==golden_x && y[0]==golden_y) {
            dots++; score+=50; goldenActive=false; updateHighScore();
            if (goldenTimer!=null) goldenTimer.stop();
            currentEmote = "(o^..^o)* yay!";
        }
        if (poisonActive && x[0]==poison_x && y[0]==poison_y) {
            score=Math.max(0,score-20); poisonActive=false; triggerUncontrollable();
        }
    }

    private void increaseSpeedIfNeeded() {
        if (applesEaten%5==0) { currentDelay=Math.max(MIN_DELAY,currentDelay-10); timer.setDelay(currentDelay); }
    }

    private void updateHighScore() { if (score>highScore) highScore=score; }

    private void move() {
        if (isUncontrollable) {
            int dir=rand.nextInt(4);
            leftDirection=dir==0; rightDirection=dir==1; upDirection=dir==2; downDirection=dir==3;
        }
        for (int z=dots-1; z>0; z--) { x[z]=x[z-1]; y[z]=y[z-1]; }
        if (leftDirection)  x[0]-=DOT_SIZE;
        if (rightDirection) x[0]+=DOT_SIZE;
        if (upDirection)    y[0]-=DOT_SIZE;
        if (downDirection)  y[0]+=DOT_SIZE;
    }

    private void checkCollision() {
        for (int z=dots-1; z>3; z--)
            if (x[0]==x[z] && y[0]==y[z]) inGame=false;

        if (x[0]>=OFFSET_X+PLAY_SIZE) x[0]=OFFSET_X;
        if (x[0]<OFFSET_X)            x[0]=OFFSET_X+PLAY_SIZE-DOT_SIZE;
        if (y[0]>=OFFSET_Y+PLAY_SIZE) y[0]=OFFSET_Y;
        if (y[0]<OFFSET_Y)            y[0]=OFFSET_Y+PLAY_SIZE-DOT_SIZE;

        if (!inGame) { timer.stop(); stopAllSpecialTimers(); updateHighScore(); }
    }

    private void locateApple() {
        apple_x = OFFSET_X + rand.nextInt(RAND_CELLS)*DOT_SIZE;
        apple_y = OFFSET_Y + rand.nextInt(RAND_CELLS)*DOT_SIZE;
    }

    private void scheduleGoldenApple() {
        Timer t = new Timer((15+rand.nextInt(10))*1000, e -> spawnGoldenApple());
        t.setRepeats(false); t.start();
    }

    private void spawnGoldenApple() {
        if (!inGame) return;
        golden_x = OFFSET_X + rand.nextInt(RAND_CELLS)*DOT_SIZE;
        golden_y = OFFSET_Y + rand.nextInt(RAND_CELLS)*DOT_SIZE;
        goldenActive = true;
        goldenTimer = new Timer(5000, e -> { goldenActive=false; scheduleGoldenApple(); });
        goldenTimer.setRepeats(false); goldenTimer.start();
    }

    private void schedulePoisonApple() {
        poisonSpawnTimer = new Timer((20+rand.nextInt(10))*1000, e -> spawnPoisonApple());
        poisonSpawnTimer.setRepeats(false); poisonSpawnTimer.start();
    }

    private void spawnPoisonApple() {
        if (!inGame) return;
        poison_x = OFFSET_X + rand.nextInt(RAND_CELLS)*DOT_SIZE;
        poison_y = OFFSET_Y + rand.nextInt(RAND_CELLS)*DOT_SIZE;
        poisonActive = true;
        Timer vanish = new Timer(8000, e -> { poisonActive=false; schedulePoisonApple(); });
        vanish.setRepeats(false); vanish.start();
    }

    private void triggerUncontrollable() {
        isUncontrollable=true; uncontrollTimeLeft=4;
        uncontrollCountdown = new Timer(1000, e -> {
            uncontrollTimeLeft--;
            if (uncontrollTimeLeft<=0) {
                isUncontrollable=false; uncontrollCountdown.stop();
                currentEmote=happyEmotes[rand.nextInt(happyEmotes.length)];
                schedulePoisonApple();
            }
        });
        uncontrollCountdown.start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (inGame && !paused) { checkApple(); checkCollision(); move(); }
        repaint();
    }

    private class TAdapter extends KeyAdapter {
        @Override
        public void keyPressed(KeyEvent e) {
            int key = e.getKeyCode();
            if (onStartMenu && key==KeyEvent.VK_ENTER)        { initGame(); return; }
            if (!inGame && !onStartMenu && (key==KeyEvent.VK_ENTER || key==KeyEvent.VK_R)) { initGame(); return; }
            if (inGame && (key==KeyEvent.VK_P || key==KeyEvent.VK_ESCAPE)) {
                paused=!paused;
                if (paused) timer.stop(); else timer.start();
                repaint(); return;
            }
            if (!inGame || paused || isUncontrollable) return;
            if (key==KeyEvent.VK_LEFT  && !rightDirection) { leftDirection=true;  upDirection=false; downDirection=false; }
            if (key==KeyEvent.VK_RIGHT && !leftDirection)  { rightDirection=true; upDirection=false; downDirection=false; }
            if (key==KeyEvent.VK_UP    && !downDirection)  { upDirection=true;    rightDirection=false; leftDirection=false; }
            if (key==KeyEvent.VK_DOWN  && !upDirection)    { downDirection=true;  rightDirection=false; leftDirection=false; }
        }
    }
}
