package bytservice.frontend;

import bytservice.backend.*;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Список пользователей и регистрация новых (клиентов; менеджер — любых ролей). */
public class UsersForm extends ChildForm {
    private final AppContext context;
    private final DataStore store;
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new String[]{"№", "ФИО", "Телефон", "Логин", "Роль"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public UsersForm(JFrame parent, AppContext context) {
        super(parent, "Пользователи системы");
        this.context = context;
        this.store = context.getStore();
        JPanel top = Style.createPanel();
        top.setBorder(Style.PADDING);
        top.setLayout(new BorderLayout());
        top.add(Style.createTitle("Пользователи"), BorderLayout.WEST);
        add(top, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(tableModel)), BorderLayout.CENTER);
        JPanel buttons = Style.createPanel();
        buttons.setLayout(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(createBackButton());
        JButton addButton = Style.createButton("Зарегистрировать");
        addButton.addActionListener(event -> registerUser());
        buttons.add(addButton);
        add(buttons, BorderLayout.SOUTH);
        fillTable();
        setSize(720, 420);
        setLocationRelativeTo(parent);
        setVisible(true);
    }

    private void fillTable() {
        tableModel.setRowCount(0);
        for (User user : store.getUsers()) {
            tableModel.addRow(new Object[]{user.getId(), user.getFullName(), user.getPhone(), user.getLogin(),
                    user.getRole()});
        }
    }

    private void registerUser() {
        JTextField nameField = new JTextField(20);
        JTextField phoneField = new JTextField(20);
        JTextField loginField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);
        JComboBox<String> roleBox = new JComboBox<>();
        if (context.currentUserHasRole(User.ROLE_MANAGER)) {
            roleBox.addItem(User.ROLE_CLIENT);
            roleBox.addItem(User.ROLE_MASTER);
            roleBox.addItem(User.ROLE_OPERATOR);
            roleBox.addItem(User.ROLE_QUALITY);
        } else {
            roleBox.addItem(User.ROLE_CLIENT);
        }
        Object[] message = {"ФИО:", nameField, "Телефон (11 цифр):", phoneField, "Логин:", loginField,
                "Пароль:", passwordField, "Роль:", roleBox};
        int answer = JOptionPane.showConfirmDialog(this, message, "Регистрация пользователя",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (answer != JOptionPane.OK_OPTION) {
            return;
        }
        String password = new String(passwordField.getPassword());
        String error = validateNewUser(nameField.getText().trim(), phoneField.getText().trim(),
                loginField.getText().trim(), password);
        if (error != null) {
            Messages.showError(this, error);
            return;
        }
        store.addUser(new User(store.nextUserId(), nameField.getText().trim(), phoneField.getText().trim(),
                loginField.getText().trim(), password, (String) roleBox.getSelectedItem()));
        fillTable();
        Messages.showInfo(this, "Пользователь зарегистрирован.");
    }

    private String validateNewUser(String fullName, String phone, String login, String password) {
        if (fullName.isEmpty() || login.isEmpty() || password.isEmpty()) {
            return "Заполните ФИО, логин и пароль.";
        }
        String phoneError = RequestValidator.validatePhone(phone);
        if (phoneError != null) {
            return phoneError;
        }
        if (store.isLoginTaken(login)) {
            return "Логин «" + login + "» уже занят. Выберите другой.";
        }
        return null;
    }
}
