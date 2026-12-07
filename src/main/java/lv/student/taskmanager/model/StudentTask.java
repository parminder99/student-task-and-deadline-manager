package lv.student.taskmanager.model;

import java.time.LocalDate;

/** Immutable data passed between the database, business logic and UI. */
public record StudentTask(long id, String title, String course, String description,
                          LocalDate deadline, Priority priority, Status status) {
    public boolean isOverdue(LocalDate today) {
        return status != Status.COMPLETED && deadline.isBefore(today);
    }
}
