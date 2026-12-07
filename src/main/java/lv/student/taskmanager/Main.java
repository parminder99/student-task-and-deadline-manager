package lv.student.taskmanager;

import javafx.application.Application;

/** Separate launcher also allows IDE classpath execution. */
public final class Main {
    private Main() { }
    public static void main(String[] args) { Application.launch(TaskManagerApp.class, args); }
}
