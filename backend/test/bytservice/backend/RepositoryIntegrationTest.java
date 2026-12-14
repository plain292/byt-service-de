package bytservice.backend;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/** Проверяет, что хранилище данных действительно передаёт каждое изменение в базу (через интерфейс Repository). */
public class RepositoryIntegrationTest {

    /** Вместо MySQL - журнал вызовов. */
    private static class RecordingRepository implements Repository {
        final List<String> calls = new ArrayList<>();
        final List<User> users = new ArrayList<>();
        final List<RepairRequest> requests = new ArrayList<>();

        @Override public List<User> loadUsers() { return users; }
        @Override public List<RepairRequest> loadRequests() { return requests; }
        @Override public List<Comment> loadComments() { return new ArrayList<>(); }
        @Override public List<String> loadTechTypes() { return List.of("Фен"); }
        @Override public void insertUser(User user) { calls.add("insertUser " + user.getLogin()); }
        @Override public void insertRequest(RepairRequest request) { calls.add("insertRequest " + request.getId()); }
        @Override public void updateRequest(RepairRequest request) { calls.add("updateRequest " + request.getId()); }
        @Override public void deleteRequest(int requestId) { calls.add("deleteRequest " + requestId); }
        @Override public void insertComment(Comment comment) { calls.add("insertComment " + comment.getRequestId()); }
        @Override public void attractMaster(int requestId, int masterId, int managerId) {
            calls.add("attractMaster " + requestId + " " + masterId + " " + managerId);
        }
        @Override public void extendDeadline(int requestId, LocalDate newDate, int managerId) {
            calls.add("extendDeadline " + requestId + " " + newDate + " " + managerId);
        }
    }

    private RecordingRepository repository = new RecordingRepository();

    private DataStore storeWithRequest(int masterId) {
        repository.users.add(User.fromDatabase(1, "Иванов И. И.", "89990000001", "ivan",
                User.hash("secret"), User.ROLE_MANAGER));
        repository.requests.add(new RepairRequest(1, LocalDate.of(2023, 6, 6), "Фен", "Ладомир ТА112",
                "Не работает", RepairRequest.STATUS_IN_PROGRESS, null, "", masterId, 7));
        return DataStore.fromRepository(repository);
    }

    @Test
    public void dataIsLoadedFromRepository() {
        DataStore store = storeWithRequest(2);
        assertEquals(1, store.getUsers().size());
        assertEquals(1, store.getRequests().size());
        assertEquals(List.of("Фен"), store.getTechTypes());
    }

    @Test
    public void passwordFromDatabaseIsCheckedByHash() {
        DataStore store = storeWithRequest(2);
        assertTrue(store.authenticate("ivan", "secret").isPresent());
        assertFalse(store.authenticate("ivan", "wrong").isPresent());
    }

    @Test
    public void hashMatchesMySqlSha2() {
        // SHA2('root', 256) в MySQL
        assertEquals("4813494d137e1631bba301d5acab6e7bb7aa74ce1185d456565ef51d737677b2", User.hash("root"));
    }

    @Test
    public void everyChangeGoesToDatabase() {
        DataStore store = storeWithRequest(2);
        RepairRequest request = store.getRequests().get(0);

        store.addComment("Деталь заказана", 2, 1);
        request.setStatus(RepairRequest.STATUS_WAITING_PARTS);
        store.saveRequest(request);
        store.addRequest(new RepairRequest(2, LocalDate.now(), "Фен", "Ладомир ТА113", "Шумит",
                RepairRequest.STATUS_NEW, null, "", RepairRequest.NO_MASTER, 7));
        store.addUser(new User(store.nextUserId(), "Новый Пользователь", "89990000002", "newbie", "pass", User.ROLE_CLIENT));
        store.deleteRequest(request);

        assertEquals(List.of("insertComment 1", "updateRequest 1", "insertRequest 2", "insertUser newbie",
                "deleteRequest 1"), repository.calls);
    }

    @Test
    public void firstAttractedMasterBecomesExecutor() {
        DataStore store = storeWithRequest(RepairRequest.NO_MASTER);
        RepairRequest request = store.getRequests().get(0);
        User master = new User(5, "Мастер", "89990000005", "m5", "p", User.ROLE_MASTER);

        store.attractMaster(request, master, 11);

        assertEquals(5, request.getMasterId());
        assertEquals(List.of("updateRequest 1"), repository.calls);
    }

    @Test
    public void nextAttractedMasterIsExtra() {
        DataStore store = storeWithRequest(2);
        RepairRequest request = store.getRequests().get(0);
        User master = new User(5, "Мастер", "89990000005", "m5", "p", User.ROLE_MASTER);

        store.attractMaster(request, master, 11);

        assertEquals(2, request.getMasterId());
        assertEquals(List.of(5), request.getExtraMasterIds());
        assertEquals(List.of("attractMaster 1 5 11"), repository.calls);
    }

    @Test
    public void extendedDeadlineIsStoredAndApplied() {
        DataStore store = storeWithRequest(2);
        RepairRequest request = store.getRequests().get(0);

        store.extendDeadline(request, LocalDate.of(2023, 7, 10), 11);

        assertEquals(LocalDate.of(2023, 7, 10), request.getPlannedDate());
        assertEquals(List.of("extendDeadline 1 2023-07-10 11"), repository.calls);
    }

    @Test
    public void envFileIsParsed() throws Exception {
        Path file = Files.createTempFile("env", ".txt");
        Files.writeString(file, "# comment\nMYSQL_USER=app\nMYSQL_PASSWORD=p=w\n\nDB_PORT=3307\n");
        Map<String, String> values = DbConfig.parseEnvFile(file);
        assertEquals("app", values.get("MYSQL_USER"));
        assertEquals("p=w", values.get("MYSQL_PASSWORD"));
        assertEquals("3307", values.get("DB_PORT"));
        assertEquals(3, values.size());
    }
}
