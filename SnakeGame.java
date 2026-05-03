package app;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class SnakeGame extends JFrame {

    public SnakeGame() {
        Board board = new Board();
        add(board);
        setTitle("~ Snake Game ~  ( o^..^o)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(SnakeGame::new);
    }
}
