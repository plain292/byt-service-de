package bytservice.backend;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Работа с базой byt_service в MySQL через JDBC. Каждая операция выполняется в своей транзакции. */
public class MySqlRepository implements Repository {
    private final DbConfig config;

    public MySqlRepository(DbConfig config) {
        this.config = config;
    }

    /** Проверяет, что база доступна. Вызывается один раз при запуске, чтобы сразу показать понятную ошибку. */
    public void checkConnection() {
        try (Connection connection = open()) {
            if (!connection.isValid(3)) {
                throw new DataAccessException("MySQL не отвечает: " + config.describe());
            }
        } catch (SQLException exception) {
            throw wrap("Не удалось подключиться к MySQL (" + config.describe() + ")", exception);
        }
    }

    private Connection open() throws SQLException {
        return DriverManager.getConnection(config.jdbcUrl(), config.getUser(), config.getPassword());
    }

    private static DataAccessException wrap(String action, SQLException exception) {
        String text = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
        return new DataAccessException(action + ": " + text, exception);
    }

    // ---------- чтение ----------

    @Override
    public List<User> loadUsers() {
        String sql = "SELECT u.id, u.full_name, u.phone, u.login, u.password_hash, r.name AS role_name "
                + "FROM users u JOIN user_roles r ON r.id = u.user_role_id ORDER BY u.id";
        List<User> result = new ArrayList<>();
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                result.add(User.fromDatabase(rows.getInt("id"), rows.getString("full_name"), rows.getString("phone"),
                        rows.getString("login"), rows.getString("password_hash"), rows.getString("role_name")));
            }
        } catch (SQLException exception) {
            throw wrap("Не удалось прочитать пользователей", exception);
        }
        return result;
    }

    @Override
    public List<RepairRequest> loadRequests() {
        String sql = "SELECT r.id, r.start_date, t.name AS type_name, m.name AS model_name, "
                + "r.problem_description, s.name AS status_name, r.completion_date, r.planned_date, "
                + "r.master_id, r.client_id, "
                + "(SELECT GROUP_CONCAT(p.part_name ORDER BY p.id SEPARATOR ', ') "
                + "   FROM request_parts p WHERE p.request_id = r.id) AS parts "
                + "FROM requests r "
                + "JOIN home_tech_models m ON m.id = r.home_tech_model_id "
                + "JOIN home_tech_types t ON t.id = m.home_tech_type_id "
                + "JOIN request_statuses s ON s.id = r.request_status_id "
                + "ORDER BY r.id";
        List<RepairRequest> result = new ArrayList<>();
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                int masterId = rows.getInt("master_id");
                if (rows.wasNull()) {
                    masterId = RepairRequest.NO_MASTER;
                }
                String parts = rows.getString("parts");
                RepairRequest request = new RepairRequest(rows.getInt("id"),
                        rows.getObject("start_date", LocalDate.class), rows.getString("type_name"),
                        rows.getString("model_name"), rows.getString("problem_description"),
                        rows.getString("status_name"), rows.getObject("completion_date", LocalDate.class),
                        parts == null ? "" : parts, masterId, rows.getInt("client_id"));
                LocalDate planned = rows.getObject("planned_date", LocalDate.class);
                if (planned != null) {
                    request.setPlannedDate(planned);
                }
                result.add(request);
            }
        } catch (SQLException exception) {
            throw wrap("Не удалось прочитать заявки", exception);
        }
        loadExtraMasters(result);
        return result;
    }

    private void loadExtraMasters(List<RepairRequest> requests) {
        String sql = "SELECT request_id, master_id FROM request_masters ORDER BY id";
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                int requestId = rows.getInt("request_id");
                for (RepairRequest request : requests) {
                    if (request.getId() == requestId) {
                        request.getExtraMasterIds().add(rows.getInt("master_id"));
                    }
                }
            }
        } catch (SQLException exception) {
            throw wrap("Не удалось прочитать привлечённых мастеров", exception);
        }
    }

    @Override
    public List<Comment> loadComments() {
        String sql = "SELECT id, message, master_id, request_id FROM comments ORDER BY id";
        List<Comment> result = new ArrayList<>();
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                result.add(new Comment(rows.getInt("id"), rows.getString("message"),
                        rows.getInt("master_id"), rows.getInt("request_id")));
            }
        } catch (SQLException exception) {
            throw wrap("Не удалось прочитать комментарии", exception);
        }
        return result;
    }

    @Override
    public List<String> loadTechTypes() {
        List<String> result = new ArrayList<>();
        try (Connection connection = open();
             PreparedStatement statement = connection.prepareStatement("SELECT name FROM home_tech_types ORDER BY id");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                result.add(rows.getString("name"));
            }
        } catch (SQLException exception) {
            throw wrap("Не удалось прочитать виды техники", exception);
        }
        return result;
    }

    // ---------- запись ----------

    @Override
    public void insertUser(User user) {
        String sql = "INSERT INTO users (id, full_name, phone, login, password_hash, user_role_id) "
                + "VALUES (?, ?, ?, ?, ?, (SELECT id FROM user_roles WHERE name = ?))";
        inTransaction("Не удалось сохранить пользователя", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, user.getId());
                statement.setString(2, user.getFullName());
                statement.setString(3, user.getPhone());
                statement.setString(4, user.getLogin());
                statement.setString(5, user.getPasswordHash());
                statement.setString(6, user.getRole());
                statement.executeUpdate();
            }
        });
    }

    @Override
    public void insertRequest(RepairRequest request) {
        String sql = "INSERT INTO requests (id, start_date, home_tech_model_id, problem_description, "
                + "request_status_id, completion_date, planned_date, master_id, client_id) "
                + "VALUES (?, ?, ?, ?, (SELECT id FROM request_statuses WHERE name = ?), ?, ?, ?, ?)";
        inTransaction("Не удалось сохранить заявку", connection -> {
            int modelId = ensureModel(connection, request.getTechType(), request.getTechModel());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, request.getId());
                statement.setObject(2, request.getStartDate());
                statement.setInt(3, modelId);
                statement.setString(4, request.getProblemDescription());
                statement.setString(5, request.getStatus());
                setDate(statement, 6, request.getCompletionDate());
                statement.setObject(7, request.getPlannedDate());
                setMaster(statement, 8, request.getMasterId());
                statement.setInt(9, request.getClientId());
                statement.executeUpdate();
            }
            replaceParts(connection, request);
        });
    }

    @Override
    public void updateRequest(RepairRequest request) {
        String sql = "UPDATE requests SET home_tech_model_id = ?, problem_description = ?, "
                + "request_status_id = (SELECT id FROM request_statuses WHERE name = ?), "
                + "completion_date = ?, planned_date = ?, master_id = ? WHERE id = ?";
        inTransaction("Не удалось обновить заявку", connection -> {
            int modelId = ensureModel(connection, request.getTechType(), request.getTechModel());
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, modelId);
                statement.setString(2, request.getProblemDescription());
                statement.setString(3, request.getStatus());
                setDate(statement, 4, request.getCompletionDate());
                statement.setObject(5, request.getPlannedDate());
                setMaster(statement, 6, request.getMasterId());
                statement.setInt(7, request.getId());
                statement.executeUpdate();
            }
            replaceParts(connection, request);
        });
    }

    @Override
    public void deleteRequest(int requestId) {
        inTransaction("Не удалось удалить заявку", connection -> {
            try (PreparedStatement statement = connection.prepareStatement("DELETE FROM requests WHERE id = ?")) {
                statement.setInt(1, requestId);
                statement.executeUpdate();
            }
        });
    }

    @Override
    public void insertComment(Comment comment) {
        String sql = "INSERT INTO comments (id, message, master_id, request_id) VALUES (?, ?, ?, ?)";
        inTransaction("Не удалось сохранить комментарий", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, comment.getId());
                statement.setString(2, comment.getMessage());
                statement.setInt(3, comment.getMasterId());
                statement.setInt(4, comment.getRequestId());
                statement.executeUpdate();
            }
        });
    }

    @Override
    public void attractMaster(int requestId, int masterId, int managerId) {
        inTransaction("Не удалось привлечь мастера", connection -> {
            try (CallableStatement statement = connection.prepareCall("{CALL sp_attract_master(?, ?, ?)}")) {
                statement.setInt(1, requestId);
                statement.setInt(2, masterId);
                statement.setInt(3, managerId);
                statement.execute();
            }
        });
    }

    @Override
    public void extendDeadline(int requestId, LocalDate newDate, int managerId) {
        inTransaction("Не удалось продлить срок", connection -> {
            try (CallableStatement statement = connection.prepareCall("{CALL sp_extend_deadline(?, ?, ?, ?)}")) {
                statement.setInt(1, requestId);
                statement.setObject(2, newDate);
                statement.setInt(3, 1);
                statement.setInt(4, managerId);
                statement.execute();
            }
        });
    }

    // ---------- вспомогательное ----------

    private interface Work {
        void run(Connection connection) throws SQLException;
    }

    private void inTransaction(String action, Work work) {
        try (Connection connection = open()) {
            connection.setAutoCommit(false);
            try {
                work.run(connection);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        } catch (SQLException exception) {
            throw wrap(action, exception);
        }
    }

    /** Возвращает id модели; если вида или модели ещё нет в справочниках - добавляет их. */
    private int ensureModel(Connection connection, String typeName, String modelName) throws SQLException {
        Integer modelId = findId(connection, "SELECT id FROM home_tech_models WHERE name = ?", modelName);
        if (modelId != null) {
            return modelId;
        }
        Integer typeId = findId(connection, "SELECT id FROM home_tech_types WHERE name = ?", typeName);
        if (typeId == null) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO home_tech_types (name) VALUES (?)")) {
                statement.setString(1, typeName);
                statement.executeUpdate();
            }
            typeId = findId(connection, "SELECT id FROM home_tech_types WHERE name = ?", typeName);
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO home_tech_models (name, home_tech_type_id) VALUES (?, ?)")) {
            statement.setString(1, modelName);
            statement.setInt(2, typeId);
            statement.executeUpdate();
        }
        return findId(connection, "SELECT id FROM home_tech_models WHERE name = ?", modelName);
    }

    private Integer findId(Connection connection, String sql, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? rows.getInt(1) : null;
            }
        }
    }

    /** Запчасти заявки хранятся в таблице request_parts: старые строки заменяются текущим текстом. */
    private void replaceParts(Connection connection, RepairRequest request) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("DELETE FROM request_parts WHERE request_id = ?")) {
            statement.setInt(1, request.getId());
            statement.executeUpdate();
        }
        String parts = request.getRepairParts();
        if (parts == null || parts.isBlank()) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO request_parts (request_id, part_name) VALUES (?, ?)")) {
            statement.setInt(1, request.getId());
            statement.setString(2, parts.trim());
            statement.executeUpdate();
        }
    }

    private static void setDate(PreparedStatement statement, int index, LocalDate date) throws SQLException {
        if (date == null) {
            statement.setNull(index, Types.DATE);
        } else {
            statement.setObject(index, date);
        }
    }

    private static void setMaster(PreparedStatement statement, int index, int masterId) throws SQLException {
        if (masterId == RepairRequest.NO_MASTER) {
            statement.setNull(index, Types.INTEGER);
        } else {
            statement.setInt(index, masterId);
        }
    }
}
