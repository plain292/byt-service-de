package bytservice.backend;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Хранилище данных в динамических списках.
 * В рабочем режиме (connect) данные читаются из MySQL, а каждое изменение сразу записывается обратно в базу.
 * В режиме loadFromResources (CSV-файлы) базы нет - он нужен только для автоматических тестов.
 */
public class DataStore {
    private static final String SEPARATOR = ";";
    private static final String NULL_VALUE = "null";

    private final List<User> users = new ArrayList<>();
    private final List<RepairRequest> requests = new ArrayList<>();
    private final List<Comment> comments = new ArrayList<>();
    private final List<String> techTypes = new ArrayList<>();
    private Repository repository;

    /** Рабочий режим: подключиться к MySQL и загрузить из неё все данные. */
    public static DataStore connect(DbConfig config) {
        MySqlRepository mysql = new MySqlRepository(config);
        mysql.checkConnection();
        return fromRepository(mysql);
    }

    public static DataStore fromRepository(Repository repository) {
        DataStore store = new DataStore();
        store.repository = repository;
        store.users.addAll(repository.loadUsers());
        store.requests.addAll(repository.loadRequests());
        store.comments.addAll(repository.loadComments());
        store.techTypes.addAll(repository.loadTechTypes());
        return store;
    }

    /** Режим для тестов: данные из CSV-файлов, без базы данных. */
    public static DataStore loadFromResources() throws IOException {
        DataStore store = new DataStore();
        store.loadUsers(readLines("/data/users.csv"));
        store.loadRequests(readLines("/data/requests.csv"));
        store.loadComments(readLines("/data/comments.csv"));
        return store;
    }

    private static List<String> readLines(String resourceName) throws IOException {
        InputStream stream = DataStore.class.getResourceAsStream(resourceName);
        if (stream == null) {
            throw new IOException("Не найден файл данных: " + resourceName);
        }
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
        }
        return lines;
    }

    private static String[] splitLine(String line) {
        return line.split(SEPARATOR, -1);
    }

    public void loadUsers(List<String> lines) {
        for (String line : lines.subList(1, lines.size())) {
            String[] f = splitLine(line);
            users.add(new User(Integer.parseInt(f[0]), f[1], f[2], f[3], f[4], f[5]));
        }
    }

    public void loadRequests(List<String> lines) {
        for (String line : lines.subList(1, lines.size())) {
            String[] f = splitLine(line);
            LocalDate completion = f[6].equals(NULL_VALUE) ? null : LocalDate.parse(f[6]);
            int masterId = f[8].equals(NULL_VALUE) ? RepairRequest.NO_MASTER : Integer.parseInt(f[8]);
            requests.add(new RepairRequest(Integer.parseInt(f[0]), LocalDate.parse(f[1]), f[2], f[3], f[4],
                    f[5], completion, f[7], masterId, Integer.parseInt(f[9])));
            if (!techTypes.contains(f[2])) {
                techTypes.add(f[2]);
            }
        }
    }

    public void loadComments(List<String> lines) {
        for (String line : lines.subList(1, lines.size())) {
            String[] f = splitLine(line);
            comments.add(new Comment(Integer.parseInt(f[0]), f[1], Integer.parseInt(f[2]), Integer.parseInt(f[3])));
        }
    }

    public List<User> getUsers() {
        return users;
    }

    public List<RepairRequest> getRequests() {
        return requests;
    }

    public List<Comment> getComments() {
        return comments;
    }

    public List<String> getTechTypes() {
        return techTypes;
    }

    public List<String> getStatuses() {
        return Arrays.asList(RepairRequest.STATUS_NEW, RepairRequest.STATUS_IN_PROGRESS,
                RepairRequest.STATUS_WAITING_PARTS, RepairRequest.STATUS_READY);
    }

    public Optional<User> authenticate(String login, String password) {
        return users.stream()
                .filter(user -> user.getLogin().equals(login) && user.checkPassword(password))
                .findFirst();
    }

    public Optional<User> findUser(int id) {
        return users.stream().filter(user -> user.getId() == id).findFirst();
    }

    public String getUserName(int id) {
        return findUser(id).map(User::getFullName).orElse("—");
    }

    public List<User> getUsersByRole(String role) {
        return users.stream().filter(user -> user.isRole(role)).toList();
    }

    public Optional<RepairRequest> findRequest(int id) {
        return requests.stream().filter(request -> request.getId() == id).findFirst();
    }

    public int nextRequestId() {
        return requests.stream().mapToInt(RepairRequest::getId).max().orElse(0) + 1;
    }

    public int nextCommentId() {
        return comments.stream().mapToInt(Comment::getId).max().orElse(0) + 1;
    }

    public int nextUserId() {
        return users.stream().mapToInt(User::getId).max().orElse(0) + 1;
    }

    public List<Comment> getCommentsOfRequest(int requestId) {
        return comments.stream().filter(comment -> comment.getRequestId() == requestId).toList();
    }

    public void addRequest(RepairRequest request) {
        if (repository != null) {
            repository.insertRequest(request);
        }
        requests.add(request);
        if (!techTypes.contains(request.getTechType())) {
            techTypes.add(request.getTechType());
        }
    }

    /** Записывает в базу изменения, уже внесённые в заявку (статус, описание, мастер, запчасти, даты). */
    public void saveRequest(RepairRequest request) {
        if (repository != null) {
            repository.updateRequest(request);
        }
        if (!techTypes.contains(request.getTechType())) {
            techTypes.add(request.getTechType());
        }
    }

    public void deleteRequest(RepairRequest request) {
        if (repository != null) {
            repository.deleteRequest(request.getId());
        }
        requests.remove(request);
        comments.removeIf(comment -> comment.getRequestId() == request.getId());
    }

    public void addComment(String message, int masterId, int requestId) {
        Comment comment = new Comment(nextCommentId(), message, masterId, requestId);
        if (repository != null) {
            repository.insertComment(comment);
        }
        comments.add(comment);
    }

    public void addUser(User user) {
        if (repository != null) {
            repository.insertUser(user);
        }
        users.add(user);
    }

    /** Привлечение мастера менеджером по качеству (модуль 3). Первый мастер становится исполнителем, остальные - дополнительными. */
    public void attractMaster(RepairRequest request, User master, int managerId) {
        if (request.getMasterId() == RepairRequest.NO_MASTER) {
            request.setMasterId(master.getId());
            saveRequest(request);
        } else {
            if (repository != null) {
                repository.attractMaster(request.getId(), master.getId(), managerId);
            }
            request.getExtraMasterIds().add(master.getId());
        }
    }

    /** Продление срока с согласия клиента (модуль 3). */
    public void extendDeadline(RepairRequest request, LocalDate newDate, int managerId) {
        if (repository != null) {
            repository.extendDeadline(request.getId(), newDate, managerId);
        }
        request.setPlannedDate(newDate);
    }

    public boolean isLoginTaken(String login) {
        return users.stream().anyMatch(user -> user.getLogin().equalsIgnoreCase(login));
    }
}
