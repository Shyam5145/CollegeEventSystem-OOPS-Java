package models;

public class ClubCoordinator extends Staff {
    public ClubCoordinator(String id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash);
    }

    @Override
    public Role getRole() {
        return Role.COORDINATOR;
    }

    @Override
    public String getProfile() {
        return super.getProfile() + " (Club Coordinator)";
    }
}
