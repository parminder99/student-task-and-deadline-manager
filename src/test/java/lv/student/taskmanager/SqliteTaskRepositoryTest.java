package lv.student.taskmanager;

import lv.student.taskmanager.model.*;
import lv.student.taskmanager.repository.SqliteTaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.sql.*;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class SqliteTaskRepositoryTest {
    @TempDir Path directory;
    StudentTask task(String title) {
        return new StudentTask(0,title,"O'Brien's course","Unicode: Rīga ✓",LocalDate.of(2026,10,22),Priority.HIGH,Status.TODO);
    }
    @Test void fullCrudSurvivesRepositoryRecreation() throws Exception {
        Path file = directory.resolve("nested/tasks.db");
        var repository = new SqliteTaskRepository(file);
        assertTrue(repository.findAll().isEmpty());
        var saved = repository.create(task("Essay"));
        assertTrue(saved.id() > 0);
        repository = new SqliteTaskRepository(file);
        assertEquals(saved,repository.findAll().getFirst());
        var changed = new StudentTask(saved.id(),"Revised","Math","Notes",saved.deadline().plusDays(1),Priority.LOW,Status.COMPLETED);
        repository.update(changed);
        assertEquals(changed,new SqliteTaskRepository(file).findAll().getFirst());
        repository.delete(saved.id());
        assertTrue(new SqliteTaskRepository(file).findAll().isEmpty());
    }
    @Test void preparedStatementsPreserveQuotesAndSqlText() throws Exception {
        var repository = new SqliteTaskRepository(directory.resolve("tasks.db"));
        String text = "Robert'); DROP TABLE tasks;--";
        var saved = repository.create(task(text));
        assertEquals(saved,repository.findAll().getFirst());
        assertNotEquals(saved.id(), repository.create(task("Second")).id());
        assertEquals(2,repository.findAll().size());
    }
    @Test void missingRowsFailClearly() throws Exception {
        var repository = new SqliteTaskRepository(directory.resolve("tasks.db"));
        assertThrows(SQLException.class, () -> repository.delete(123));
        assertThrows(SQLException.class, () -> repository.update(task("Missing")));
    }
    @Test void databaseRejectsInvalidStatusOutsideTheService() throws Exception {
        Path file = directory.resolve("tasks.db");
        new SqliteTaskRepository(file);
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file);
             Statement statement = connection.createStatement()) {
            assertThrows(SQLException.class, () -> statement.executeUpdate("INSERT INTO tasks(title,course,description,deadline,priority,status) VALUES('X','','','2026-10-22','HIGH','INVALID')"));
        }
    }
}
