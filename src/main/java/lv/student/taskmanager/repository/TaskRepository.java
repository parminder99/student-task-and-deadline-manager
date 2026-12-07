package lv.student.taskmanager.repository;

import lv.student.taskmanager.model.StudentTask;
import java.sql.SQLException;
import java.util.List;

public interface TaskRepository {
    List<StudentTask> findAll() throws SQLException;
    StudentTask create(StudentTask task) throws SQLException;
    void update(StudentTask task) throws SQLException;
    void delete(long id) throws SQLException;
}
