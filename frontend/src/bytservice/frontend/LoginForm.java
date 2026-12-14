package bytservice.frontend;

import bytservice.backend.*;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;

public class LoginForm extends JFrame {
    private final AppContext context;
    private final JTextField loginField = new JTextField(18);
    private final JPasswordField passwordField = new JPasswordField(18);

    public LoginForm(AppContext context) {
        super("БытСервис — Вход в систему");
        this.context = context;
        buildInterface();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setLocationRelativeTo(null);
    }

    private void buildInterface() {
        JPanel form = Style.createPanel();
        form.setBorder(Style.PADDING);
        form.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        form.add(Style.createTitle("Учёт заявок на ремонт"), c);
        c.gridy = 1;
        c.gridwidth = 1;
        form.add(new JLabel("Логин:"), c);
        c.gridx = 1;
        form.add(loginField, c);
        c.gridx = 0;
        c.gridy = 2;
        form.add(new JLabel("Пароль:"), c);
        c.gridx = 1;
        form.add(passwordField, c);
        JButton loginButton = Style.createButton("Войти");
        loginButton.addActionListener(event -> tryLogin());
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 2;
        form.add(loginButton, c);
        getRootPane().setDefaultButton(loginButton);
        add(form, BorderLayout.CENTER);
    }

    private void tryLogin() {
        String login = loginField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (login.isEmpty() || password.isEmpty()) {
            Messages.showWarning(this, "Введите логин и пароль.");
            return;
        }
        Optional<User> user = context.getStore().authenticate(login, password);
        if (user.isEmpty()) {
            Messages.showError(this, "Неверный логин или пароль. Проверьте данные и повторите ввод.");
            passwordField.setText("");
            return;
        }
        context.setCurrentUser(user.get());
        MainForm mainForm = new MainForm(context);
        mainForm.setVisible(true);
        dispose();
    }
}
