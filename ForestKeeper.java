import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;

public class ForestKeeper extends JFrame {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ForestKeeper());
    }

    CardLayout cardLayout = new CardLayout();
    JPanel mainPanel = new JPanel(cardLayout);
    GamePanel gamePanel;
    LobbyPanel lobbyPanel;
    GameOverPanel gameOverPanel;

    public ForestKeeper() {
        setTitle("Forest Keeper");
        setSize(800, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        lobbyPanel = new LobbyPanel();
        mainPanel.add(lobbyPanel, "Lobby");

        add(mainPanel);
        setVisible(true);
    }

    void switchToGame(String difficulty) {
        gamePanel = new GamePanel(difficulty);
        mainPanel.add(gamePanel, "Game");
        cardLayout.show(mainPanel, "Game");
    }

    void showGameOver(int score, int timePlayed) {
        gameOverPanel = new GameOverPanel(score, timePlayed);
        mainPanel.add(gameOverPanel, "GameOver");
        cardLayout.show(mainPanel, "GameOver");
    }

    class LobbyPanel extends JPanel {
        private Image bgImage;

        public LobbyPanel() {
            setLayout(new GridBagLayout());

            try {
                bgImage = ImageIO.read(new File("MainMenu.png"));
            } catch (IOException e) {
                e.printStackTrace();
            }

            setOpaque(false);

            GridBagConstraints gbc = new GridBagConstraints();
            JLabel title = new JLabel("Forest Keeper");
            title.setFont(new Font("Arial", Font.BOLD, 32));
            title.setForeground(Color.BLACK);

            JButton easy = new JButton("Easy");
            JButton hard = new JButton("Hard");

            easy.setPreferredSize(new Dimension(200, 60));
            hard.setPreferredSize(new Dimension(200, 60));
            easy.setFont(new Font("Arial", Font.BOLD, 20));
            hard.setFont(new Font("Arial", Font.BOLD, 20));

            easy.addActionListener(e -> switchToGame("Easy"));
            hard.addActionListener(e -> switchToGame("Hard"));

            gbc.insets = new Insets(10, 10, 10, 10);
            gbc.gridy = 0; add(title, gbc);
            gbc.gridy = 1; add(easy, gbc);
            gbc.gridy = 2; add(hard, gbc);

            JLabel powerDesc = new JLabel("<html><div style='text-align:Justify;'>"
                + "<b>Power 1</b>: Normalize enemy speed for 20s (10s CD)<br>"
                + "<b>Power 2</b>: Trees invulnerable for 5s (30s CD)<br>"
                + "<b>Power 3</b>: Clear all enemies (45s CD)"
                + "</div></html>");
            powerDesc.setFont(new Font("Calibri", Font.ITALIC, 18));
            powerDesc.setForeground(Color.WHITE);
            gbc.gridy = 3;
            add(powerDesc, gbc);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (bgImage != null) {
                g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
            }
        }
    }

    class FloatingText {
        int x, y, alpha = 255;
        String text;

        public FloatingText(String text, int x, int y) {
            this.text = text;
            this.x = x;
            this.y = y;
        }

        void update() {
            y -= 1;
            alpha -= 3;
        }

        boolean isVisible() {
            return alpha > 0;
        }

        void draw(Graphics g) {
            Graphics2D g2d = (Graphics2D) g;
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha / 255f));
            g2d.setColor(Color.YELLOW);
            g2d.setFont(new Font("Arial", Font.BOLD, 14));
            g2d.drawString(text, x, y);
            g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        }
    }

    class GamePanel extends JPanel implements ActionListener {
        Timer gameTimer;
        Timer enemySpawner;
        ArrayList<Enemy> enemies = new ArrayList<>();
        ArrayList<Tree> trees = new ArrayList<>();
        ArrayList<FloatingText> floatingTexts = new ArrayList<>();
        Random rand = new Random();
        int score = 0, lives = 5, elapsedTime = 0;
        int spawnDelay = 2000;
        double speedMultiplier = 1;
        String difficulty;
        boolean treeInvulnerable = false;
        boolean isPower1Active = false;
        boolean showPower3Effect = false;
        long power3EffectStartTime = 0;

        JButton power1, power2, power3;
        boolean[] cooldown = {false, false, false};

        Image treeImg = new ImageIcon("tree.png").getImage();
        Image bgImage;

        public GamePanel(String difficulty) {
            this.difficulty = difficulty;
            setLayout(null);
            setFocusable(true);

            try {
                bgImage = ImageIO.read(new File("MainMenu.png"));
            } catch (IOException e) {
                e.printStackTrace();
            }

            for (int layer = 0; layer < 2; layer++) {
                int xOffset = 650 - (layer * 45);
                for (int i = 0; i < 10; i++) {
                    trees.add(new Tree(xOffset, 100 + i * 45));
                }
            }

        ImageIcon icon1 = new ImageIcon("Power1.png");
        ImageIcon icon2 = new ImageIcon("Power2.png");
        ImageIcon icon3 = new ImageIcon("Power3.png");

        Image scaled1 = icon1.getImage().getScaledInstance(70, 70, Image.SCALE_SMOOTH);
        Image scaled2 = icon2.getImage().getScaledInstance(70, 70, Image.SCALE_SMOOTH);
        Image scaled3 = icon3.getImage().getScaledInstance(70, 70, Image.SCALE_SMOOTH);

        power1 = new JButton(new ImageIcon(scaled1));
        power2 = new JButton(new ImageIcon(scaled2));
        power3 = new JButton(new ImageIcon(scaled3));

        JButton[] powers = { power1, power2, power3 };
        int[] cooldowns = { 30000, 35000, 45000 };

        for (int i = 0; i < 3; i++) {
            JButton btn = powers[i];
            btn.setBounds(450 + i * 100, 10, 80, 80);
            btn.setBorderPainted(false);
            btn.setContentAreaFilled(false);
            btn.setFocusPainted(false);

            final int index = i;
                btn.addActionListener(e -> usePower(index, cooldowns[index]));
            add(btn);
    }
            gameTimer = new Timer(1000 / 60, this);
            gameTimer.start();

            enemySpawner = new Timer(spawnDelay, e -> spawnEnemy());
            enemySpawner.start();

            new Timer(1000, e -> elapsedTime++).start();

            addMouseListener(new MouseAdapter() {
                public void mousePressed(MouseEvent e) {
                    Iterator<Enemy> it = enemies.iterator();
                    while (it.hasNext()) {
                        Enemy enemy = it.next();
                        if (enemy.contains(e.getPoint())) {
                            score += 10;
                            floatingTexts.add(new FloatingText("+10", enemy.x, enemy.y));
                            it.remove();
                            if (!isPower1Active) {
                                speedMultiplier = 1 + score / 100.0;
                            }
                            break;
                        }
                    }
                }
            });
        }

        void usePower(int index, int cooldownTime) {
            if (cooldown[index]) return;

            switch (index) {
                case 0:
                    isPower1Active = true;
                    speedMultiplier = 1.0;
                    new Timer(20000, e -> {
                        isPower1Active = false;
                        speedMultiplier = 1 + score / 100.0;
                    }).start();
                    break;
                case 1:
                    treeInvulnerable = true;
                    new Timer(5000, e -> treeInvulnerable = false).start();
                    break;
                case 2:
                    score += enemies.size() * 10;
                    enemies.clear();
                    showPower3Effect = true;
                    power3EffectStartTime = System.currentTimeMillis();
                    break;
            }

            cooldown[index] = true;
            JButton[] buttons = { power1, power2, power3 };
            JButton btn = buttons[index];
            btn.setBackground(Color.GRAY);
            btn.setEnabled(false);

            new Timer(cooldownTime, e -> {
                cooldown[index] = false;
                btn.setBackground(Color.GREEN);
                btn.setEnabled(true);
            }).start();
        }

        void spawnEnemy() {
            int numEnemies = rand.nextInt(2) + 1;
            for (int i = 0; i < numEnemies; i++) {
                int minY = 60;
                int maxY = getHeight() - 90;
                int y = rand.nextInt(maxY - minY + 1) + minY;

                int baseSpeed = 2;
                double multiplier = difficulty.equals("Hard") ? 1.5 : 1.0;
                int speed = (int)(baseSpeed * multiplier);

                enemies.add(new Enemy(0, y, speed));
            }
        }

        public void actionPerformed(ActionEvent e) {
            Iterator<Enemy> it = enemies.iterator();
            while (it.hasNext()) {
                Enemy enemy = it.next();
                enemy.move(speedMultiplier);
                for (Tree tree : trees) {
                    if (tree.isAlive && new Rectangle(enemy.x, enemy.y, 30, 30).intersects(tree.getBounds())) {
                        if (!treeInvulnerable) {
                            tree.isAlive = false;
                            lives--;
                        }
                        it.remove();
                        if (lives <= 0) {
                            gameTimer.stop();
                            enemySpawner.stop();
                            showGameOver(score, elapsedTime);
                        }
                        break;
                    }
                }
            }

            floatingTexts.removeIf(f -> !f.isVisible());
            for (FloatingText f : floatingTexts) f.update();

            if (showPower3Effect && System.currentTimeMillis() - power3EffectStartTime > 1000) {
                showPower3Effect = false;
            }

            repaint();
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (bgImage != null) {
                g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
            }

            g.setFont(new Font("Arial", Font.BOLD, 16));

            g.setColor(Color.BLACK);
            g.drawString("Score: " + score, 20, 20);
            g.drawString("Lives: " + lives, 20, 40);
            g.drawString("Time: " + elapsedTime + "s", 20, 60);

            if (treeInvulnerable) {
                g.setColor(Color.YELLOW);
                for (Tree tree : trees) {
                    if (tree.isAlive) {
                        g.fillRect(tree.x - 5, tree.y, 5, 60);
                    }
                }
            }

            if (showPower3Effect) {
                g.setColor(new Color(255, 0, 0, 100));
                g.fillRect(0, 0, getWidth(), getHeight());
            }

            for (Tree tree : trees) {
                tree.draw(g, treeImg);
            }

            for (Enemy enemy : enemies) {
                enemy.draw(g);
            }

            for (FloatingText f : floatingTexts) {
                f.draw(g);
            }
        }
    }

    class Tree {
        int x, y;
        boolean isAlive = true;

        Tree(int x, int y) {
            this.x = x;
            this.y = y;
        }

        void draw(Graphics g, Image img) {
            if (isAlive) {
                g.drawImage(img, x, y, 40, 60, null);
            }
        }

        Rectangle getBounds() {
            return new Rectangle(x, y, 40, 60);
        }
    }

    class Enemy {
        int x, y, size = 50, speed;
        Image image;

        public Enemy(int x, int y, int speed) {
            this.x = x;
            this.y = y;
            this.speed = speed;
            this.image = new ImageIcon("enemy.png").getImage();
        }

        void move(double multiplier) {
            x += (int)(speed * multiplier);
        }

        boolean contains(Point p) {
            int hitboxSize = size + 20;
            int offset = (hitboxSize - size) / 2;
            return new Rectangle(x - offset, y - offset, hitboxSize, hitboxSize).contains(p);
        }

        void draw(Graphics g) {
            g.drawImage(image, x, y, size, size, null);
        }
    }

    class GameOverPanel extends JPanel {
        private Image endImage;

        public GameOverPanel(int score, int timePlayed) {
            setLayout(new GridBagLayout());
            GridBagConstraints gbc = new GridBagConstraints();

            try {
                endImage = ImageIO.read(new File("end.png"));
            } catch (IOException e) {
                e.printStackTrace();
            }

            JLabel gameOver = new JLabel("Game Over");
            gameOver.setFont(new Font("Arial", Font.BOLD, 28));
            gameOver.setForeground(Color.WHITE);

            JLabel scoreLabel = new JLabel("Score: " + score);
            scoreLabel.setFont(new Font("Arial",Font.BOLD, 17));
            scoreLabel.setForeground(Color.WHITE);

            JLabel timeLabel = new JLabel("Time Played: " + timePlayed + "s");
            timeLabel.setFont(new Font("Arial",Font.BOLD, 17));
            timeLabel.setForeground(Color.WHITE);

            JButton retry = new JButton("Play Again");
            JButton back = new JButton("Back to Lobby");

            retry.addActionListener(e -> switchToGame("Easy"));
            back.addActionListener(e -> cardLayout.show(mainPanel, "Lobby"));

            gbc.insets = new Insets(10, 10, 10, 10);
            gbc.gridy = 0; add(gameOver, gbc);
            gbc.gridy = 1; add(scoreLabel, gbc);
            gbc.gridy = 2; add(timeLabel, gbc);
            gbc.gridy = 3; add(retry, gbc);
            gbc.gridy = 4; add(back, gbc);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (endImage != null) {
                g.drawImage(endImage, 0, 0, getWidth(), getHeight(), this);
            }
        }
    }
}
