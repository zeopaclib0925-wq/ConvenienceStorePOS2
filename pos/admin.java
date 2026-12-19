package pos;

public class Admin extends User {

    public Admin(int id, String username) {
        super(id, username, "ADMIN");
    }

    @Override
    public String getWelcomeMessage() {
        return "Welcome, Administrator " + getUsername();
    }
}