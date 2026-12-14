package bytservice.frontend;

import bytservice.backend.*;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

/** Главное окно: список заявок, поиск и переходы к остальным формам. */
public class MainForm extends JFrame implements Refreshable {
    private static final String ALL_STATUSES = "Все статусы";
    private static final String[] COLUMNS = {"№", "Дата", "Вид техники", "Модель", "Проблема", "Статус",
            "Мастер", "Заказчик", "Срок"};
    private static final int DEADLINE_COLUMN = 8;

    private final AppContext context;
    private final DataStore store;
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JTextField searchField = new JTextField(20);
    private final JComboBox<String> statusFilter = new JComboBox<>();
    private final List<RepairRequest> shownRequests = new ArrayList<>();

    public MainForm(AppContext context) {
        super("БытСервис — Заявки на ремонт");
        this.context = context;
        this.store = context.getStore();
        buildInterface();
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1320, 600);
        setLocationRelativeTo(null);
        refresh();
    }

    private void buildInterface() {
        JPanel top = Style.createPanel();
        top.setLayout(new BorderLayout());
        top.setBorder(Style.PADDING);
        top.add(Style.createTitle("Заявки на ремонт бытовой техники"), BorderLayout.WEST);
        User user = context.getCurrentUser();
        top.add(new JLabel(user.getFullName() + " (" + user.getRole() + ")"), BorderLayout.EAST);

        JPanel searchPanel = Style.createPanel();
        searchPanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(new JLabel("Поиск (номер, модель, проблема, мастер):"));
        searchPanel.add(searchField);
        statusFilter.addItem(ALL_STATUSES);
        store.getStatuses().forEach(statusFilter::addItem);
        searchPanel.add(statusFilter);
        JButton searchButton = Style.createButton("Найти");
        searchButton.addActionListener(event -> runSearch());
        searchPanel.add(searchButton);
        JButton resetButton = Style.createButton("Сбросить");
        resetButton.addActionListener(event -> resetSearch());
        searchPanel.add(resetButton);

        JPanel north = new JPanel(new BorderLayout());
        north.add(top, BorderLayout.NORTH);
        north.add(searchPanel, BorderLayout.SOUTH);
        add(north, BorderLayout.NORTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        int[] columnWidths = {40, 90, 130, 230, 290, 140, 180, 180, 90};
        for (int i = 0; i < columnWidths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(columnWidths[i]);
        }
        table.getColumnModel().getColumn(DEADLINE_COLUMN).setCellRenderer(createDeadlineRenderer());
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(createButtonPanel(), BorderLayout.SOUTH);
    }

    private JPanel createButtonPanel() {
        JPanel panel = Style.createPanel();
        panel.setLayout(new FlowLayout(FlowLayout.LEFT));
        if (context.currentUserHasRole(User.ROLE_MANAGER, User.ROLE_OPERATOR, User.ROLE_CLIENT)) {
            panel.add(createAction("Добавить", this::addRequest));
        }
        panel.add(createAction("Открыть", this::openRequest));
        if (context.currentUserHasRole(User.ROLE_MANAGER, User.ROLE_OPERATOR, User.ROLE_CLIENT)) {
            panel.add(createAction("Изменить", this::editRequest));
        }
        if (context.currentUserHasRole(User.ROLE_MANAGER)) {
            panel.add(createAction("Удалить", this::deleteRequest));
        }
        if (context.currentUserHasRole(User.ROLE_MANAGER, User.ROLE_QUALITY)) {
            panel.add(createAction("Статистика", () -> new StatisticsForm(this, context)));
            panel.add(createAction("QR-код опроса", () -> new QrForm(this)));
        }
        if (context.currentUserHasRole(User.ROLE_MANAGER, User.ROLE_OPERATOR)) {
            panel.add(createAction("Пользователи", () -> new UsersForm(this, context)));
        }
        panel.add(createAction("Выйти", this::logout));
        return panel;
    }

    private JButton createAction(String title, Runnable action) {
        JButton button = Style.createButton(title);
        button.addActionListener(event -> action.run());
        return button;
    }

    private DefaultTableCellRenderer createDeadlineRenderer() {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                Component cell = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
                boolean overdue = row < shownRequests.size() && shownRequests.get(row).isOverdue(LocalDate.now());
                cell.setForeground(overdue && !selected ? Style.DANGER : table.getForeground());
                return cell;
            }
        };
    }

    private List<RepairRequest> getAvailableRequests() {
        User user = context.getCurrentUser();
        List<RepairRequest> result = new ArrayList<>();
        for (RepairRequest request : store.getRequests()) {
            boolean visible = switch (user.getRole()) {
                case User.ROLE_CLIENT -> request.getClientId() == user.getId();
                case User.ROLE_MASTER -> request.isHandledBy(user.getId());
                default -> true;
            };
            if (visible) {
                result.add(request);
            }
        }
        return result;
    }

    private boolean matchesSearch(RepairRequest request, String text) {
        if (text.isEmpty()) {
            return true;
        }
        String haystack = (request.getId() + " " + request.getTechType() + " " + request.getTechModel() + " "
                + request.getProblemDescription() + " " + store.getUserName(request.getMasterId()) + " "
                + store.getUserName(request.getClientId())).toLowerCase();
        return haystack.contains(text.toLowerCase());
    }

    @Override
    public void refresh() {
        fillTable(searchField.getText().trim(), (String) statusFilter.getSelectedItem());
    }

    private void fillTable(String searchText, String status) {
        tableModel.setRowCount(0);
        shownRequests.clear();
        for (RepairRequest request : getAvailableRequests()) {
            boolean statusMatches = ALL_STATUSES.equals(status) || request.getStatus().equals(status);
            if (statusMatches && matchesSearch(request, searchText)) {
                shownRequests.add(request);
                tableModel.addRow(new Object[]{request.getId(), request.getStartDate(), request.getTechType(),
                        request.getTechModel(), request.getProblemDescription(), request.getStatus(),
                        store.getUserName(request.getMasterId()), store.getUserName(request.getClientId()),
                        request.getPlannedDate()});
            }
        }
    }

    private void runSearch() {
        fillTable(searchField.getText().trim(), (String) statusFilter.getSelectedItem());
        if (shownRequests.isEmpty()) {
            Messages.showInfo(this, "По вашему запросу заявок не найдено.");
        }
    }

    private void resetSearch() {
        searchField.setText("");
        statusFilter.setSelectedIndex(0);
        refresh();
    }

    private Optional<RepairRequest> getSelectedRequest() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Messages.showWarning(this, "Сначала выберите заявку в списке.");
            return Optional.empty();
        }
        return Optional.of(shownRequests.get(row));
    }

    private void addRequest() {
        new RequestEditForm(this, context, null);
    }

    private void openRequest() {
        getSelectedRequest().ifPresent(request -> new RequestDetailsForm(this, context, request));
    }

    private void editRequest() {
        Optional<RepairRequest> selected = getSelectedRequest();
        if (selected.isEmpty()) {
            return;
        }
        RepairRequest request = selected.get();
        if (context.currentUserHasRole(User.ROLE_CLIENT) && request.isCompleted()) {
            Messages.showWarning(this, "Заявка уже выполнена, изменять её нельзя.");
            return;
        }
        new RequestEditForm(this, context, request);
    }

    private void deleteRequest() {
        Optional<RepairRequest> selected = getSelectedRequest();
        if (selected.isEmpty()) {
            return;
        }
        RepairRequest request = selected.get();
        boolean confirmed = Messages.confirm(this,
                "Удалить заявку №" + request.getId() + " вместе с комментариями?\nДействие нельзя отменить.",
                "Подтверждение удаления");
        if (confirmed) {
            store.deleteRequest(request);
            refresh();
            Messages.showInfo(this, "Заявка №" + request.getId() + " удалена.");
        }
    }

    private void logout() {
        context.setCurrentUser(null);
        new LoginForm(context).setVisible(true);
        dispose();
    }
}
