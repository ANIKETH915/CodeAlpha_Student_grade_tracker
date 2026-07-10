import ui.GradeTrackerFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Entry point for the CodeAlpha Student Grade Tracker (Swing GUI).
 */
public class Main {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default look and feel
        }

        SwingUtilities.invokeLater(() -> {
            GradeTrackerFrame frame = new GradeTrackerFrame();
            frame.setVisible(true);
        });
    }
}
