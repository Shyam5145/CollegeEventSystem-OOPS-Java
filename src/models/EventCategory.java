package models;

/** An enum with a field, a constructor and a method. */
public enum EventCategory {
    TECHNICAL("Technical"), CULTURAL("Cultural"), SPORTS("Sports"), WORKSHOP("Workshop");

    private final String label;

    EventCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
