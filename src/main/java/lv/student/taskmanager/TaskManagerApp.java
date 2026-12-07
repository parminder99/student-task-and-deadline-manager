package lv.student.taskmanager;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import lv.student.taskmanager.repository.SqliteTaskRepository;
import lv.student.taskmanager.service.TaskService;
import lv.student.taskmanager.ui.MainView;
import java.nio.file.Path;
import java.time.Clock;

public final class TaskManagerApp extends Application {
    private MainView view;
    @Override public void start(Stage stage) {
        Path database = Path.of(System.getProperty("taskmanager.db",
            Path.of(System.getProperty("user.home"), ".student-task-manager", "tasks.db").toString()));
        try {
            TaskService service = new TaskService(new SqliteTaskRepository(database), Clock.systemDefaultZone());
            view = new MainView(service, database);
            Scene scene = new Scene(view.root(), 1180, 790);
            scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
            stage.setTitle("Student Task & Deadline Manager");
            stage.setMinWidth(980);
            stage.setMinHeight(680);
            stage.setScene(scene);
            stage.setOnCloseRequest(event -> { if (!view.confirmDiscard()) event.consume(); });
            stage.show();
        } catch (Exception exception) {
            exception.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("The task database could not be opened");
            alert.setContentText("Database: " + database + "\n" + exception.getMessage()
                + "\nCheck that the folder is writable and the database is a valid SQLite file.");
            alert.showAndWait();
            javafx.application.Platform.exit();
        }
    }
    @Override public void stop() { if (view != null) view.stop(); }
}
