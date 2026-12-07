package lv.student.taskmanager;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.WritableImage;
import javafx.stage.Stage;
import lv.student.taskmanager.model.*;
import lv.student.taskmanager.repository.SqliteTaskRepository;
import lv.student.taskmanager.service.TaskService;
import lv.student.taskmanager.ui.MainView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.*;
import java.util.concurrent.*;
import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;

/** Opt-in: requires an interactive desktop. All controls run on the JavaFX thread. */
@EnabledIfSystemProperty(named = "uiTests", matches = "true")
class JavaFxSmokeTest {
    @TempDir Path directory;
    @Test void realControlsSaveEditFilterAndRender() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        Platform.startup(started::countDown);
        assertTrue(started.await(20,TimeUnit.SECONDS));
        FutureTask<Void> task = new FutureTask<>(() -> {
            var repository = new SqliteTaskRepository(directory.resolve("ui.db"));
            var service = new TaskService(repository,Clock.systemDefaultZone());
            var view = new MainView(service,directory.resolve("ui.db"));
            Stage stage = new Stage();
            try {
                Scene scene = new Scene(view.root(),1180,790);
                scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
                stage.setScene(scene);
                stage.show();
                scene.getRoot().applyCss();
                scene.getRoot().layout();
                TextField title = find(scene,TextField.class).stream().filter(f -> f.getPromptText().startsWith("Required")).findFirst().orElseThrow();
                title.setText("Course paper draft");
                find(scene,DatePicker.class).getFirst().setValue(LocalDate.now().minusDays(1));
                button(scene,"Save task").fire();
                assertEquals(1,service.all().size());
                assertEquals(1,service.dashboard(service.all()).overdue());
                TableView<?> table = find(scene,TableView.class).getFirst();
                table.getSelectionModel().select(0);
                title.setText("Course paper revised");
                button(scene,"Save task").fire();
                assertEquals("Course paper revised",service.all().getFirst().title());
                TextField search = find(scene,TextField.class).stream().filter(f -> f.getPromptText().startsWith("Search")).findFirst().orElseThrow();
                search.setText("no matching text");
                assertEquals(0,table.getItems().size());
                button(scene,"Reset filters").fire();
                assertEquals(1,table.getItems().size());
                service.save(0,"Database exercises","Database Systems","Practice JOIN queries",LocalDate.now().plusDays(2),Priority.HIGH,Status.IN_PROGRESS);
                service.save(0,"Read Java chapter","Programming","Collections and streams",LocalDate.now().minusDays(2),Priority.LOW,Status.COMPLETED);
                button(scene,"Refresh").fire();
                assertEquals(3,table.getItems().size());
                scene.getRoot().applyCss();
                scene.getRoot().layout();
                WritableImage image = scene.snapshot(null);
                BufferedImage png = new BufferedImage((int)image.getWidth(),(int)image.getHeight(),BufferedImage.TYPE_INT_ARGB);
                for (int y=0;y<png.getHeight();y++) for (int x=0;x<png.getWidth();x++) png.setRGB(x,y,image.getPixelReader().getArgb(x,y));
                Files.createDirectories(Path.of("target"));
                ImageIO.write(png,"png",Path.of("target/ui-smoke.png").toFile());
                table.getSelectionModel().select(0);
                respondToNextConfirmation(ButtonType.CANCEL);
                button(scene,"Delete selected").fire();
                assertEquals(3,service.all().size());
                respondToNextConfirmation(ButtonType.OK);
                button(scene,"Delete selected").fire();
                assertEquals(2,service.all().size());
                title.setText("Unsaved draft");
                respondToNextConfirmation(ButtonType.CANCEL);
                assertFalse(view.confirmDiscard());
                respondToNextConfirmation(ButtonType.OK);
                assertTrue(view.confirmDiscard());
            } finally { view.stop(); stage.close(); }
            return null;
        });
        Platform.runLater(task);
        try { task.get(45,TimeUnit.SECONDS); } finally { Platform.exit(); }
    }
    private static <T> java.util.List<T> find(Scene scene,Class<T> type) {
        return scene.getRoot().lookupAll("*").stream().filter(type::isInstance).map(type::cast).toList();
    }
    private static Button button(Scene scene,String text) {
        return find(scene,Button.class).stream().filter(b -> text.equals(b.getText())).findFirst().orElseThrow();
    }
    private static void respondToNextConfirmation(ButtonType response) {
        Platform.runLater(() -> {
            for (var window : java.util.List.copyOf(javafx.stage.Window.getWindows())) {
                if (window.getScene() != null && window.getScene().getRoot() instanceof DialogPane pane) {
                    ((Button)pane.lookupButton(response)).fire();
                    return;
                }
            }
            throw new AssertionError("Confirmation dialog did not open");
        });
    }
}
