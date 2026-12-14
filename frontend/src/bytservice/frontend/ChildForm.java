package bytservice.frontend;

import bytservice.backend.*;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JButton;
import javax.swing.JFrame;

/** Базовое окно: при закрытии или нажатии «Назад» возвращает пользователя в предыдущее окно. */
public abstract class ChildForm extends JFrame {
    private final JFrame parentForm;

    protected ChildForm(JFrame parentForm, String title) {
        super(title);
        this.parentForm = parentForm;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                returnToParent();
            }
        });
        parentForm.setVisible(false);
    }

    protected JButton createBackButton() {
        JButton backButton = Style.createButton("Назад");
        backButton.addActionListener(event -> dispose());
        return backButton;
    }

    private void returnToParent() {
        if (parentForm instanceof Refreshable refreshable) {
            refreshable.refresh();
        }
        parentForm.setVisible(true);
    }

    protected void showCentered() {
        pack();
        setLocationRelativeTo(parentForm);
        setVisible(true);
    }
}
