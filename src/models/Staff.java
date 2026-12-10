package models;

/** Middle level of the multilevel chain: User -> Staff -> ClubCoordinator. */
public abstract class Staff extends User {
    protected Staff(String id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash);
    }

    @Override
    public String getProfile() {
        return super.getProfile() + " | Staff";
    }
}
