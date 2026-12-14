package bytservice.frontend;

import bytservice.backend.*;

import java.awt.Component;
import javax.swing.JOptionPane;

/** Единые окна сообщений: у каждого типа свой заголовок и пиктограмма. */
public class Messages {

    public static void showError(Component parent, String text) {
        JOptionPane.showMessageDialog(parent, text, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    public static void showWarning(Component parent, String text) {
        JOptionPane.showMessageDialog(parent, text, "Предупреждение", JOptionPane.WARNING_MESSAGE);
    }

    public static void showInfo(Component parent, String text) {
        JOptionPane.showMessageDialog(parent, text, "Информация", JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean confirm(Component parent, String text, String title) {
        Object[] options = {"Да", "Нет"};
        int answer = JOptionPane.showOptionDialog(parent, text, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE, null, options, options[1]);
        return answer == 0;
    }
}
