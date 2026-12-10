package models;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

import exceptions.DuplicateRegistrationException;
import interfaces.Manageable;

public class Club implements Manageable {
    private final String id;
    private String name;
    private String description;
    private final String coordinatorId;
    private ClubStatus status;
    private final Set<String> memberIds = new HashSet<>();  // a set cannot hold duplicates

    public Club(String id, String name, String description, String coordinatorId, ClubStatus status) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.coordinatorId = coordinatorId;
        this.status = status;
    }

    public void addMember(String studentId) throws DuplicateRegistrationException {
        if (!memberIds.add(studentId)) {    // add() returns false if already present
            throw new DuplicateRegistrationException("You are already a member of " + name);
        }
    }

    public boolean hasMember(String studentId) {
        return memberIds.contains(studentId);
    }

    /** TreeSet gives the IDs back in sorted order. */
    public TreeSet<String> getSortedMemberIds() {
        return new TreeSet<>(memberIds);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCoordinatorId() {
        return coordinatorId;
    }

    public ClubStatus getStatus() {
        return status;
    }

    public void setStatus(ClubStatus status) {
        this.status = status;
    }

    @Override
    public String getSummary() {
        String shortText = description.length() > 50
                ? description.substring(0, 47) + "..." : description;
        return shortText + " (" + memberIds.size() + " members, " + status + ")";
    }
}
