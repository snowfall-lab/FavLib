package main;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import ui.LibraryGUI;

public class Main {

    public static void main(String[] args) {

        // Optional: nicer look than the default Swing theme
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception e) {
            // If Nimbus is not available, the default look is used
        }

        SwingUtilities.invokeLater(() -> {
            new LibraryGUI();
        });
    }
}
