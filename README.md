# Student Task and Deadline Manager

A desktop app for organizing coursework, keeping track of deadlines, and seeing how much work is finished. Built for Course Paper 3 (DAT1080P) by Parminder Singh.

## What it does

- Create, edit and delete tasks with a deadline, priority, status and optional course and notes.
- Find tasks by text and combine status, priority and deadline filters. Sort by date, priority or title.
- See overdue work, tasks due today and overall completion on the dashboard.
- Keep saved tasks in a local SQLite database between launches.

## Run it

Use **JDK 21** and **Maven**. Run these commands from the folder containing `pom.xml`.

```sh
mvn javafx:run
```

In IntelliJ IDEA, open `pom.xml` as a Maven project, select JDK 21 and run `javafx:run` from the Maven tool window. The app creates its database automatically.

## How it works

JavaFX shows the window and forms. `TaskService` checks inputs and calculates deadlines and progress. The SQLite repository saves and loads tasks through JDBC. Maven builds the app and runs the JUnit tests.

## Tests

```sh
mvn test
mvn test -Dtest=JavaFxSmokeTest -DuiTests=true
```

Run the second command on a desktop. On 6 December 2026, 12 core tests and one separate JavaFX smoke test passed. A saved task also stayed in the database after a full close and reopen. Multiple-user testing is pending.

## Screenshots

The screenshots use sample tasks. Local storage paths are covered on the public copies.

![The dashboard shows total, completed, in-progress, overdue and due-today tasks](docs/screenshots/verification/F01-javafx-smoke.png)

The dashboard shows total, completed, in-progress, overdue and due-today tasks.

<details>
<summary>Standalone app demo</summary>

![The first launch opens an empty task list and a blank form](docs/screenshots/verification/F02-standalone-empty.png)

The first launch opens an empty task list and a blank form.

![Saving a task adds it to the table and updates the due-today count](docs/screenshots/verification/F03-standalone-saved.png)

Saving a task adds it to the table and updates the due-today count.

![The same task is still there after closing and reopening the app](docs/screenshots/verification/F04-standalone-reopened.png)

The same task is still there after closing and reopening the app.

![Marking the only task complete raises progress to 100%](docs/screenshots/verification/F05-standalone-completed.png)

Marking the only task complete raises progress to 100%.

![The app asks for a title when the field is empty](docs/screenshots/verification/F06-standalone-invalid-title.jpg)

The app asks for a title when the field is empty.

</details>

<details>
<summary>Course report walkthrough</summary>

![Six sample tasks show finished, overdue, due-today and upcoming work](docs/screenshots/report/01-overview.png)

Six sample tasks show finished, overdue, due-today and upcoming work.

![Searching for DATABASE leaves the matching task visible](docs/screenshots/report/02-search.png)

Searching for DATABASE leaves the matching task visible.

![The Overdue filter shows unfinished tasks whose deadlines have passed](docs/screenshots/report/03-overdue.png)

The Overdue filter shows unfinished tasks whose deadlines have passed.

![The editor shows a new task with a title, course, deadline, priority, status and notes](docs/screenshots/report/04-create-form.png)

The editor shows a new task with a title, course, deadline, priority, status and notes.

![The saved task appears in the table and opens in the editor](docs/screenshots/report/05-saved-task.png)

The saved task appears in the table and opens in the editor.

![Completing the late task removes it from the overdue count](docs/screenshots/report/06-completed-task.png)

Completing the late task removes it from the overdue count.

![The delete dialog asks for confirmation before removing the task](docs/screenshots/report/07-delete-confirmation.png)

The delete dialog asks for confirmation before removing the task.

![The validation message shows the title length requirement](docs/screenshots/report/08-validation.png)

The validation message shows the title length requirement.

</details>

<details>
<summary>Earlier smoke tests</summary>

![The October smoke test shows three sample tasks with different statuses](docs/screenshots/earlier/2026-10-22-application.png)

The October smoke test shows three sample tasks with different statuses.

![The December smoke test shows one completed, one overdue and one upcoming task](docs/screenshots/earlier/2026-12-01-ui-smoke.png)

The December smoke test shows one completed, one overdue and one upcoming task.

</details>

<details>
<summary>Close-ups from the report</summary>

![Close-up of the search field and the matching database task](docs/screenshots/detail/02-search-detail.png)

Close-up of the search field and the matching database task.

![Close-up of the overdue filter and the late task](docs/screenshots/detail/03-overdue-detail.png)

Close-up of the overdue filter and the late task.

![Close-up of the new row and its saved form values](docs/screenshots/detail/05-saved-task-detail.png)

Close-up of the new row and its saved form values.

![Close-up of the completed row and updated progress counts](docs/screenshots/detail/06-completed-task-detail.png)

Close-up of the completed row and updated progress counts.

</details>

<details>
<summary>Course syllabus screenshots</summary>

![Course overview and what the coursework covers](docs/screenshots/syllabus/DAT1080P-syllabus-page-1.png)

Course overview and what the coursework covers.

![Course requirements, assessment criteria and reading list](docs/screenshots/syllabus/DAT1080P-syllabus-page-2.png)

Course requirements, assessment criteria and reading list.

![The rest of the software list](docs/screenshots/syllabus/DAT1080P-syllabus-page-3.png)

The rest of the software list.

</details>
