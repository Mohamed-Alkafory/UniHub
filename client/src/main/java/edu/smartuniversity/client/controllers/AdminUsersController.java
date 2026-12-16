package edu.smartuniversity.client.controllers;

import edu.smartuniversity.client.api.Responses;
import edu.smartuniversity.client.ui.AppNavigator;
import edu.smartuniversity.client.ui.Dialogs;
import edu.smartuniversity.client.ui.Format;
import edu.smartuniversity.client.ui.Tables;
import edu.smartuniversity.client.ui.Validation;
import edu.smartuniversity.shared.models.Role;
import edu.smartuniversity.shared.models.UserSummary;
import edu.smartuniversity.shared.protocol.ProtocolKeys;
import edu.smartuniversity.shared.responses.Response;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.util.List;

/**
 * Administrator account management: list every account, filter by role, and create, edit or delete
 * one. Usernames and passwords are only set at creation time, because the protocol has no
 * operation that changes them.
 */
public final class AdminUsersController {

    private final AppNavigator nav;
    private final ObservableList<UserSummary> users = FXCollections.observableArrayList();
    private UserSummary selected;

    @FXML
    private TableView<UserSummary> usersTable;

    @FXML
    private ComboBox<RoleFilter> roleFilter;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField fullNameField;

    @FXML
    private TextField emailField;

    @FXML
    private ComboBox<Role> roleBox;

    @FXML
    private TextField departmentField;

    @FXML
    private TextField academicYearField;

    @FXML
    private Button onlineButton;

    @FXML
    private Button newButton;

    @FXML
    private Button createButton;

    @FXML
    private Button updateButton;

    @FXML
    private Button deleteButton;

    @FXML
    private Button refreshButton;

    @FXML
    private ProgressIndicator progress;

    @FXML
    private Label statusLabel;

    public AdminUsersController(AppNavigator nav) {
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tables.columns(usersTable,
                Tables.column("ID", 56, user -> String.valueOf(user.userId())),
                Tables.column("Username", 150, user -> Format.text(user.username())),
                Tables.column("Full name", 220, user -> Format.text(user.fullName())),
                Tables.column("Email", 240, user -> Format.text(user.email())),
                Tables.column("Role", 110, user -> Format.role(user.role())));
        usersTable.setItems(users);
        usersTable.setPlaceholder(new Label("No accounts to show."));
        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, old, user) -> select(user));

        roleBox.getItems().setAll(Role.STUDENT, Role.INSTRUCTOR);
        roleBox.getSelectionModel().select(Role.STUDENT);
        roleBox.valueProperty().addListener((obs, old, role) -> updateFieldState());

        roleFilter.getItems().setAll(RoleFilter.all());
        roleFilter.getSelectionModel().selectFirst();
        roleFilter.valueProperty().addListener((obs, old, filter) -> reload());

        setBusy(false);
        clearForm();
        Platform.runLater(this::reload);
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    @FXML
    private void onNew() {
        usersTable.getSelectionModel().clearSelection();
        clearForm();
        showStatus("New account form ready.", false);
    }

    @FXML
    private void onCreate() {
        String username = text(usernameField);
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        String fullName = text(fullNameField);
        String email = text(emailField);
        Role role = roleBox.getValue();
        String department = text(departmentField);
        String academicYear = text(academicYearField);

        String problem = Validation.username(username);
        if (problem == null) {
            problem = Validation.password(password);
        }
        if (problem == null) {
            problem = Validation.required(fullName, "Full name");
        }
        if (problem == null) {
            problem = Validation.email(email);
        }
        if (problem == null && role == null) {
            problem = "Pick a role.";
        }
        if (problem == null && needsDepartment(role)) {
            problem = Validation.required(department, "Department");
        }
        if (problem == null && role == Role.STUDENT) {
            problem = Validation.academicYear(academicYear);
        }
        if (problem != null) {
            showStatus(problem, true);
            return;
        }

        setBusy(true);
        nav.api().createUser(username, password, fullName, email, role, department,
                role == Role.STUDENT ? Integer.valueOf(academicYear) : null,
                response -> {
                    setBusy(false);
                    if (!response.success()) {
                        Dialogs.failed(nav.window(), "Cannot create the account", response);
                        return;
                    }
                    showStatus(Responses.message(response), false);
                    clearForm();
                    reload();
                }, error -> {
                    setBusy(false);
                    Dialogs.networkFailed(nav.window(), error);
                });
    }

    @FXML
    private void onUpdate() {
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick an account", "Select the account you want to change.");
            return;
        }
        String fullName = text(fullNameField);
        String email = text(emailField);
        String department = text(departmentField);
        String academicYear = text(academicYearField);

        String problem = Validation.required(fullName, "Full name");
        if (problem == null) {
            problem = Validation.email(email);
        }
        if (problem == null && selected.role() == Role.STUDENT && !academicYear.isBlank()) {
            problem = Validation.academicYear(academicYear);
        }
        if (problem != null) {
            showStatus(problem, true);
            return;
        }

        setBusy(true);
        nav.api().updateUser(selected.userId(), fullName, email, department,
                academicYear.isBlank() ? null : Integer.valueOf(academicYear),
                response -> {
                    setBusy(false);
                    if (!response.success()) {
                        Dialogs.failed(nav.window(), "Cannot update the account", response);
                        return;
                    }
                    showStatus(Responses.message(response), false);
                    reload();
                }, error -> {
                    setBusy(false);
                    Dialogs.networkFailed(nav.window(), error);
                });
    }

    @FXML
    private void onDelete() {
        if (selected == null) {
            Dialogs.info(nav.window(), "Pick an account", "Select the account you want to delete.");
            return;
        }
        boolean confirmed = Dialogs.confirm(nav.window(),
                "Delete " + Format.text(selected.username()) + "?",
                "The account and its role record are removed on the server. This cannot be undone.");
        if (!confirmed) {
            return;
        }
        setBusy(true);
        nav.api().deleteUser(selected.userId(), response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot delete the account", response);
                return;
            }
            showStatus(Responses.message(response), false);
            clearForm();
            reload();
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void reload() {
        setBusy(true);
        RoleFilter filter = roleFilter.getValue();
        Role role = filter == null ? null : filter.role();
        nav.api().getUsers(role, response -> {
            setBusy(false);
            if (!response.success()) {
                Dialogs.failed(nav.window(), "Cannot load the accounts", response);
                return;
            }
            List<UserSummary> loaded = Responses.list(response, ProtocolKeys.USERS, UserSummary.class);
            users.setAll(loaded);
            showStatus(loaded.size() == 1 ? "1 account." : loaded.size() + " accounts.", false);
            nav.setStatus(Responses.message(response));
        }, error -> {
            setBusy(false);
            Dialogs.networkFailed(nav.window(), error);
        });
    }

    private void select(UserSummary user) {
        selected = user;
        if (user == null) {
            return;
        }
        usernameField.setText(user.username() == null ? "" : user.username());
        passwordField.clear();
        fullNameField.setText(user.fullName() == null ? "" : user.fullName());
        emailField.setText(user.email() == null ? "" : user.email());
        roleBox.setValue(user.role());
        departmentField.clear();
        academicYearField.clear();
        showStatus("Editing account #" + user.userId() + ". Username and password cannot be changed here.", false);
    }

    private void clearForm() {
        selected = null;
        usernameField.clear();
        passwordField.clear();
        fullNameField.clear();
        emailField.clear();
        departmentField.clear();
        academicYearField.clear();
        roleBox.setValue(Role.STUDENT);
        updateFieldState();
    }

    private void updateFieldState() {
        Role role = roleBox.getValue();
        boolean departmentNeeded = needsDepartment(role);
        boolean yearNeeded = role == Role.STUDENT;
        departmentField.setDisable(!departmentNeeded);
        academicYearField.setDisable(!yearNeeded);
    }

    /**
     * Optional advanced feature: shows which accounts are signed in right now. The server keeps the
     * live sessions, so this is a read of its session store, not of the database.
     */
    @FXML
    private void onWhoIsOnline() {
        nav.api().getConnectedUsers(this::showOnline, error ->
                Dialogs.networkFailed(nav.window(), error));
    }

    private void showOnline(Response response) {
        if (!response.success()) {
            Dialogs.failed(nav.window(), "Cannot load the connected users", response);
            return;
        }
        List<UserSummary> online = Responses.list(response, ProtocolKeys.USERS, UserSummary.class);
        if (online.isEmpty()) {
            Dialogs.info(nav.window(), "Who is online", "Nobody is signed in right now.");
            return;
        }
        StringBuilder text = new StringBuilder();
        for (UserSummary user : online) {
            text.append(user.fullName()).append(" (").append(user.username()).append(") - ")
                    .append(user.role()).append('\n');
        }
        Dialogs.info(nav.window(), online.size() + " signed in", text.toString());
        nav.setStatus(Responses.message(response));
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        createButton.setDisable(busy);
        updateButton.setDisable(busy);
        deleteButton.setDisable(busy);
        refreshButton.setDisable(busy);
        newButton.setDisable(busy);
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message == null ? "" : message);
        statusLabel.getStyleClass().removeAll("status-info", "status-error");
        statusLabel.getStyleClass().add(error ? "status-error" : "status-info");
    }

    private static boolean needsDepartment(Role role) {
        return role == Role.STUDENT || role == Role.INSTRUCTOR;
    }

    private static String text(TextField field) {
        return field.getText() == null ? "" : field.getText().trim();
    }

    /** One entry of the role filter: a label plus the role it asks for ({@code null} = all). */
    private record RoleFilter(String label, Role role) {

        static List<RoleFilter> all() {
            return List.of(
                    new RoleFilter("All roles", null),
                    new RoleFilter("Students", Role.STUDENT),
                    new RoleFilter("Instructors", Role.INSTRUCTOR),
                    new RoleFilter("Administrators", Role.ADMIN));
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
