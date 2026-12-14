package bytservice.backend;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Параметры подключения к MySQL. Берутся из переменных окружения, а если их нет - из файла .env
 * (того же, который читает Docker Compose). Имена переменных как в инструкции:
 * DB_HOST, DB_PORT, MYSQL_DATABASE, MYSQL_USER, MYSQL_PASSWORD.
 */
public class DbConfig {
    private final String host;
    private final int port;
    private final String database;
    private final String user;
    private final String password;

    public DbConfig(String host, int port, String database, String user, String password) {
        this.host = host;
        this.port = port;
        this.database = database;
        this.user = user;
        this.password = password;
    }

    public static DbConfig load() {
        Map<String, String> values = new HashMap<>();
        Path envFile = findEnvFile();
        if (envFile != null) {
            values.putAll(parseEnvFile(envFile));
        }
        values.putAll(System.getenv());
        String host = values.getOrDefault("DB_HOST", "127.0.0.1");
        int port = parsePort(values.getOrDefault("DB_PORT", "3307"));
        String database = values.getOrDefault("MYSQL_DATABASE", "byt_service");
        String user = values.get("MYSQL_USER");
        String password = values.get("MYSQL_PASSWORD");
        if (user == null || password == null) {
            throw new DataAccessException("Не заданы MYSQL_USER и MYSQL_PASSWORD. "
                    + "Скопируйте файл .env.example в .env (см. README.md, шаг 2).");
        }
        return new DbConfig(host, port, database, user, password);
    }

    private static Path findEnvFile() {
        Path dir = Path.of("").toAbsolutePath();
        for (int level = 0; level < 4 && dir != null; level++) {
            Path candidate = dir.resolve(".env");
            if (Files.isRegularFile(candidate)) {
                return candidate;
            }
            dir = dir.getParent();
        }
        return null;
    }

    static Map<String, String> parseEnvFile(Path file) {
        Map<String, String> values = new HashMap<>();
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (String raw : lines) {
                String line = raw.trim();
                int eq = line.indexOf('=');
                if (line.isEmpty() || line.startsWith("#") || eq <= 0) {
                    continue;
                }
                values.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
            }
        } catch (IOException exception) {
            throw new DataAccessException("Не удалось прочитать файл " + file + ": " + exception.getMessage(), exception);
        }
        return values;
    }

    private static int parsePort(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException exception) {
            throw new DataAccessException("DB_PORT должен быть числом, а не «" + text + "».");
        }
    }

    public String jdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&connectTimeout=5000";
    }

    public String getUser() {
        return user;
    }

    public String getPassword() {
        return password;
    }

    public String describe() {
        return host + ":" + port + "/" + database;
    }
}
