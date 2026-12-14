package bytservice.backend;

import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;

/** Расчёт статистики работы отдела обслуживания (п. 2.5 ТЗ). */
public class StatisticsService {

    public static int countCompleted(List<RepairRequest> requests) {
        int counter = 0;
        for (RepairRequest request : requests) {
            if (request.isCompleted()) {
                counter++;
            }
        }
        return counter;
    }

    /** Среднее число дней от даты добавления до даты завершения; пусто, если завершённых заявок с датой нет. */
    public static OptionalDouble averageRepairDays(List<RepairRequest> requests) {
        long totalDays = 0;
        int counter = 0;
        for (RepairRequest request : requests) {
            if (request.getCompletionDate() == null) {
                continue;
            }
            totalDays += ChronoUnit.DAYS.between(request.getStartDate(), request.getCompletionDate());
            counter++;
        }
        if (counter == 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of((double) totalDays / counter);
    }

    public static Map<String, Integer> countByFault(List<RepairRequest> requests) {
        return countBy(requests, RepairRequest::getProblemDescription);
    }

    public static Map<String, Integer> countByTechType(List<RepairRequest> requests) {
        return countBy(requests, RepairRequest::getTechType);
    }

    private static Map<String, Integer> countBy(List<RepairRequest> requests, Function<RepairRequest, String> keyGetter) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (RepairRequest request : requests) {
            result.merge(keyGetter.apply(request), 1, Integer::sum);
        }
        return result;
    }
}
