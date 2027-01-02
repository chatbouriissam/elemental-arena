package arena.ui;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/**
 * Full-screen maximized window hosting the Java2D {@link ArenaCanvas}.
 */
public class ElementalArenaFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    public ElementalArenaFrame() {
        super("Elemental Arena — Fire vs Ice");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 520));
        setSize(1280, 720);
        ArenaCanvas canvas = new ArenaCanvas();
        setContentPane(canvas);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                canvas.startAudio();
            }

            @Override
            public void windowClosing(WindowEvent e) {
                canvas.stopAudio();
            }
        });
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
