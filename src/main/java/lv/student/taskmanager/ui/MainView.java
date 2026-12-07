package lv.student.taskmanager.ui;

import javafx.animation.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.*;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import javafx.util.StringConverter;
import lv.student.taskmanager.model.*;
import lv.student.taskmanager.model.Priority;
import lv.student.taskmanager.service.TaskService;
import lv.student.taskmanager.service.TaskService.*;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;

/** Owns screen controls only; task rules and SQL are delegated to other layers. */
public final class MainView {
    private final TaskService service;
    private final BorderPane root = new BorderPane();
    private final TableView<StudentTask> table = new TableView<>();
    private final TextField search = new TextField();
    private final ComboBox<Status> statusFilter = choices(Status.values(), true);
    private final ComboBox<Priority> priorityFilter = choices(Priority.values(), true);
    private final ComboBox<DueFilter> dueFilter = choices(DueFilter.values(), false);
    private final ComboBox<SortOrder> sort = choices(SortOrder.values(), false);
    private final TextField title = new TextField();
    private final TextField course = new TextField();
    private final TextArea notes = new TextArea();
    private final DatePicker deadline = new DatePicker();
    private final ComboBox<Priority> priority = choices(Priority.values(), false);
    private final ComboBox<Status> status = choices(Status.values(), false);
    private final Label editorHeading = new Label("New task");
    private final Label feedback = new Label("Ready");
    private final Label counts = new Label();
    private final Label completion = new Label();
    private final ProgressBar progress = new ProgressBar(0);
    private final HBox cards = new HBox(12);
    private List<StudentTask> tasks = List.of();
    private StudentTask editing;
    private boolean filling;
    private boolean dirty;
    private boolean selecting;
    private final Timeline refreshClock;

    public MainView(TaskService service, Path database) throws Exception {
        this.service = service;
        Label heading = new Label("Student Task & Deadline Manager");
        heading.getStyleClass().add("heading");
        Label subtitle = new Label("Plan your coursework. Keep your deadlines in view.");
        VBox top = new VBox(8, heading, subtitle, cards, new HBox(12, progress, completion));
        top.setPadding(new Insets(24, 24, 12, 24));
        progress.setPrefWidth(300);
        root.setTop(top);

        search.setPromptText("Search title, course or notes");
        HBox.setHgrow(search, javafx.scene.layout.Priority.ALWAYS);
        statusFilter.setPrefWidth(150);
        priorityFilter.setPrefWidth(120);
        dueFilter.setPrefWidth(155);
        sort.setPrefWidth(115);
        Button reset = new Button("Reset filters");
        reset.setOnAction(event -> { search.clear(); statusFilter.setValue(null); priorityFilter.setValue(null);
            dueFilter.setValue(DueFilter.ALL); sort.setValue(SortOrder.DEADLINE); });
        FlowPane filters = new FlowPane(8, 8, new Label("Status"), statusFilter, new Label("Priority"),
            priorityFilter, new Label("Due"), dueFilter, new Label("Sort"), sort, reset);
        configureTable();
        Button add = new Button("New task");
        add.setOnAction(event -> { if (confirmDiscard()) { clearSelection(); fill(null); title.requestFocus(); } });
        Button edit = new Button("Edit selected");
        edit.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        edit.setOnAction(event -> choose(table.getSelectionModel().getSelectedItem()));
        Button delete = new Button("Delete selected");
        delete.getStyleClass().add("danger");
        delete.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        delete.setOnAction(event -> deleteSelected());
        Button refresh = new Button("Refresh");
        refresh.setOnAction(event -> { if (confirmDiscard()) runSafely(() -> { reload(); clearSelection(); fill(null); feedback.setText("List refreshed."); }); });
        HBox actions = new HBox(8, add, edit, delete, refresh);
        VBox list = new VBox(10, search, filters, table, new HBox(12, actions, counts));
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);
        VBox editor = buildEditor();
        ScrollPane editorScroll = new ScrollPane(editor);
        editorScroll.setFitToWidth(true);
        editorScroll.setMinWidth(310);
        editorScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        SplitPane body = new SplitPane(list, editorScroll);
        body.setDividerPositions(0.68);
        BorderPane.setMargin(body, new Insets(8, 24, 12, 24));
        root.setCenter(body);
        Label path = new Label("Storage: " + database.toAbsolutePath());
        path.getStyleClass().add("muted");
        path.setWrapText(true);
        VBox bottom = new VBox(5, feedback, path);
        bottom.setPadding(new Insets(0, 24, 14, 24));
        root.setBottom(bottom);
        search.textProperty().addListener((o, a, b) -> render());
        statusFilter.valueProperty().addListener((o, a, b) -> render());
        priorityFilter.valueProperty().addListener((o, a, b) -> render());
        dueFilter.valueProperty().addListener((o, a, b) -> render());
        sort.valueProperty().addListener((o, a, b) -> render());
        reload();
        fill(null);
        // Recompute dates while left open overnight, without discarding unsaved edits.
        refreshClock = new Timeline(new KeyFrame(Duration.seconds(30), event -> render()));
        refreshClock.setCycleCount(Timeline.INDEFINITE);
        refreshClock.play();
    }

    private VBox buildEditor() {
        editorHeading.getStyleClass().add("subheading");
        title.setPromptText("Required, up to 150 characters");
        course.setPromptText("Optional, e.g. Database Systems");
        notes.setPromptText("Instructions or notes (optional)");
        notes.setWrapText(true);
        notes.setPrefRowCount(5);
        deadline.setEditable(false);
        deadline.setConverter(new StringConverter<>() {
            @Override public String toString(LocalDate value) { return value == null ? "" : value.toString(); }
            @Override public LocalDate fromString(String text) { return text == null || text.isBlank() ? null : LocalDate.parse(text); }
        });
        deadline.setMaxWidth(Double.MAX_VALUE);
        priority.setMaxWidth(Double.MAX_VALUE);
        status.setMaxWidth(Double.MAX_VALUE);
        Button save = new Button("Save task");
        save.getStyleClass().add("primary");
        save.setOnAction(event -> save());
        Button cancel = new Button("Cancel edits");
        cancel.setOnAction(event -> { if (confirmDiscard()) fill(editing); });
        Label hint = new Label("Past deadlines are allowed. Completed tasks are never overdue. Dates use your computer's local time zone.");
        hint.setWrapText(true);
        hint.getStyleClass().add("muted");
        VBox editor = new VBox(7, editorHeading, new Label("Title *"), title, new Label("Course"), course,
            new Label("Deadline *"), deadline, new Label("Priority *"), priority, new Label("Status *"), status,
            new Label("Notes"), notes, new HBox(8, save, cancel), hint);
        editor.setPadding(new Insets(14));
        editor.setMinWidth(290);
        editor.getStyleClass().add("editor");
        title.textProperty().addListener((o,a,b) -> changed());
        course.textProperty().addListener((o,a,b) -> changed());
        notes.textProperty().addListener((o,a,b) -> changed());
        deadline.valueProperty().addListener((o,a,b) -> changed());
        priority.valueProperty().addListener((o,a,b) -> changed());
        status.valueProperty().addListener((o,a,b) -> changed());
        return editor;
    }
    private void changed() { if (!filling) { dirty = true; feedback.setText("Unsaved changes — use Save task."); } }
    private void configureTable() {
        table.getColumns().add(column("Task", StudentTask::title, 220));
        table.getColumns().add(column("Course", StudentTask::course, 120));
        table.getColumns().add(column("Deadline", t -> t.deadline().format(DateTimeFormatter.ISO_DATE), 110));
        table.getColumns().add(column("Priority", t -> label(t.priority()), 85));
        table.getColumns().add(column("Status", t -> label(t.status()), 110));
        table.getColumns().add(column("Due", t -> t.isOverdue(service.today()) ? "OVERDUE"
            : t.status() == Status.COMPLETED ? "Finished" : t.deadline().equals(service.today()) ? "Today" : "Upcoming", 90));
        table.setPlaceholder(new Label("No tasks match. Create a task or reset your filters."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setRowFactory(tv -> new TableRow<>() {
            @Override protected void updateItem(StudentTask task, boolean empty) {
                super.updateItem(task, empty);
                getStyleClass().removeAll("overdue-row", "completed-row");
                if (!empty && task != null) {
                    if (task.isOverdue(service.today())) getStyleClass().add("overdue-row");
                    if (task.status() == Status.COMPLETED) getStyleClass().add("completed-row");
                }
            }
        });
        table.getSelectionModel().selectedItemProperty().addListener((o,a,b) -> {
            if (selecting || b == null) return;
            if (confirmDiscard()) fill(b);
            else { selecting = true; table.getSelectionModel().select(a); selecting = false; }
        });
    }
    private TableColumn<StudentTask, String> column(String name, Function<StudentTask,String> value, int width) {
        TableColumn<StudentTask,String> column = new TableColumn<>(name);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setPrefWidth(width);
        column.setSortable(false); // Explicit Sort selector defines domain order, including HIGH first.
        return column;
    }
    private void choose(StudentTask task) { if (task != null && confirmDiscard()) fill(task); }
    private void fill(StudentTask task) {
        filling = true;
        editing = task;
        editorHeading.setText(task == null ? "New task" : "Edit task #" + task.id());
        title.setText(task == null ? "" : task.title());
        course.setText(task == null ? "" : task.course());
        notes.setText(task == null ? "" : task.description());
        deadline.setValue(task == null ? service.today() : task.deadline());
        priority.setValue(task == null ? lv.student.taskmanager.model.Priority.MEDIUM : task.priority());
        status.setValue(task == null ? Status.TODO : task.status());
        filling = false;
        dirty = false;
    }
    private void save() {
        runSafely(() -> {
            StudentTask saved = service.save(editing == null ? 0 : editing.id(), title.getText(), course.getText(),
                notes.getText(), deadline.getValue(), priority.getValue(), status.getValue());
            // Mark saved before reloading: a read failure must not cause a duplicate create on retry.
            fill(saved);
            reload();
            feedback.setText("Task saved. If it is hidden, reset your filters.");
        });
    }
    private void deleteSelected() {
        StudentTask selected = table.getSelectionModel().getSelectedItem();
        if (selected == null || !confirmDiscard()) return;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "Delete “" + selected.title() + "”? This cannot be undone.", ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText("Delete task");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) runSafely(() -> {
            service.delete(selected.id()); clearSelection(); fill(null); reload(); feedback.setText("Task deleted.");
        });
    }
    public boolean confirmDiscard() {
        if (!dirty) return true;
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Discard your unsaved changes?", ButtonType.CANCEL, ButtonType.OK);
        confirm.setHeaderText("Unsaved task");
        return confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
    private void clearSelection() { selecting = true; table.getSelectionModel().clearSelection(); selecting = false; }
    private void reload() throws Exception { tasks = service.all(); render(); }
    private void render() {
        selecting = true;
        StudentTask selected = table.getSelectionModel().getSelectedItem();
        List<StudentTask> visible = service.query(tasks, search.getText(), statusFilter.getValue(), priorityFilter.getValue(),
            dueFilter.getValue(), sort.getValue());
        table.setItems(FXCollections.observableArrayList(visible));
        if (selected != null) visible.stream().filter(t -> t.id() == selected.id()).findFirst()
            .ifPresent(t -> table.getSelectionModel().select(t));
        selecting = false;
        table.refresh();
        counts.setText(visible.size() + " of " + tasks.size() + " tasks");
        Dashboard d = service.dashboard(tasks);
        cards.getChildren().setAll(card("All tasks", d.total()), card("Completed", d.completed()),
            card("In progress", d.inProgress()), card("Overdue", d.overdue()), card("Due today", d.dueToday()));
        progress.setProgress(d.completionRate());
        completion.setText("Overall completion: " + Math.round(d.completionRate() * 100) + "% · " + service.today());
    }
    private VBox card(String name, int number) {
        Label value = new Label(Integer.toString(number));
        value.getStyleClass().add("metric");
        VBox card = new VBox(4, new Label(name), value);
        card.getStyleClass().add("card");
        HBox.setHgrow(card, javafx.scene.layout.Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }
    private void runSafely(Action action) {
        try { action.run(); }
        catch (Exception exception) {
            exception.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText(exception instanceof IllegalArgumentException ? "Check your task" : "The operation could not be completed");
            alert.setContentText(exception.getMessage());
            alert.showAndWait();
            feedback.setText("Operation failed. Check the message and try again.");
        }
    }
    @FunctionalInterface private interface Action { void run() throws Exception; }
    private static String label(Object value) {
        if (value == null) return "All";
        if (value == Status.TODO) return "To do";
        String text = value.toString().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
    private static <T> ComboBox<T> choices(T[] values, boolean allowAll) {
        ComboBox<T> box = new ComboBox<>();
        if (allowAll) box.getItems().add(null);
        box.getItems().addAll(values);
        box.setConverter(new StringConverter<>() {
            @Override public String toString(T value) { return label(value); }
            @Override public T fromString(String text) { throw new UnsupportedOperationException(); }
        });
        box.setValue(allowAll ? null : values[0]);
        box.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(T item, boolean empty) { super.updateItem(item, empty); setText(label(item)); }
        });
        return box;
    }
    public Parent root() { return root; }
    public void stop() { refreshClock.stop(); }
}
