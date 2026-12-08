package game.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public final class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            JFrame frame = new JFrame(
                "Winter Survivors | UI Edition"
            );

            GameUI ui = new GameUI();

            frame.setDefaultCloseOperation(
                JFrame.DO_NOTHING_ON_CLOSE
            );

            frame.setContentPane(ui);
            frame.pack();

            Dimension screen =
                Toolkit.getDefaultToolkit().getScreenSize();

            frame.setSize(
                Math.min(frame.getWidth(), screen.width - 64),
                Math.min(frame.getHeight(), screen.height - 90)
            );

            frame.setMinimumSize(new Dimension(660, 410));
            frame.setLocationRelativeTo(null);

            frame.addWindowListener(new WindowAdapter() {
                public void windowClosing(WindowEvent e) {
                    ui.shutdown();
                    frame.dispose();
                }
            });

            frame.setVisible(true);
            ui.requestFocusInWindow();
            ui.startAudio();
        });
    }
}
