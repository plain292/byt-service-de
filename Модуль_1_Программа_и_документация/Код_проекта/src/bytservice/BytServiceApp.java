package bytservice;

import java.io.IOException;
import javax.swing.SwingUtilities;

public class BytServiceApp {

    public static void main(String[] args) {
        Style.apply();
        SwingUtilities.invokeLater(BytServiceApp::start);
    }

    private static void start() {
        try {
            AppContext context = new AppContext(DataStore.loadFromResources());
            new LoginForm(context).setVisible(true);
        } catch (IOException | RuntimeException exception) {
            Messages.showError(null, "Не удалось загрузить данные приложения: " + exception.getMessage());
            System.exit(1);
        }
    }
}
