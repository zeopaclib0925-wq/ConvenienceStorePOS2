package pos;

public class Cashier extends User {

    public Cashier(int id, String username) {
        super(id, username, "CASHIER");
    }

    @Override
    public String getWelcomeMessage() {
        return "Welcome, Cashier " + getUsername();
    }
}