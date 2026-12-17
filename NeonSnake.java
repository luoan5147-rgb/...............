import javax.swing.*;
import javax.sound.sampled.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

public class NeonSnake extends JPanel implements ActionListener {
    static final int UNIT = 24, COLS = 20, ROWS = 20, TOP = 50, FOOD_COUNT = 5; // 格子大小、網格數、標題列、食物數
    final LinkedList<Point> snake = new LinkedList<>();
    final ArrayList<Point> foods = new ArrayList<>();
    int dx = 0, dy = 0, score = 0, best = 0, tick = 0; // tick 控制動畫閃爍
    boolean gameOver = false, canTurn = true;
    final javax.swing.Timer timer = new javax.swing.Timer(220, this); // 移動速度：220 毫秒（偏慢舒適）
    final Random rand = new Random();

    public NeonSnake() {
        setPreferredSize(new Dimension(COLS * UNIT, ROWS * UNIT + TOP));
        setBackground(new Color(18, 18, 20)); // 深黑灰背景

        // 視窗層級按鍵綁定（支援方向鍵、WASD、空白鍵重玩）
        bind(KeyEvent.VK_UP, () -> turn(0, -1));    bind(KeyEvent.VK_W, () -> turn(0, -1));
        bind(KeyEvent.VK_DOWN, () -> turn(0, 1));   bind(KeyEvent.VK_S, () -> turn(0, 1));
        bind(KeyEvent.VK_LEFT, () -> turn(-1, 0));  bind(KeyEvent.VK_A, () -> turn(-1, 0));
        bind(KeyEvent.VK_RIGHT, () -> turn(1, 0));  bind(KeyEvent.VK_D, () -> turn(1, 0));
        bind(KeyEvent.VK_SPACE, () -> { if (gameOver) initGame(); });

        initGame();
    }

    void bind(int keyCode, Runnable act) {
        String id = String.valueOf(keyCode);
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyCode, 0), id);
        getActionMap().put(id, new AbstractAction() {
            public void actionPerformed(ActionEvent e) { act.run(); }
        });
    }

    void turn(int nx, int ny) {
        if (gameOver || !canTurn) return;
        if (dx + nx != 0 || dy + ny != 0 || (dx == 0 && dy == 0)) {
            dx = nx; dy = ny;
            canTurn = false;
        }
    }

    void initGame() {
        snake.clear();
        foods.clear();
        snake.add(new Point(COLS / 2, ROWS / 2));
        dx = 0; dy = 0; score = 0; gameOver = false; canTurn = true;
        for (int i = 0; i < FOOD_COUNT; i++) spawnFood();
        timer.restart();
        repaint();
    }

    void spawnFood() {
        if (snake.size() + foods.size() >= COLS * ROWS) return;
        Point p;
        do {
            p = new Point(rand.nextInt(COLS), rand.nextInt(ROWS));
        } while (snake.contains(p) || foods.contains(p));
        foods.add(p);
    }

    // 即時合成「叮鈴」吃食物音效（獨立執行緒播放，不卡住畫面）
    void playEatSound() {
        new Thread(() -> {
            try {
                float rate = 22050;
                int len = (int) (rate * 0.1); // 音效長度 0.1 秒
                byte[] buf = new byte[len];
                for (int i = 0; i < len; i++) {
                    double freq = (i < len * 0.45) ? 784 : 1046; // 前半段 784Hz、後半段 1046Hz 升音
                    double fade = 1.0 - (double) i / len; // 音量漸弱避免爆音
                    buf[i] = (byte) (Math.sin(2 * Math.PI * i * freq / rate) * 70 * fade);
                }
                AudioFormat af = new AudioFormat(rate, 8, 1, true, false);
                try (SourceDataLine sdl = AudioSystem.getSourceDataLine(af)) {
                    sdl.open(af);
                    sdl.start();
                    sdl.write(buf, 0, buf.length);
                    sdl.drain();
                }
            } catch (Exception ignored) {}
        }).start();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        tick++;
        if (gameOver || (dx == 0 && dy == 0)) { repaint(); return; }
        Point head = new Point(snake.getFirst().x + dx, snake.getFirst().y + dy);

        if (head.x < 0 || head.x >= COLS || head.y < 0 || head.y >= ROWS || snake.contains(head)) {
            gameOver = true;
            best = Math.max(best, score);
            repaint();
            return;
        }

        snake.addFirst(head);
        if (foods.remove(head)) {
            score += 10;
            playEatSound(); // 吃到食物播放音效
            spawnFood();
        } else {
            snake.removeLast();
        }
        canTurn = true;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 1. 頂部炭灰 HUD 分數列
        g2.setColor(new Color(30, 30, 34));
        g2.fillRect(0, 0, getWidth(), TOP);
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        g2.setColor(new Color(235, 235, 238));
        g2.drawString("SCORE  " + score, 18, 31);
        g2.setColor(new Color(150, 150, 158));
        g2.drawString("BEST  " + best, getWidth() - 105, 31);

        // 2. 極淡灰色格線
        g2.setColor(new Color(255, 255, 255, 12));
        for (int i = 0; i <= COLS; i++) g2.drawLine(i * UNIT, TOP, i * UNIT, getHeight());
        for (int i = 0; i <= ROWS; i++) g2.drawLine(0, TOP + i * UNIT, getWidth(), TOP + i * UNIT);

        // 3. 繪製帶呼吸光暈與高光的食物
        int pulse = (tick % 8 < 4) ? 2 : 0;
        for (Point food : foods) {
            int fx = food.x * UNIT, fy = TOP + food.y * UNIT;
            g2.setColor(new Color(255, 89, 100, 55));
            g2.fillOval(fx - pulse, fy - pulse, UNIT + pulse * 2, UNIT + pulse * 2);
            g2.setColor(new Color(255, 95, 115));
            g2.fillOval(fx + 3, fy + 3, UNIT - 6, UNIT - 6);
            g2.setColor(new Color(255, 255, 255, 210));
            g2.fillOval(fx + 7, fy + 7, 4, 4);
        }

        // 4. 繪製漸層 Q 彈蛇身
        for (int i = snake.size() - 1; i >= 0; i--) {
            Point p = snake.get(i);
            int pad = (i == 0) ? 1 : Math.min(5, 2 + i / 5);
            int gr = Math.max(130, 235 - i * 5), bl = Math.min(245, 175 + i * 4);
            g2.setColor(new Color(44, gr, bl));
            g2.fillRoundRect(p.x * UNIT + pad, TOP + p.y * UNIT + pad, UNIT - pad * 2, UNIT - pad * 2, 12, 12);
        }

        // 5. 繪製蛇頭五官（小舌頭、腮紅、大眼睛）
        Point h = snake.getFirst();
        int fdx = (dx == 0 && dy == 0) ? 1 : dx, fdy = (dx == 0 && dy == 0) ? 0 : dy;
        int px = -fdy, py = fdx;
        int cx = h.x * UNIT + UNIT / 2, cy = TOP + h.y * UNIT + UNIT / 2;

        if (!gameOver && tick % 8 < 5) {
            g2.setColor(new Color(255, 90, 120));
            g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(cx + fdx * 9, cy + fdy * 9, cx + fdx * 15, cy + fdy * 15);
        }
        g2.setColor(new Color(255, 130, 165, 190));
        g2.fillOval(cx - fdx + px * 7 - 2, cy - fdy + py * 7 - 2, 5, 5);
        g2.fillOval(cx - fdx - px * 7 - 2, cy - fdy - py * 7 - 2, 5, 5);

        for (int s : new int[]{-1, 1}) {
            int ex = cx + fdx * 3 + px * 5 * s, ey = cy + fdy * 3 + py * 5 * s;
            g2.setColor(new Color(20, 20, 28));
            g2.fillOval(ex - 3, ey - 3, 6, 6);
            g2.setColor(Color.WHITE);
            g2.fillOval(ex - 2, ey - 2, 2, 2);
        }

        // 6. 開局提示或結束遮罩
        if (!gameOver && dx == 0 && dy == 0) {
            g2.setColor(new Color(210, 210, 215, 180));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g2.drawString("按方向鍵或 WASD 開始遊戲", getWidth() / 2 - 90, getHeight() - 24);
        } else if (gameOver) {
            g2.setColor(new Color(14, 14, 16, 210));
            g2.fillRect(0, TOP, getWidth(), getHeight() - TOP);
            g2.setColor(new Color(255, 89, 100));
            g2.setFont(new Font("SansSerif", Font.BOLD, 30));
            g2.drawString("GAME OVER", getWidth() / 2 - 92, getHeight() / 2);
            g2.setColor(new Color(210, 210, 215));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 14));
            g2.drawString("按 SPACE 鍵重新開始", getWidth() / 2 - 72, getHeight() / 2 + 32);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Neon Snake");
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setResizable(false);
            f.add(new NeonSnake());
            f.pack();
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}
