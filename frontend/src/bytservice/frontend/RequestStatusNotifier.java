package bytservice.frontend;

import bytservice.backend.*;

import java.awt.Component;
import java.time.LocalDate;

/** Уведомления о смене статуса заявки (п. 2.3 и 2.4 ТЗ). */
public class RequestStatusNotifier {

    public static void applyCompletionDate(RepairRequest request) {
        if (request.isCompleted() && request.getCompletionDate() == null) {
            request.setCompletionDate(LocalDate.now());
        }
        if (!request.isCompleted()) {
            request.setCompletionDate(null);
        }
    }

    public static void notifyIfChanged(Component parent, RepairRequest request, String oldStatus) {
        if (oldStatus.equals(request.getStatus())) {
            return;
        }
        String text = "Статус заявки №" + request.getId() + " изменён:\n" + oldStatus + " → " + request.getStatus();
        if (request.isCompleted()) {
            text += "\nРемонт завершён, технику можно выдавать клиенту.";
        }
        Messages.showInfo(parent, text);
    }
}
