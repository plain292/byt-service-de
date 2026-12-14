package bytservice.backend;

/** Общие данные приложения: хранилище и текущий пользователь. */
public class AppContext {
    private final DataStore store;
    private User currentUser;

    public AppContext(DataStore store) {
        this.store = store;
    }

    public DataStore getStore() {
        return store;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public boolean currentUserHasRole(String... roles) {
        for (String role : roles) {
            if (currentUser.isRole(role)) {
                return true;
            }
        }
        return false;
    }
}
