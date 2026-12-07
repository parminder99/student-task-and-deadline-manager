package lv.student.taskmanager.service;

import lv.student.taskmanager.model.*;
import lv.student.taskmanager.repository.TaskRepository;
import java.sql.SQLException;
import java.time.*;
import java.util.*;

/** Validation and date rules are independent of JavaFX and therefore easy to test. */
public final class TaskService {
    public enum DueFilter { ALL, OVERDUE, TODAY, NEXT_SEVEN_DAYS }
    public enum SortOrder { DEADLINE, PRIORITY, TITLE }
    public record Dashboard(int total, int completed, int inProgress, int overdue, int dueToday) {
        public double completionRate() { return total == 0 ? 0 : (double) completed / total; }
    }
    private final TaskRepository repository;
    private final Clock clock;
    public TaskService(TaskRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }
    public LocalDate today() { return LocalDate.now(clock); }
    public List<StudentTask> all() throws SQLException { return repository.findAll(); }

    public StudentTask save(long id, String title, String course, String description, LocalDate deadline,
                            Priority priority, Status status) throws SQLException {
        title = title == null ? "" : title.strip();
        course = course == null ? "" : course.strip();
        description = description == null ? "" : description.strip();
        if (title.isEmpty() || title.length() > 150) throw new IllegalArgumentException("Title must contain 1–150 characters.");
        if (course.length() > 100) throw new IllegalArgumentException("Course must contain at most 100 characters.");
        if (description.length() > 3000) throw new IllegalArgumentException("Notes must contain at most 3,000 characters.");
        if (deadline == null) throw new IllegalArgumentException("Choose a deadline.");
        if (priority == null || status == null) throw new IllegalArgumentException("Choose a priority and status.");
        if (id < 0) throw new IllegalArgumentException("Invalid task ID.");
        StudentTask task = new StudentTask(id, title, course, description, deadline, priority, status);
        if (id == 0) return repository.create(task);
        repository.update(task);
        return task;
    }
    public void delete(long id) throws SQLException {
        if (id <= 0) throw new IllegalArgumentException("Select a saved task.");
        repository.delete(id);
    }
    public List<StudentTask> query(List<StudentTask> source, String search, Status status, Priority priority,
                                   DueFilter due, SortOrder sort) {
        String term = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        LocalDate today = today();
        Comparator<StudentTask> order = switch (sort) {
            case DEADLINE -> Comparator.comparing(StudentTask::deadline);
            case PRIORITY -> Comparator.comparing(StudentTask::priority).reversed();
            case TITLE -> Comparator.comparing(StudentTask::title, String.CASE_INSENSITIVE_ORDER);
        };
        return source.stream()
            .filter(t -> (t.title() + " " + t.course() + " " + t.description()).toLowerCase(Locale.ROOT).contains(term))
            .filter(t -> status == null || t.status() == status)
            .filter(t -> priority == null || t.priority() == priority)
            .filter(t -> switch (due) {
                case ALL -> true;
                case OVERDUE -> t.isOverdue(today);
                case TODAY -> t.status() != Status.COMPLETED && t.deadline().equals(today);
                case NEXT_SEVEN_DAYS -> t.status() != Status.COMPLETED && !t.deadline().isBefore(today)
                    && !t.deadline().isAfter(today.plusDays(6));
            }).sorted(order.thenComparingLong(StudentTask::id)).toList();
    }
    public Dashboard dashboard(List<StudentTask> tasks) {
        LocalDate today = today();
        return new Dashboard(tasks.size(), count(tasks, t -> t.status() == Status.COMPLETED),
            count(tasks, t -> t.status() == Status.IN_PROGRESS), count(tasks, t -> t.isOverdue(today)),
            count(tasks, t -> t.status() != Status.COMPLETED && t.deadline().equals(today)));
    }
    private int count(List<StudentTask> tasks, java.util.function.Predicate<StudentTask> condition) {
        return (int) tasks.stream().filter(condition).count();
    }
}
