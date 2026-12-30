package arena.ui;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;

/**
 * Full-screen maximized window hosting the Java2D {@link ArenaCanvas}.
 */
public class ElementalArenaFrame extends JFrame {

    public ElementalArenaFrame() {
        super("Elemental Arena — Fire vs Ice");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 520));
        setSize(1280, 720);
        setContentPane(new ArenaCanvas());
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            ElementalArenaFrame frame = new ElementalArenaFrame();
            frame.setVisible(true);
        });
    }
}
