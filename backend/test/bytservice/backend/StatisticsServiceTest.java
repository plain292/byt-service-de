package bytservice.backend;

import bytservice.frontend.QrForm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import org.junit.Test;

public class StatisticsServiceTest {

    private static RepairRequest createRequest(int id, String start, String status, String end, String fault) {
        LocalDate completion = end == null ? null : LocalDate.parse(end);
        return new RepairRequest(id, LocalDate.parse(start), "Фен", "Модель", fault, status, completion, "", 0, 7);
    }

    @Test
    public void countCompletedOnImportedData() throws IOException {
        DataStore store = DataStore.loadFromResources();
        assertEquals(3, StatisticsService.countCompleted(store.getRequests()));
    }

    @Test
    public void countCompletedOnEmptyList() {
        assertEquals(0, StatisticsService.countCompleted(new ArrayList<>()));
    }

    @Test
    public void averageRepairDaysOnImportedData() throws IOException {
        DataStore store = DataStore.loadFromResources();
        OptionalDouble average = StatisticsService.averageRepairDays(store.getRequests());
        assertTrue(average.isPresent());
        assertEquals(68.0, average.getAsDouble(), 0.001);
    }

    @Test
    public void averageRepairDaysWithoutCompletedRequests() {
        List<RepairRequest> requests = List.of(createRequest(1, "2023-01-01", RepairRequest.STATUS_NEW, null, "a"));
        assertFalse(StatisticsService.averageRepairDays(requests).isPresent());
    }

    @Test
    public void averageRepairDaysSimpleCase() {
        List<RepairRequest> requests = List.of(
                createRequest(1, "2023-01-01", RepairRequest.STATUS_READY, "2023-01-03", "a"),
                createRequest(2, "2023-01-01", RepairRequest.STATUS_READY, "2023-01-05", "b"));
        assertEquals(3.0, StatisticsService.averageRepairDays(requests).getAsDouble(), 0.001);
    }

    @Test
    public void countByFaultGroupsSameDescriptions() throws IOException {
        DataStore store = DataStore.loadFromResources();
        Map<String, Integer> result = StatisticsService.countByFault(store.getRequests());
        assertEquals(Integer.valueOf(3), result.get("Перестал работать"));
        assertEquals(Integer.valueOf(1), result.get("Гудит, но не замораживает"));
    }
}
