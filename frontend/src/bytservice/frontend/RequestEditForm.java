package bytservice.frontend;

import bytservice.backend.*;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/** Форма добавления и редактирования заявки (п. 2.1 и 2.2 ТЗ). */
public class RequestEditForm extends ChildForm {
    private static final User NOT_ASSIGNED = new User(RepairRequest.NO_MASTER, "— не назначен —", "", "", "", "");

    private final AppContext context;
    private final DataStore store;
    private final RepairRequest request;
    private final JComboBox<String> typeBox = new JComboBox<>();
    private final JTextField modelField = new JTextField(28);
    private final JTextArea problemArea = new JTextArea(4, 28);
    private final JComboBox<String> statusBox = new JComboBox<>();
    private final JComboBox<User> masterBox = new JComboBox<>();
    private final JComboBox<User> clientBox = new JComboBox<>();

    public RequestEditForm(JFrame parent, AppContext context, RepairRequest request) {
        super(parent, request == null ? "Новая заявка" : "Редактирование заявки №" + request.getId());
        this.context = context;
        this.store = context.getStore();
        this.request = request;
        buildInterface();
        fillFields();
        applyRolePermissions();
        showCentered();
    }

    private void buildInterface() {
        JPanel form = Style.createPanel();
        form.setBorder(Style.PADDING);
        form.setLayout(new GridBagLayout());
        typeBox.setEditable(true);
        store.getTechTypes().forEach(typeBox::addItem);
        store.getStatuses().forEach(statusBox::addItem);
        masterBox.addItem(NOT_ASSIGNED);
        store.getUsersByRole(User.ROLE_MASTER).forEach(masterBox::addItem);
        store.getUsersByRole(User.ROLE_CLIENT).forEach(clientBox::addItem);
        problemArea.setLineWrap(true);
        problemArea.setWrapStyleWord(true);
        addRow(form, 0, "Вид техники:", typeBox);
        addRow(form, 1, "Модель:", modelField);
        addRow(form, 2, "Описание проблемы:", new JScrollPane(problemArea));
        addRow(form, 3, "Статус:", statusBox);
        addRow(form, 4, "Ответственный мастер:", masterBox);
        addRow(form, 5, "Заказчик:", clientBox);
        add(form, BorderLayout.CENTER);

        JPanel buttons = Style.createPanel();
        buttons.setLayout(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(createBackButton());
        javax.swing.JButton saveButton = Style.createButton("Сохранить");
        saveButton.addActionListener(event -> save());
        buttons.add(saveButton);
        add(buttons, BorderLayout.SOUTH);
    }

    private void addRow(JPanel form, int row, String caption, java.awt.Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.NORTHWEST;
        form.add(new JLabel(caption), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
    }

    private void fillFields() {
        if (request == null) {
            statusBox.setSelectedItem(RepairRequest.STATUS_NEW);
            return;
        }
        typeBox.setSelectedItem(request.getTechType());
        modelField.setText(request.getTechModel());
        problemArea.setText(request.getProblemDescription());
        statusBox.setSelectedItem(request.getStatus());
        store.findUser(request.getMasterId()).ifPresent(masterBox::setSelectedItem);
        store.findUser(request.getClientId()).ifPresent(clientBox::setSelectedItem);
    }

    private void applyRolePermissions() {
        boolean isClient = context.currentUserHasRole(User.ROLE_CLIENT);
        boolean isEditing = request != null;
        statusBox.setEnabled(!isClient);
        masterBox.setEnabled(!isClient);
        clientBox.setEnabled(!isClient && !isEditing);
        typeBox.setEnabled(!(isClient && isEditing));
        modelField.setEnabled(!(isClient && isEditing));
        if (isClient) {
            store.findUser(context.getCurrentUser().getId()).ifPresent(clientBox::setSelectedItem);
        }
    }

    private void save() {
        String type = String.valueOf(typeBox.getSelectedItem()).trim();
        String model = modelField.getText().trim();
        String problem = problemArea.getText().trim();
        String error = RequestValidator.validateRequest(type, model, problem);
        if (error != null) {
            Messages.showError(this, error);
            return;
        }
        if (request == null) {
            createRequest(type, model, problem);
        } else {
            updateRequest(type, model, problem);
        }
        dispose();
    }

    private void createRequest(String type, String model, String problem) {
        User client = context.currentUserHasRole(User.ROLE_CLIENT)
                ? context.getCurrentUser()
                : (User) clientBox.getSelectedItem();
        if (client == null) {
            Messages.showError(this, "В системе нет заказчиков. Сначала зарегистрируйте клиента.");
            return;
        }
        User master = (User) masterBox.getSelectedItem();
        RepairRequest created = new RepairRequest(store.nextRequestId(), LocalDate.now(), type, model, problem,
                (String) statusBox.getSelectedItem(), null, "", master.getId(), client.getId());
        store.addRequest(created);
        Messages.showInfo(this, "Заявка №" + created.getId() + " добавлена.");
    }

    private void updateRequest(String type, String model, String problem) {
        String oldStatus = request.getStatus();
        String newStatus = (String) statusBox.getSelectedItem();
        request.setTechType(type);
        request.setTechModel(model);
        request.setProblemDescription(problem);
        request.setMasterId(((User) masterBox.getSelectedItem()).getId());
        request.setStatus(newStatus);
        RequestStatusNotifier.applyCompletionDate(request);
        store.saveRequest(request);
        Messages.showInfo(this, "Изменения по заявке №" + request.getId() + " сохранены.");
        RequestStatusNotifier.notifyIfChanged(this, request, oldStatus);
    }
}
