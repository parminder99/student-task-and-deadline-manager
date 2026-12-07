package lv.student.taskmanager;

import lv.student.taskmanager.model.*;
import lv.student.taskmanager.repository.SqliteTaskRepository;
import lv.student.taskmanager.service.TaskService;
import lv.student.taskmanager.service.TaskService.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class TaskServiceTest {
    @TempDir Path directory;
    TaskService service;
    LocalDate today = LocalDate.of(2026, 10, 22);
    @BeforeEach void setup() throws Exception {
        service = new TaskService(new SqliteTaskRepository(directory.resolve("tasks.db")),
            Clock.fixed(Instant.parse("2026-10-22T12:00:00Z"), ZoneId.of("Europe/Riga")));
    }
    StudentTask create(String title, int days, Priority priority, Status status) throws Exception {
        return service.save(0, title, "Java", "Study notes", today.plusDays(days), priority, status);
    }
    @Test void overdueExcludesTodayAndCompleted() throws Exception {
        assertTrue(create("Late", -1, Priority.HIGH, Status.TODO).isOverdue(today));
        assertFalse(create("Today", 0, Priority.HIGH, Status.TODO).isOverdue(today));
        assertFalse(create("Finished", -1, Priority.HIGH, Status.COMPLETED).isOverdue(today));
        assertFalse(create("Future", 1, Priority.LOW, Status.IN_PROGRESS).isOverdue(today));
    }
    @Test void rejectsInvalidInputBeforeWriting() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> create("  ", 0, Priority.LOW, Status.TODO));
        assertThrows(IllegalArgumentException.class, () -> create("x".repeat(151), 0, Priority.LOW, Status.TODO));
        assertThrows(IllegalArgumentException.class, () -> service.save(0,"OK","","",null,Priority.LOW,Status.TODO));
        assertThrows(IllegalArgumentException.class, () -> create("OK",0,null,Status.TODO));
        assertThrows(IllegalArgumentException.class, () -> create("OK",0,Priority.LOW,null));
        assertThrows(IllegalArgumentException.class, () -> service.save(0,"OK","x".repeat(101),"",today,Priority.LOW,Status.TODO));
        assertThrows(IllegalArgumentException.class, () -> service.save(0,"OK","","x".repeat(3001),today,Priority.LOW,Status.TODO));
        assertTrue(service.all().isEmpty());
    }
    @Test void trimsAndAcceptsBoundaryLengthsAndPastDates() throws Exception {
        var task = service.save(0, "  " + "x".repeat(150) + "  ", "c".repeat(100), "d".repeat(3000),
            today.minusYears(1), Priority.LOW, Status.TODO);
        assertEquals(150, task.title().length());
        assertTrue(task.isOverdue(today));
    }
    @Test void searchCoversTitleCourseNotesAndCombinesFilters() throws Exception {
        var match = service.save(0, "  Essay  ", "Databases", "Research SQL", today.minusDays(1), Priority.HIGH, Status.IN_PROGRESS);
        create("Other", 1, Priority.LOW, Status.TODO);
        for (String term : List.of("ESSAY", "databases", "sql")) {
            assertEquals(List.of(match), service.query(service.all(),term,Status.IN_PROGRESS,Priority.HIGH,DueFilter.OVERDUE,SortOrder.DEADLINE));
        }
        assertTrue(service.query(service.all(),"essay",Status.COMPLETED,null,DueFilter.ALL,SortOrder.TITLE).isEmpty());
    }
    @Test void nextSevenDaysIncludesTodayThroughSixDaysOnly() throws Exception {
        for (int offset : new int[]{-1,0,6,7}) create("Day" + offset,offset,Priority.LOW,Status.TODO);
        create("Completed", 1, Priority.LOW, Status.COMPLETED);
        assertEquals(2, service.query(service.all(),"",null,null,DueFilter.NEXT_SEVEN_DAYS,SortOrder.DEADLINE).size());
        assertEquals(1, service.query(service.all(),"",null,null,DueFilter.TODAY,SortOrder.DEADLINE).size());
    }
    @Test void dashboardUsesAllTasksAndHandlesEmptyList() throws Exception {
        assertEquals(0, service.dashboard(List.of()).completionRate());
        create("Done",-1,Priority.LOW,Status.COMPLETED);
        create("Late",-1,Priority.HIGH,Status.IN_PROGRESS);
        create("Today",0,Priority.MEDIUM,Status.TODO);
        Dashboard d = service.dashboard(service.all());
        assertEquals(new Dashboard(3,1,1,1,1),d);
        assertEquals(1.0/3,d.completionRate(),0.00001);
    }
    @Test void sortsByDeadlinePriorityAndCaseInsensitiveTitle() throws Exception {
        var b = create("beta",1,Priority.LOW,Status.TODO);
        var a = create("Alpha",2,Priority.HIGH,Status.TODO);
        var c = create("charlie",0,Priority.MEDIUM,Status.TODO);
        assertEquals(List.of(c,b,a), service.query(service.all(),"",null,null,DueFilter.ALL,SortOrder.DEADLINE));
        assertEquals(List.of(a,c,b), service.query(service.all(),"",null,null,DueFilter.ALL,SortOrder.PRIORITY));
        assertEquals(List.of(a,b,c), service.query(service.all(),"",null,null,DueFilter.ALL,SortOrder.TITLE));
    }
    @Test void changingStatusChangesOverdueCount() throws Exception {
        var t = create("Late",-1,Priority.HIGH,Status.TODO);
        service.save(t.id(),t.title(),t.course(),t.description(),t.deadline(),t.priority(),Status.COMPLETED);
        assertEquals(0,service.dashboard(service.all()).overdue());
        service.save(t.id(),t.title(),t.course(),t.description(),t.deadline(),t.priority(),Status.TODO);
        assertEquals(1,service.dashboard(service.all()).overdue());
    }
}
