package bytservice.backend;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class User {
    public static final String ROLE_MANAGER = "Менеджер";
    public static final String ROLE_MASTER = "Мастер";
    public static final String ROLE_OPERATOR = "Оператор";
    public static final String ROLE_CLIENT = "Заказчик";
    public static final String ROLE_QUALITY = "Менеджер по качеству";

    private final int id;
    private final String fullName;
    private final String phone;
    private final String login;
    private final String passwordHash;
    private final String role;

    /** Новый пользователь: пароль передаётся открытым текстом и сразу превращается в хэш SHA-256. */
    public User(int id, String fullName, String phone, String login, String password, String role) {
        this(id, fullName, phone, login, role, hash(password), true);
    }

    private User(int id, String fullName, String phone, String login, String role, String passwordHash, boolean hashed) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.login = login;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    /** Пользователь, прочитанный из базы: там пароль уже хранится в виде хэша (столбец password_hash). */
    public static User fromDatabase(int id, String fullName, String phone, String login, String passwordHash, String role) {
        return new User(id, fullName, phone, login, role, passwordHash, true);
    }

    /** SHA-256 в шестнадцатеричном виде - то же самое, что SHA2(пароль, 256) в MySQL. */
    public static String hash(String password) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte value : bytes) {
                hex.append(String.format("%02x", value));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 недоступен", exception);
        }
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public int getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getLogin() {
        return login;
    }

    public String getRole() {
        return role;
    }

    public boolean checkPassword(String candidate) {
        return passwordHash.equalsIgnoreCase(hash(candidate));
    }

    public boolean isRole(String expectedRole) {
        return role.equals(expectedRole);
    }

    @Override
    public String toString() {
        return fullName;
    }
}
