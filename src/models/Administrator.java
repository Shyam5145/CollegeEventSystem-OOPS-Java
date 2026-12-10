package models;

/** final class: nobody can extend Administrator and inherit admin identity. */
public final class Administrator extends Staff {
    public Administrator(String id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public String getProfile() {
        return super.getProfile() + " (Administrator)";
    }
}
