package bytservice;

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
    private final String password;
    private final String role;

    public User(int id, String fullName, String phone, String login, String password, String role) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.login = login;
        this.password = password;
        this.role = role;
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
        return password.equals(candidate);
    }

    public boolean isRole(String expectedRole) {
        return role.equals(expectedRole);
    }

    @Override
    public String toString() {
        return fullName;
    }
}
