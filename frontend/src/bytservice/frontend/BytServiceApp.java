package bytservice.frontend;

import bytservice.backend.AppContext;
import bytservice.backend.DataAccessException;
import bytservice.backend.DataStore;
import bytservice.backend.DbConfig;

import javax.swing.SwingUtilities;

/** Точка входа: подключается к MySQL и открывает окно входа. */
public class BytServiceApp {

    public static void main(String[] args) {
        Style.apply();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> SwingUtilities.invokeLater(() -> {
            String text = error instanceof DataAccessException
                    ? "Изменение не сохранено в базе данных.\n" + error.getMessage()
                    : "Непредвиденная ошибка: " + error;
            Messages.showError(null, text);
        }));
        SwingUtilities.invokeLater(BytServiceApp::start);
    }

    private static void start() {
        try {
            AppContext context = new AppContext(DataStore.connect(DbConfig.load()));
            new LoginForm(context).setVisible(true);
        } catch (DataAccessException exception) {
            Messages.showError(null, exception.getMessage()
                    + "\n\nПроверьте, что контейнер с базой запущен (docker compose up -d) и файл .env заполнен."
                    + "\nПодробнее - в README.md.");
            System.exit(1);
        } catch (RuntimeException exception) {
            Messages.showError(null, "Не удалось запустить приложение: " + exception);
            System.exit(1);
        }
    }
}
