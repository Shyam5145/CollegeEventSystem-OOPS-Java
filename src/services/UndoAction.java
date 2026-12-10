package services;

/** Default (package-private) class: only classes inside "services" can see it. */
class UndoAction {
    final String description;
    final Runnable reverse;

    UndoAction(String description, Runnable reverse) {
        this.description = description;
        this.reverse = reverse;
    }
}
