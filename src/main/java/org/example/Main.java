import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.io.*;
import java.util.Calendar;

public class TodoListApp extends JFrame {
    private ArrayList<TodoTask> tasks;
    private JTable table;
    private TodoTableModel tableModel;
    private static final Color BASE_COLOR = new Color(0xA7, 0x81, 0xEF);
    private static final String DATA_FILE = "todo_tasks.dat";

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TodoListApp app = new TodoListApp();
            app.setVisible(true);
        });
    }

    public TodoListApp() {
        setTitle("Todo Liste");
        setSize(1000, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        tasks = new ArrayList<>();
        loadTasks();
        initComponents();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveTasks();
            }
        });
    }

    private void loadTasks() {
        File file = new File(DATA_FILE);
        if (!file.exists()) {
            return;
        }

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            tasks = (ArrayList<TodoTask>) ois.readObject();
            System.out.println("Aufgaben geladen: " + tasks.size() + " Einträge");
        } catch (Exception e) {
            System.err.println("Fehler beim Laden: " + e.getMessage());
            tasks = new ArrayList<>();
        }
    }

    private void saveTasks() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(DATA_FILE))) {
            oos.writeObject(tasks);
            System.out.println("Aufgaben gespeichert: " + tasks.size() + " Einträge");
        } catch (Exception e) {
            System.err.println("Fehler beim Speichern: " + e.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Fehler beim Speichern der Aufgaben: " + e.getMessage(),
                    "Speicherfehler", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void initComponents() {
        setLayout(new BorderLayout(10, 10));

        tableModel = new TodoTableModel(tasks);
        table = new JTable(tableModel);
        table.setRowHeight(40);
        table.setFont(new Font("SansSerif", Font.PLAIN, 14));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 14));

        table.setDefaultRenderer(Object.class, new TodoCellRenderer());

        // Checkbox-Spalte für Status
        table.getColumnModel().getColumn(0).setCellRenderer(new CheckboxRenderer());
        table.getColumnModel().getColumn(0).setCellEditor(new CheckboxEditor(new JCheckBox()));

        table.getColumnModel().getColumn(0).setPreferredWidth(30);  // Checkbox
        table.getColumnModel().getColumn(1).setPreferredWidth(50);  // Priorität
        table.getColumnModel().getColumn(2).setPreferredWidth(200); // Aufgabe
        table.getColumnModel().getColumn(3).setPreferredWidth(80);  // Stimmung
        table.getColumnModel().getColumn(4).setPreferredWidth(150); // Erstellt
        table.getColumnModel().getColumn(5).setPreferredWidth(150); // Deadline

        // Listener für Checkbox-Änderungen
        table.getModel().addTableModelListener(e -> {
            if (e.getColumn() == 0) {
                saveTasks();
            }
        });

        JScrollPane scrollPane = new JScrollPane(table);
        add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));

        JButton addButton = new JButton("Neue Aufgabe");
        addButton.addActionListener(e -> addTask());

        JButton deleteButton = new JButton("Löschen");
        deleteButton.addActionListener(e -> deleteTask());

        JButton upButton = new JButton("▲ Nach oben");
        upButton.addActionListener(e -> moveTask(-1));

        JButton downButton = new JButton("▼ Nach unten");
        downButton.addActionListener(e -> moveTask(1));

        JButton editButton = new JButton("Bearbeiten");
        editButton.addActionListener(e -> editTask());

        JButton saveButton = new JButton("💾 Speichern");
        saveButton.addActionListener(e -> {
            saveTasks();
            JOptionPane.showMessageDialog(this, "Aufgaben gespeichert!");
        });

        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(upButton);
        buttonPanel.add(downButton);
        buttonPanel.add(saveButton);

        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void addTask() {
        TaskDialog dialog = new TaskDialog(this, "Neue Aufgabe", null);
        dialog.setVisible(true);

        TodoTask newTask = dialog.getTask();
        if (newTask != null) {
            tasks.add(newTask);
            tableModel.fireTableDataChanged();
            saveTasks();
        }
    }

    private void editTask() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Bitte wählen Sie eine Aufgabe aus.");
            return;
        }

        TodoTask task = tasks.get(selectedRow);
        TaskDialog dialog = new TaskDialog(this, "Aufgabe bearbeiten", task);
        dialog.setVisible(true);

        if (dialog.getTask() != null) {
            tableModel.fireTableRowsUpdated(selectedRow, selectedRow);
            saveTasks();
        }
    }

    private void deleteTask() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Bitte wählen Sie eine Aufgabe aus.");
            return;
        }

        tasks.remove(selectedRow);
        tableModel.fireTableDataChanged();
        saveTasks();
    }

    private void moveTask(int direction) {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Bitte wählen Sie eine Aufgabe aus.");
            return;
        }

        int newRow = selectedRow + direction;
        if (newRow < 0 || newRow >= tasks.size()) {
            return;
        }

        TodoTask temp = tasks.get(selectedRow);
        tasks.set(selectedRow, tasks.get(newRow));
        tasks.set(newRow, temp);

        tableModel.fireTableDataChanged();
        table.setRowSelectionInterval(newRow, newRow);
        saveTasks();
    }
}

class TodoTask implements Serializable {
    private static final long serialVersionUID = 1L;

    private String description;
    private TaskStatus status;
    private Mood mood;
    private LocalDateTime createdAt;
    private LocalDateTime deadline;

    public TodoTask(String description, Mood mood, LocalDateTime deadline) {
        this.description = description;
        this.status = TaskStatus.TODO;
        this.mood = mood;
        this.createdAt = LocalDateTime.now();
        this.deadline = deadline;
    }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }

    public Mood getMood() { return mood; }
    public void setMood(Mood mood) { this.mood = mood; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }
}

enum TaskStatus {
    TODO("Offen"),
    HALF_DONE("Halb erledigt"),
    DONE("Erledigt");

    private String display;
    TaskStatus(String display) { this.display = display; }
    public String toString() { return display; }
}

enum Mood {
    HAPPY("😊 Gut gelaunt"),
    NEUTRAL("😐 Neutral"),
    SAD("😔 Schlecht gelaunt");

    private String display;
    Mood(String display) { this.display = display; }
    public String toString() { return display; }
}

class TodoTableModel extends AbstractTableModel {
    private ArrayList<TodoTask> tasks;
    private String[] columnNames = {"✓", "Priorität", "Aufgabe", "Stimmung", "Erstellt am", "Deadline"};
    private DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public TodoTableModel(ArrayList<TodoTask> tasks) {
        this.tasks = tasks;
    }

    public int getRowCount() { return tasks.size(); }
    public int getColumnCount() { return columnNames.length; }
    public String getColumnName(int col) { return columnNames[col]; }

    public boolean isCellEditable(int row, int col) {
        return col == 0; // Nur Checkbox editierbar
    }

    public Class<?> getColumnClass(int col) {
        return col == 0 ? TaskStatus.class : Object.class;
    }

    public Object getValueAt(int row, int col) {
        TodoTask task = tasks.get(row);
        switch (col) {
            case 0: return task.getStatus();
            case 1: return row + 1;
            case 2: return task.getDescription();
            case 3: return task.getMood();
            case 4: return task.getCreatedAt().format(formatter);
            case 5: return task.getDeadline() != null ? task.getDeadline().format(formatter) : "-";
            default: return null;
        }
    }

    public void setValueAt(Object value, int row, int col) {
        if (col == 0 && value instanceof TaskStatus) {
            tasks.get(row).setStatus((TaskStatus) value);
            fireTableCellUpdated(row, col);
        }
    }
}

class CheckboxRenderer extends JPanel implements TableCellRenderer {
    private JCheckBox fullCheckbox;
    private JCheckBox halfCheckbox;

    public CheckboxRenderer() {
        setLayout(new FlowLayout(FlowLayout.CENTER, 2, 0));
        fullCheckbox = new JCheckBox();
        halfCheckbox = new JCheckBox();
        add(halfCheckbox);
        add(fullCheckbox);
    }

    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus, int row, int column) {
        TaskStatus status = (TaskStatus) value;

        halfCheckbox.setSelected(status == TaskStatus.HALF_DONE || status == TaskStatus.DONE);
        fullCheckbox.setSelected(status == TaskStatus.DONE);

        if (!isSelected) {
            int totalRows = table.getRowCount();
            float opacity = 1.0f - (row / (float) totalRows * 0.7f);
            int alpha = (int) (255 * opacity);
            Color bgColor = new Color(0xA7, 0x81, 0xEF, alpha);
            setBackground(bgColor);
            halfCheckbox.setBackground(bgColor);
            fullCheckbox.setBackground(bgColor);
        } else {
            setBackground(table.getSelectionBackground());
            halfCheckbox.setBackground(table.getSelectionBackground());
            fullCheckbox.setBackground(table.getSelectionBackground());
        }

        return this;
    }
}

class CheckboxEditor extends AbstractCellEditor implements TableCellEditor {
    private JPanel panel;
    private JCheckBox fullCheckbox;
    private JCheckBox halfCheckbox;
    private TaskStatus currentStatus;

    public CheckboxEditor(JCheckBox checkBox) {
        panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 2, 0));
        fullCheckbox = new JCheckBox();
        halfCheckbox = new JCheckBox();

        halfCheckbox.addActionListener(e -> {
            if (halfCheckbox.isSelected()) {
                currentStatus = TaskStatus.HALF_DONE;
                fullCheckbox.setSelected(false);
            } else {
                currentStatus = TaskStatus.TODO;
                fullCheckbox.setSelected(false);
            }
            fireEditingStopped();
        });

        fullCheckbox.addActionListener(e -> {
            if (fullCheckbox.isSelected()) {
                currentStatus = TaskStatus.DONE;
                halfCheckbox.setSelected(true);
            } else {
                currentStatus = halfCheckbox.isSelected() ? TaskStatus.HALF_DONE : TaskStatus.TODO;
            }
            fireEditingStopped();
        });

        panel.add(halfCheckbox);
        panel.add(fullCheckbox);
    }

    public Component getTableCellEditorComponent(JTable table, Object value,
                                                 boolean isSelected, int row, int column) {
        currentStatus = (TaskStatus) value;

        halfCheckbox.setSelected(currentStatus == TaskStatus.HALF_DONE || currentStatus == TaskStatus.DONE);
        fullCheckbox.setSelected(currentStatus == TaskStatus.DONE);

        int totalRows = table.getRowCount();
        float opacity = 1.0f - (row / (float) totalRows * 0.7f);
        int alpha = (int) (255 * opacity);
        Color bgColor = new Color(0xA7, 0x81, 0xEF, alpha);
        panel.setBackground(bgColor);
        halfCheckbox.setBackground(bgColor);
        fullCheckbox.setBackground(bgColor);

        return panel;
    }

    public Object getCellEditorValue() {
        return currentStatus;
    }
}

class TodoCellRenderer extends DefaultTableCellRenderer {
    private static final Color BASE_COLOR = new Color(0xA7, 0x81, 0xEF);

    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus, int row, int column) {
        Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

        if (!isSelected && column != 0) {
            int totalRows = table.getRowCount();
            float opacity = 1.0f - (row / (float) totalRows * 0.7f);
            int alpha = (int) (255 * opacity);
            Color bgColor = new Color(BASE_COLOR.getRed(), BASE_COLOR.getGreen(),
                    BASE_COLOR.getBlue(), alpha);
            c.setBackground(bgColor);
            c.setForeground(Color.BLACK);
        }

        setHorizontalAlignment(column == 1 ? SwingConstants.CENTER : SwingConstants.LEFT);

        return c;
    }
}

class TaskDialog extends JDialog {
    private JTextField descriptionField;
    private JComboBox<Mood> moodCombo;
    private JSpinner dateSpinner;
    private JSpinner timeSpinner;
    private TodoTask task;
    private boolean confirmed = false;

    public TaskDialog(JFrame parent, String title, TodoTask existingTask) {
        super(parent, title, true);
        this.task = existingTask;

        setSize(550, 300);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        JPanel formPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        formPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));

        // Aufgabe
        formPanel.add(new JLabel("Aufgabe:"));
        descriptionField = new JTextField(existingTask != null ? existingTask.getDescription() : "");
        formPanel.add(descriptionField);

        // Stimmung
        formPanel.add(new JLabel("Stimmung:"));
        moodCombo = new JComboBox<>(Mood.values());
        if (existingTask != null) moodCombo.setSelectedItem(existingTask.getMood());
        formPanel.add(moodCombo);

        // Deadline Datum
        formPanel.add(new JLabel("Deadline Datum:"));
        SpinnerDateModel dateModel = new SpinnerDateModel();
        dateSpinner = new JSpinner(dateModel);
        JSpinner.DateEditor dateEditor = new JSpinner.DateEditor(dateSpinner, "dd.MM.yyyy");
        dateSpinner.setEditor(dateEditor);

        if (existingTask != null && existingTask.getDeadline() != null) {
            Calendar cal = Calendar.getInstance();
            cal.set(existingTask.getDeadline().getYear(),
                    existingTask.getDeadline().getMonthValue() - 1,
                    existingTask.getDeadline().getDayOfMonth());
            dateSpinner.setValue(cal.getTime());
        }
        formPanel.add(dateSpinner);

        // Deadline Uhrzeit
        formPanel.add(new JLabel("Deadline Uhrzeit:"));
        SpinnerDateModel timeModel = new SpinnerDateModel();
        timeSpinner = new JSpinner(timeModel);
        JSpinner.DateEditor timeEditor = new JSpinner.DateEditor(timeSpinner, "HH:mm");
        timeSpinner.setEditor(timeEditor);

        if (existingTask != null && existingTask.getDeadline() != null) {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, existingTask.getDeadline().getHour());
            cal.set(Calendar.MINUTE, existingTask.getDeadline().getMinute());
            timeSpinner.setValue(cal.getTime());
        }
        formPanel.add(timeSpinner);

        add(formPanel, BorderLayout.CENTER);

        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton okButton = new JButton("OK");
        okButton.addActionListener(e -> {
            if (descriptionField.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Bitte geben Sie eine Aufgabe ein.");
                return;
            }
            confirmed = true;
            dispose();
        });

        JButton cancelButton = new JButton("Abbrechen");
        cancelButton.addActionListener(e -> dispose());

        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    public TodoTask getTask() {
        if (!confirmed) return null;

        Calendar dateCal = Calendar.getInstance();
        dateCal.setTime((java.util.Date) dateSpinner.getValue());

        Calendar timeCal = Calendar.getInstance();
        timeCal.setTime((java.util.Date) timeSpinner.getValue());

        LocalDateTime deadline = LocalDateTime.of(
                dateCal.get(Calendar.YEAR),
                dateCal.get(Calendar.MONTH) + 1,
                dateCal.get(Calendar.DAY_OF_MONTH),
                timeCal.get(Calendar.HOUR_OF_DAY),
                timeCal.get(Calendar.MINUTE)
        );

        if (task != null) {
            task.setDescription(descriptionField.getText());
            task.setMood((Mood) moodCombo.getSelectedItem());
            task.setDeadline(deadline);
            return task;
        } else {
            return new TodoTask(
                    descriptionField.getText(),
                    (Mood) moodCombo.getSelectedItem(),
                    deadline
            );
        }
    }
}