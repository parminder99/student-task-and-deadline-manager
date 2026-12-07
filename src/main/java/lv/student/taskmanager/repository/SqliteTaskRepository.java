package lv.student.taskmanager.repository;

import lv.student.taskmanager.model.*;
import java.nio.file.*;
import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** All SQL lives here. Each operation closes its own connection and statements. */
public final class SqliteTaskRepository implements TaskRepository {
    private final String url;

    public SqliteTaskRepository(Path database) throws SQLException, IOException {
        Path absolute = database.toAbsolutePath();
        Files.createDirectories(absolute.getParent());
        url = "jdbc:sqlite:" + absolute;
        try (Connection connection = connect(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS tasks (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    title TEXT NOT NULL CHECK(length(trim(title)) BETWEEN 1 AND 150),
                    course TEXT NOT NULL CHECK(length(course) <= 100),
                    description TEXT NOT NULL CHECK(length(description) <= 3000),
                    deadline TEXT NOT NULL,
                    priority TEXT NOT NULL CHECK(priority IN ('LOW','MEDIUM','HIGH')),
                    status TEXT NOT NULL CHECK(status IN ('TODO','IN_PROGRESS','COMPLETED'))
                )
                """);
        }
    }

    private Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException exception) {
            connection.close();
            throw exception;
        }
        return connection;
    }

    @Override public List<StudentTask> findAll() throws SQLException {
        List<StudentTask> tasks = new ArrayList<>();
        try (Connection connection = connect(); Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT * FROM tasks ORDER BY deadline, id")) {
            while (rows.next()) tasks.add(new StudentTask(rows.getLong("id"), rows.getString("title"),
                rows.getString("course"), rows.getString("description"), LocalDate.parse(rows.getString("deadline")),
                Priority.valueOf(rows.getString("priority")), Status.valueOf(rows.getString("status"))));
        }
        return tasks;
    }

    private void bind(PreparedStatement statement, StudentTask task) throws SQLException {
        statement.setString(1, task.title());
        statement.setString(2, task.course());
        statement.setString(3, task.description());
        statement.setString(4, task.deadline().toString());
        statement.setString(5, task.priority().name());
        statement.setString(6, task.status().name());
    }

    @Override public StudentTask create(StudentTask task) throws SQLException {
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO tasks(title,course,description,deadline,priority,status) VALUES(?,?,?,?,?,?)")) {
            bind(statement, task);
            statement.executeUpdate();
            try (Statement query = connection.createStatement(); ResultSet row = query.executeQuery("SELECT last_insert_rowid()")) {
                if (!row.next()) throw new SQLException("No ID returned for inserted task.");
                return new StudentTask(row.getLong(1), task.title(), task.course(), task.description(),
                    task.deadline(), task.priority(), task.status());
            }
        }
    }

    @Override public void update(StudentTask task) throws SQLException {
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement(
                "UPDATE tasks SET title=?,course=?,description=?,deadline=?,priority=?,status=? WHERE id=?")) {
            bind(statement, task);
            statement.setLong(7, task.id());
            if (statement.executeUpdate() != 1) throw new SQLException("Task no longer exists. Refresh the list.");
        }
    }

    @Override public void delete(long id) throws SQLException {
        try (Connection connection = connect(); PreparedStatement statement = connection.prepareStatement("DELETE FROM tasks WHERE id=?")) {
            statement.setLong(1, id);
            if (statement.executeUpdate() != 1) throw new SQLException("Task no longer exists. Refresh the list.");
        }
    }
}
