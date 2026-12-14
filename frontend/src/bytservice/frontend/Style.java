package bytservice.frontend;

import bytservice.backend.*;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.UIManager;
import javax.swing.border.Border;

/** Руководство по стилю: единые шрифты, цвета и размеры для всех окон. */
public class Style {
    public static final Color PRIMARY = new Color(0x1F4E79);
    public static final Color BACKGROUND = new Color(0xF4F6F8);
    public static final Color DANGER = new Color(0xB3261E);
    public static final Font BASE_FONT = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font TITLE_FONT = new Font("SansSerif", Font.BOLD, 20);
    public static final Border PADDING = BorderFactory.createEmptyBorder(12, 12, 12, 12);

    public static void apply() {
        UIManager.put("Label.font", BASE_FONT);
        UIManager.put("Button.font", BASE_FONT);
        UIManager.put("TextField.font", BASE_FONT);
        UIManager.put("TextArea.font", BASE_FONT);
        UIManager.put("ComboBox.font", BASE_FONT);
        UIManager.put("Table.font", BASE_FONT);
        UIManager.put("TableHeader.font", BASE_FONT.deriveFont(Font.BOLD));
        UIManager.put("OptionPane.messageFont", BASE_FONT);
        UIManager.put("OptionPane.buttonFont", BASE_FONT);
        UIManager.put("List.font", BASE_FONT);
    }

    public static JLabel createTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(TITLE_FONT);
        label.setForeground(PRIMARY);
        return label;
    }

    public static JButton createButton(String text) {
        JButton button = new JButton(text);
        button.setPreferredSize(new Dimension(Math.max(120, text.length() * 9 + 30), 34));
        return button;
    }

    public static JPanel createPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(BACKGROUND);
        return panel;
    }
}
