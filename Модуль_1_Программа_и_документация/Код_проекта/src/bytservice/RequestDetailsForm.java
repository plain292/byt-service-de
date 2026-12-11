package bytservice;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

/** Карточка заявки: комментарии, запчасти, статус, привлечение мастера и продление срока. */
public class RequestDetailsForm extends ChildForm {
    private final AppContext context;
    private final DataStore store;
    private final RepairRequest request;
    private final JLabel infoLabel = new JLabel();
    private final DefaultListModel<String> commentsModel = new DefaultListModel<>();
    private final JTextField commentField = new JTextField(30);
    private final JTextField partsField = new JTextField(30);
    private final JComboBox<String> statusBox = new JComboBox<>();

    public RequestDetailsForm(JFrame parent, AppContext context, RepairRequest request) {
        super(parent, "Заявка №" + request.getId());
        this.context = context;
        this.store = context.getStore();
        this.request = request;
        buildInterface();
        reload();
        setSize(760, 560);
        setLocationRelativeTo(parent);
        setVisible(true);
    }

    private boolean canWorkAsMaster() {
        return context.currentUserHasRole(User.ROLE_MASTER) && request.isHandledBy(context.getCurrentUser().getId());
    }

    private boolean canManage() {
        return context.currentUserHasRole(User.ROLE_MANAGER, User.ROLE_QUALITY);
    }

    private void buildInterface() {
        JPanel top = Style.createPanel();
        top.setLayout(new BorderLayout());
        top.setBorder(Style.PADDING);
        top.add(Style.createTitle("Заявка №" + request.getId()), BorderLayout.NORTH);
        top.add(infoLabel, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel center = Style.createPanel();
        center.setLayout(new BorderLayout(8, 8));
        center.setBorder(Style.PADDING);
        center.add(new JLabel("Комментарии мастеров:"), BorderLayout.NORTH);
        center.add(new JScrollPane(new JList<>(commentsModel)), BorderLayout.CENTER);
        center.add(createWorkPanel(), BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);
        add(createButtonPanel(), BorderLayout.SOUTH);
    }

    private JPanel createWorkPanel() {
        JPanel panel = Style.createPanel();
        panel.setLayout(new GridLayout(0, 1, 4, 4));
        boolean canComment = canWorkAsMaster() || canManage();
        if (canComment) {
            JPanel commentRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
            commentRow.add(new JLabel("Комментарий:"));
            commentRow.add(commentField);
            JButton addCommentButton = Style.createButton("Добавить");
            addCommentButton.addActionListener(event -> addComment());
            commentRow.add(addCommentButton);
            panel.add(commentRow);
        }
        if (canWorkAsMaster()) {
            store.getStatuses().forEach(statusBox::addItem);
            statusBox.setSelectedItem(request.getStatus());
            JPanel workRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
            workRow.add(new JLabel("Запчасти и материалы:"));
            workRow.add(partsField);
            panel.add(workRow);
            JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
            statusRow.add(new JLabel("Этап ремонта:"));
            statusRow.add(statusBox);
            JButton saveButton = Style.createButton("Сохранить этап и запчасти");
            saveButton.addActionListener(event -> saveWork());
            statusRow.add(saveButton);
            panel.add(statusRow);
        }
        return panel;
    }

    private JPanel createButtonPanel() {
        JPanel buttons = Style.createPanel();
        buttons.setLayout(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(createBackButton());
        if (canWorkAsMaster()) {
            JButton helpButton = Style.createButton("Запросить помощь");
            helpButton.addActionListener(event -> requestHelp());
            buttons.add(helpButton);
        }
        if (context.currentUserHasRole(User.ROLE_MANAGER, User.ROLE_QUALITY)) {
            JButton attractButton = Style.createButton("Привлечь мастера");
            attractButton.addActionListener(event -> attractMaster());
            buttons.add(attractButton);
            JButton extendButton = Style.createButton("Продлить срок");
            extendButton.addActionListener(event -> extendDeadline());
            buttons.add(extendButton);
        }
        return buttons;
    }

    private void reload() {
        List<String> masterNames = new ArrayList<>();
        masterNames.add(store.getUserName(request.getMasterId()));
        request.getExtraMasterIds().forEach(id -> masterNames.add(store.getUserName(id)));
        infoLabel.setText("<html>" + request.getTechType() + ", " + request.getTechModel()
                + "<br>Проблема: " + request.getProblemDescription()
                + "<br>Статус: <b>" + request.getStatus() + "</b>"
                + "<br>Принята: " + request.getStartDate() + ", срок выполнения: " + request.getPlannedDate()
                + (request.getCompletionDate() == null ? "" : ", выполнена: " + request.getCompletionDate())
                + "<br>Мастера: " + String.join(", ", masterNames)
                + "<br>Заказчик: " + store.getUserName(request.getClientId())
                + "<br>Запчасти: " + (request.getRepairParts().isBlank() ? "—" : request.getRepairParts())
                + "</html>");
        partsField.setText(request.getRepairParts());
        commentsModel.clear();
        for (Comment comment : store.getCommentsOfRequest(request.getId())) {
            commentsModel.addElement(store.getUserName(comment.getMasterId()) + ": " + comment.getMessage());
        }
        if (commentsModel.isEmpty()) {
            commentsModel.addElement("Комментариев пока нет.");
        }
    }

    private void addComment() {
        String message = commentField.getText().trim();
        if (message.isEmpty()) {
            Messages.showWarning(this, "Введите текст комментария.");
            return;
        }
        store.addComment(message, context.getCurrentUser().getId(), request.getId());
        commentField.setText("");
        reload();
    }

    private void saveWork() {
        String oldStatus = request.getStatus();
        String newStatus = (String) statusBox.getSelectedItem();
        if (newStatus == null) {
            Messages.showError(this, "Выберите этап ремонта.");
            return;
        }
        request.setStatus(newStatus);
        request.setRepairParts(partsField.getText().trim());
        RequestStatusNotifier.applyCompletionDate(request);
        reload();
        Messages.showInfo(this, "Данные по заявке №" + request.getId() + " сохранены.");
        RequestStatusNotifier.notifyIfChanged(this, request, oldStatus);
    }

    private void requestHelp() {
        boolean confirmed = Messages.confirm(this,
                "Отправить менеджеру по качеству запрос помощи по заявке №" + request.getId() + "?",
                "Запрос помощи");
        if (!confirmed) {
            return;
        }
        store.addComment("Запрос помощи: ремонт выполнить не удаётся.", context.getCurrentUser().getId(), request.getId());
        reload();
        Messages.showInfo(this, "Запрос отправлен менеджеру по качеству.");
    }

    private void attractMaster() {
        List<User> candidates = new ArrayList<>();
        for (User master : store.getUsersByRole(User.ROLE_MASTER)) {
            if (!request.isHandledBy(master.getId())) {
                candidates.add(master);
            }
        }
        if (candidates.isEmpty()) {
            Messages.showInfo(this, "Все мастера уже назначены на эту заявку.");
            return;
        }
        Object chosen = JOptionPane.showInputDialog(this, "Выберите мастера для привлечения:", "Привлечение мастера",
                JOptionPane.QUESTION_MESSAGE, null, candidates.toArray(), candidates.get(0));
        if (chosen == null) {
            return;
        }
        User master = (User) chosen;
        if (request.getMasterId() == RepairRequest.NO_MASTER) {
            request.setMasterId(master.getId());
        } else {
            request.getExtraMasterIds().add(master.getId());
        }
        store.addComment("К заявке привлечён мастер " + master.getFullName() + ".", context.getCurrentUser().getId(), request.getId());
        reload();
        Messages.showInfo(this, "Мастер " + master.getFullName() + " привлечён к заявке №" + request.getId() + ".");
    }

    private void extendDeadline() {
        if (request.isCompleted()) {
            Messages.showWarning(this, "Заявка уже выполнена, продлевать срок не нужно.");
            return;
        }
        String input = JOptionPane.showInputDialog(this, "Новый срок выполнения (ГГГГ-ММ-ДД):",
                "Продление срока", JOptionPane.QUESTION_MESSAGE);
        if (input == null) {
            return;
        }
        LocalDate newDate = parseDate(input.trim());
        String error = RequestValidator.validateNewDeadline(request.getPlannedDate(), newDate);
        if (error != null) {
            Messages.showError(this, error);
            return;
        }
        boolean clientAgreed = Messages.confirm(this,
                "Клиент " + store.getUserName(request.getClientId()) + " согласовал новый срок " + newDate + "?",
                "Согласование с клиентом");
        if (!clientAgreed) {
            Messages.showWarning(this, "Без согласия клиента срок продлить нельзя.");
            return;
        }
        request.setPlannedDate(newDate);
        store.addComment("Срок продлён до " + newDate + " по согласованию с клиентом.", context.getCurrentUser().getId(), request.getId());
        reload();
        Messages.showInfo(this, "Срок выполнения продлён до " + newDate + ".");
    }

    private LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException exception) {
            return null;
        }
    }
}
