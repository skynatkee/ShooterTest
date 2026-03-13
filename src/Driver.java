import javax.swing.*;

public class Driver {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ShooterGUI gui = new ShooterGUI();
            gui.setVisible(true);
        });
    }
}