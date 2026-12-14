package bytservice.backend;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RepairRequest {
    public static final String STATUS_NEW = "Новая заявка";
    public static final String STATUS_IN_PROGRESS = "В процессе ремонта";
    public static final String STATUS_WAITING_PARTS = "Ожидание запчастей";
    public static final String STATUS_READY = "Готова к выдаче";
    public static final int NO_MASTER = 0;
    public static final int DEFAULT_REPAIR_DAYS = 14;

    private final int id;
    private final LocalDate startDate;
    private String techType;
    private String techModel;
    private String problemDescription;
    private String status;
    private LocalDate completionDate;
    private String repairParts;
    private int masterId;
    private final int clientId;
    private LocalDate plannedDate;
    private final List<Integer> extraMasterIds = new ArrayList<>();

    public RepairRequest(int id, LocalDate startDate, String techType, String techModel,
                         String problemDescription, String status, LocalDate completionDate,
                         String repairParts, int masterId, int clientId) {
        this.id = id;
        this.startDate = startDate;
        this.techType = techType;
        this.techModel = techModel;
        this.problemDescription = problemDescription;
        this.status = status;
        this.completionDate = completionDate;
        this.repairParts = repairParts;
        this.masterId = masterId;
        this.clientId = clientId;
        this.plannedDate = startDate.plusDays(DEFAULT_REPAIR_DAYS);
    }

    public int getId() {
        return id;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public String getTechType() {
        return techType;
    }

    public void setTechType(String techType) {
        this.techType = techType;
    }

    public String getTechModel() {
        return techModel;
    }

    public void setTechModel(String techModel) {
        this.techModel = techModel;
    }

    public String getProblemDescription() {
        return problemDescription;
    }

    public void setProblemDescription(String problemDescription) {
        this.problemDescription = problemDescription;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getCompletionDate() {
        return completionDate;
    }

    public void setCompletionDate(LocalDate completionDate) {
        this.completionDate = completionDate;
    }

    public String getRepairParts() {
        return repairParts;
    }

    public void setRepairParts(String repairParts) {
        this.repairParts = repairParts;
    }

    public int getMasterId() {
        return masterId;
    }

    public void setMasterId(int masterId) {
        this.masterId = masterId;
    }

    public int getClientId() {
        return clientId;
    }

    public LocalDate getPlannedDate() {
        return plannedDate;
    }

    public void setPlannedDate(LocalDate plannedDate) {
        this.plannedDate = plannedDate;
    }

    public List<Integer> getExtraMasterIds() {
        return extraMasterIds;
    }

    public boolean isCompleted() {
        return STATUS_READY.equals(status);
    }

    public boolean isOverdue(LocalDate today) {
        return !isCompleted() && today.isAfter(plannedDate);
    }

    public boolean isHandledBy(int userId) {
        return masterId == userId || extraMasterIds.contains(userId);
    }
}
