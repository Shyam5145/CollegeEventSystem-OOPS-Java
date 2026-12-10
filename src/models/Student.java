package models;

/** Single inheritance: Student extends User. */
public class Student extends User {
    private static int objectsCreated = 0;  // one copy shared by all Student objects

    private int year;                       // 1 to 4
    private char section;

    public Student(String id, String name, String email, String passwordHash) {
        this(id, name, email, passwordHash, 1, 'A');   // constructor chaining
    }

    public Student(String id, String name, String email, String passwordHash,
                   int year, char section) {
        super(id, name, email, passwordHash);
        this.year = year;
        this.section = section;
        objectsCreated++;
    }

    public static int getObjectsCreated() {
        return objectsCreated;
    }

    public int getYear() {
        return year;
    }

    public char getSection() {
        return section;
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }

    @Override
    public String getProfile() {
        return super.getProfile() + " | Year " + year + ", Section " + section;
    }
}
