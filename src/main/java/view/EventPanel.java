package view;

import entity.Activity;
import entity.City;
import interface_adapter.activity.EventState;
import interface_adapter.activity.EventViewModel;
import interface_adapter.create_activity.CreateActivityController;
import interface_adapter.create_recurring_activity.CreateRecurringActivityController;
import interface_adapter.delete_activity.DeleteActivityController;
import interface_adapter.edit_activity.EditActivityController;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.beans.PropertyChangeEvent;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.Box;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;

/** Collects activity input and renders the shared event model. */
public final class EventPanel extends JPanel {
    private static final String[] DAYS = {
        "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"
    };
    private static final String[] DAY_LABELS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
    private static final String[] CATEGORIES = {Activity.OUTDOOR_LEISURE, Activity.OUTDOOR_SPORT, Activity.INDOOR};

    private final EventViewModel model;
    private final CreateActivityController create;
    private final EditActivityController edit;
    private final DeleteActivityController delete;
    private final CreateRecurringActivityController createRecurring;
    private final JTextField name = PlannerControls.textField("", 0);
    private final JTextField date = PlannerControls.textField("", 0);
    private final JComboBox<String> category = PlannerControls.combo(
            Arrays.stream(CATEGORIES).map(EventState::categoryLabel).toArray(String[]::new));
    private final JComboBox<String> mode = PlannerControls.combo(new String[]{"Flexible time", "Fixed time"});
    private final JComboBox<Object> location = PlannerControls.combo(new Object[0]);
    private final JSpinner start = PlannerControls.spinner(new SpinnerNumberModel(10, 0, 23, 1));
    private final JSpinner end = PlannerControls.spinner(new SpinnerNumberModel(11, 1, 24, 1));
    private final JSpinner duration = PlannerControls.spinner(new SpinnerNumberModel(1, 1, 24, 1));
    private final JCheckBox weekly = PlannerControls.checkBox("Repeat weekly");
    private final JPanel weekdays = new JPanel(new GridLayout(1, DAYS.length));
    private final List<JCheckBox> dayChecks = new ArrayList<>();
    private final JButton save = PlannerControls.primary("Add Task");
    private final JButton cancel = PlannerControls.neutral("Cancel");
    private final JButton editButton = PlannerControls.edit("Edit");
    private final JButton deleteButton = PlannerControls.delete("Delete");
    private final JTextArea feedback = new JTextArea(2, 20);
    private final DefaultListModel<EventState.Item> rows = new DefaultListModel<>();
    private final JList<EventState.Item> tasks = new JList<>(rows);
    private LocalDate selected = LocalDate.now();
    private String editingId;
    private boolean busy;
    private Runnable overlapRetry;

    /** Builds the editor and day list using the four event controllers. */
    public EventPanel(EventViewModel model, CreateActivityController create, EditActivityController edit,
                      DeleteActivityController delete, CreateRecurringActivityController createRecurring) {
        super(new BorderLayout());
        this.model = model;
        this.create = create;
        this.edit = edit;
        this.delete = delete;
        this.createRecurring = createRecurring;

        setOpaque(false);
        JPanel surface = PlannerStyle.column(Color.WHITE, 20);
        surface.add(PlannerStyle.label("To-Do List", 22, PlannerStyle.INK, true));
        surface.add(Box.createVerticalStrut(8));
        surface.add(field("Task name", name));
        surface.add(pair(field("Activity type", category), field("Scheduling", mode)));
        JPanel fixed = pair(field("Start hour", start), field("End hour", end));
        JPanel flexible = field("Duration (hours)", duration);
        surface.add(fixed);
        surface.add(flexible);
        mode.addActionListener(event -> {
            fixed.setVisible(mode.getSelectedIndex() == 1);
            flexible.setVisible(mode.getSelectedIndex() == 0);
        });
        fixed.setVisible(false);

        location.addItem("No location");
        for (City city : City.values()) {
            location.addItem(city);
        }
        date.setToolTipText("YYYY-MM-DD");
        date.getAccessibleContext().setAccessibleDescription("Enter the activity date as YYYY-MM-DD");
        JPanel dateField = field("Activity date", date);
        surface.add(pair(dateField, field("Location (optional)", location)));
        weekly.setOpaque(false);
        weekly.setAlignmentX(LEFT_ALIGNMENT);
        surface.add(weekly);
        weekdays.setOpaque(false);
        weekdays.setAlignmentX(LEFT_ALIGNMENT);
        for (String day : DAY_LABELS) {
            JCheckBox box = PlannerControls.checkBox(day);
            box.setOpaque(false);
            dayChecks.add(box);
            weekdays.add(box);
        }
        surface.add(weekdays);
        javax.swing.JLabel weeklyNote = PlannerStyle.label(
                "Repeats every week on the selected days.",
                11, PlannerStyle.MUTED, false);
        weeklyNote.setVisible(false);
        surface.add(weeklyNote);
        weekly.addItemListener(event -> {
            weekdays.setVisible(weekly.isSelected());
            weeklyNote.setVisible(weekly.isSelected());
            date.setEnabled(!weekly.isSelected());
        });
        weekdays.setVisible(false);
        surface.add(buttons(save, cancel));
        feedback.setEditable(false);
        feedback.setOpaque(false);
        feedback.setLineWrap(true);
        feedback.setWrapStyleWord(true);
        feedback.setAlignmentX(LEFT_ALIGNMENT);
        feedback.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        surface.add(feedback);

        surface.add(PlannerStyle.label("Tasks for This Day", 16, PlannerStyle.INK, true));
        tasks.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tasks.setVisibleRowCount(4);
        PlannerControls.styleList(tasks);
        JScrollPane taskList = PlannerStyle.scroll(tasks);
        taskList.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        surface.add(taskList);
        surface.add(buttons(editButton, deleteButton));
        add(PlannerStyle.verticalScroll(surface));
        // Reserve room for the widest fixed row (seven weekday checkboxes), padding and the scrollbar.
        int dayWidth = dayChecks.stream().mapToInt(box -> box.getPreferredSize().width).max().orElse(0);
        setMinimumSize(new Dimension(Math.max(380, dayWidth * DAYS.length + 54), 0));

        save.addActionListener(event -> submit());
        cancel.addActionListener(event -> {
            clearEditor();
            model.cancelEdit();
        });
        editButton.addActionListener(event -> {
            EventState.Item item = tasks.getSelectedValue();
            if (item != null) {
                edit.load(item.id);
            }
        });
        deleteButton.addActionListener(event -> {
            EventState.Item item = tasks.getSelectedValue();
            if (item != null) {
                delete.submit(item.id, false);
            }
        });
        tasks.addListSelectionListener(event -> updateActions());
        model.addPropertyChangeListener(this::onModelChange);
        clearEditor();
        model.selectDate(selected);
    }

    void selectDay(LocalDate day) {
        if (!selected.equals(day)) {
            selected = day;
            clearEditor();
            model.selectDate(day);
        }
    }

    void setBusy(boolean busy) {
        this.busy = busy;
        updateActions();
    }

    private void updateActions() {
        boolean available = !busy && !model.isLoading();
        save.setEnabled(available);
        boolean selectedTask = available && tasks.getSelectedValue() != null;
        editButton.setEnabled(selectedTask);
        deleteButton.setEnabled(selectedTask);
    }

    private JPanel field(String title, JComponent input) {
        JPanel panel = PlannerStyle.column(Color.WHITE, 0);
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 0, 5, 0));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, PlannerControls.HEIGHT + 25));
        javax.swing.JLabel label = PlannerStyle.label(title, 13, PlannerStyle.INK, true);
        label.setLabelFor(input);
        input.setAlignmentX(LEFT_ALIGNMENT);
        panel.add(label);
        input.setMaximumSize(new Dimension(Integer.MAX_VALUE, PlannerControls.HEIGHT));
        panel.add(input);
        return panel;
    }

    private JPanel pair(Component first, Component second) {
        JPanel panel = new JPanel(new GridLayout(1, 2, 9, 0));
        panel.setOpaque(false);
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, PlannerControls.HEIGHT + 25));
        panel.add(first);
        panel.add(second);
        return panel;
    }

    private JPanel buttons(JButton first, JButton second) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 4));
        panel.setOpaque(false);
        panel.setAlignmentX(LEFT_ALIGNMENT);
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, PlannerControls.HEIGHT + 10));
        panel.add(first);
        panel.add(second);
        return panel;
    }

    private void submit() {
        List<String> days = new ArrayList<>();
        if (weekly.isSelected()) {
            for (int index = 0; index < DAYS.length; index++) {
                if (dayChecks.get(index).isSelected()) {
                    days.add(DAYS[index]);
                }
            }

        }
        String eventDate;
        try {
            eventDate = weekly.isSelected() ? "" : LocalDate.parse(date.getText().trim()).toString();
            if (mode.getSelectedIndex() == 1) {
                start.commitEdit();
                end.commitEdit();
            } else {
                duration.commitEdit();
            }
        } catch (DateTimeParseException exception) {
            showMessage("Enter the activity date as YYYY-MM-DD.", true);
            return;
        } catch (java.text.ParseException exception) {
            showMessage("Enter whole hours within the displayed range.", true);
            return;
        }
        Object place = location.getSelectedItem();
        EventState.Item draft = new EventState.Item(editingId, name.getText(), CATEGORIES[category.getSelectedIndex()],
                mode.getSelectedIndex() == 1, (Integer) start.getValue(), (Integer) end.getValue(),
                (Integer) duration.getValue(), eventDate, place instanceof City ? (City) place : null, days);
        try {
            if (draft.id != null) {
                overlapRetry = () -> edit.submit(draft, true);
                edit.submit(draft, false);
            } else if (weekly.isSelected()) {
                overlapRetry = () -> createRecurring.submit(draft, true);
                createRecurring.submit(draft, false);
            } else {
                overlapRetry = () -> create.submit(draft, true);
                create.submit(draft, false);
            }
        } finally {
            overlapRetry = null;
        }
    }

    private void onModelChange(PropertyChangeEvent event) {
        if (EventViewModel.OVERLAP.equals(event.getPropertyName())) {
            Runnable retry = overlapRetry;
            if (retry != null && PlannerControls.confirm(this, "Time conflict", (String) event.getNewValue(), false)) {
                retry.run();
            }
        } else if (EventViewModel.DELETE.equals(event.getPropertyName())) {
            if (PlannerControls.confirm(this, "Delete activity", (String) event.getNewValue(), true)) {
                delete.submit((String) event.getOldValue(), true);
            }
        } else {
            EventState state = model.getState();
            if (state.getEditor() != null && !state.isError()) {
                loadEditor(state.getEditor());
            } else if (state.isChanged() && model.isLoading()) {
                clearEditor();
            }
            renderRows();
            String message = state.getMessage();
            if (model.isLoading()) {
                message += (message.isEmpty() ? "" : " ") + "Loading activities…";
            }
            showMessage(message, state.isError());
            updateActions();
        }
    }

    private void showMessage(String text, boolean error) {
        feedback.setForeground(error ? new Color(0x96341F) : PlannerStyle.MUTED);
        feedback.setText(text);
    }

    private void clearEditor() {
        editingId = null;
        name.setText("");
        date.setText(selected.toString());
        category.setSelectedIndex(0);
        mode.setSelectedIndex(0);
        location.setSelectedIndex(0);
        start.setValue(10);
        end.setValue(11);
        duration.setValue(1);
        weekly.setSelected(false);
        weekly.setEnabled(true);
        dayChecks.forEach(box -> box.setSelected(false));
        save.setText("Add Task");
        cancel.setVisible(false);
        showMessage("", false);
    }

    private void loadEditor(EventState.Item item) {
        editingId = item.id;
        name.setText(item.name);
        mode.setSelectedIndex(item.fixed ? 1 : 0);
        location.setSelectedItem(item.city == null ? "No location" : item.city);
        date.setText(item.date);
        weekly.setSelected(!item.days.isEmpty());
        weekly.setEnabled(false);
        for (int index = 0; index < DAYS.length; index++) {
            dayChecks.get(index).setSelected(item.days.contains(DAYS[index]));
        }
        for (int index = 0; index < CATEGORIES.length; index++) {
            if (CATEGORIES[index].equals(item.category)) {
                category.setSelectedIndex(index);
            }
        }
        if (item.fixed) {
            start.setValue(item.start);
            end.setValue(item.end);
        } else {
            duration.setValue(item.duration);
        }
        save.setText("Save Changes");
        cancel.setVisible(true);
        name.requestFocusInWindow();
    }

    private void renderRows() {
        rows.clear();
        model.getState().getItems().forEach(rows::addElement);
    }
}
