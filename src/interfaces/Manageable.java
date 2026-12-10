package interfaces;

/** Records that administrators and coordinators manage (clubs, events). */
public interface Manageable extends Identifiable {
    String getName();

    String getSummary();

    /** Default method: shared behaviour that implementers may override. */
    default String describe() {
        return heading() + " " + getSummary();
    }

    /** Private interface method (Java 9+): helper used only inside this interface. */
    private String heading() {
        return "[" + getId() + "] " + getName() + " -";
    }

    /** Static interface method: called as Manageable.isValidName(...). */
    static boolean isValidName(String name) {
        return name != null && name.trim().length() >= 3;
    }
}
