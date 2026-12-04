package cybersafe.model;

public class User {
    public final String name, email, phone, uni, dept, role;   // role: Student / Faculty / Staff / Admin
    private final String password;
    public User(String name, String email, String phone, String uni, String dept, String role, String password) {
        this.name = name; this.email = email.toLowerCase(); this.phone = phone;
        this.uni = uni; this.dept = dept; this.role = role; this.password = password;
    }
    public boolean checkPassword(String p) { return password.equals(p); }
    public boolean isAdmin() { return role.equals("Admin"); }
}
