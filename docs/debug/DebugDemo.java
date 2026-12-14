import bytservice.*;
import java.util.OptionalDouble;

public class DebugDemo {
    public static void main(String[] args) throws Exception {
        DataStore store = DataStore.loadFromResources();
        int completed = StatisticsService.countCompleted(store.getRequests());
        OptionalDouble average = StatisticsService.averageRepairDays(store.getRequests());
        System.out.println("completed=" + completed + ", average=" + average.getAsDouble());
    }
}
