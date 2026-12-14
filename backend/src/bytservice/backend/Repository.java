package bytservice.backend;

import java.time.LocalDate;
import java.util.List;

/** Всё, что программа умеет делать с постоянным хранилищем (базой данных). */
public interface Repository {
    List<User> loadUsers();

    List<RepairRequest> loadRequests();

    List<Comment> loadComments();

    List<String> loadTechTypes();

    void insertUser(User user);

    void insertRequest(RepairRequest request);

    void updateRequest(RepairRequest request);

    void deleteRequest(int requestId);

    void insertComment(Comment comment);

    /** Привлечение дополнительного мастера (процедура sp_attract_master). */
    void attractMaster(int requestId, int masterId, int managerId);

    /** Продление срока с согласия клиента (процедура sp_extend_deadline). */
    void extendDeadline(int requestId, LocalDate newDate, int managerId);
}
