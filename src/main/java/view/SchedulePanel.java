package view;

import entity.Activity;
import entity.DailySchedule;
import entity.ScheduledActivity;
import entity.UnscheduledActivity;
import interface_adapter.activity.EventState;
import interface_adapter.schedule.ScheduleState;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;

/** Renders assigned times and unscheduled reasons returned by UC8. */
public final class SchedulePanel extends JPanel {
    private final JLabel date = PlannerStyle.label("", 13, PlannerStyle.MUTED, false);
    private final JTextArea status = new JTextArea(3, 20);
    private final JPanel timeline = PlannerStyle.column(Color.WHITE, 0);
    private final JButton generate = PlannerControls.primary("Generate Schedule");

    /** Builds the schedule timeline panel. */
    public SchedulePanel() {
        super(new BorderLayout());
        setOpaque(false);
        final JPanel surface = PlannerStyle.column(Color.WHITE, 20);
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel title = PlannerStyle.column(Color.WHITE, 0);
        title.add(PlannerStyle.label("Daily Schedule", 22, PlannerStyle.INK, true));
        title.add(date);
        header.add(title, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(generate);
        header.add(actions, BorderLayout.EAST);
        header.setAlignmentX(LEFT_ALIGNMENT);
        header.setMaximumSize(new Dimension(Integer.MAX_VALUE, 55));
        surface.add(header);
        surface.add(Box.createVerticalStrut(10));
        status.setFont(date.getFont());
        status.setForeground(PlannerStyle.MUTED);
        status.setEditable(false);
        status.setOpaque(false);
        status.setLineWrap(true);
        status.setWrapStyleWord(true);
        status.setAlignmentX(LEFT_ALIGNMENT);
        status.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        surface.add(status);
        surface.add(Box.createVerticalStrut(9));
        JScrollPane timelineScroll = PlannerStyle.verticalScroll(timeline);
        timelineScroll.getViewport().setBackground(Color.WHITE);
        surface.add(timelineScroll);
        add(surface);
    }

    void onGenerate(Runnable action) {
        generate.addActionListener(event -> action.run());
    }

    void setBusy(boolean busy) {
        generate.setEnabled(!busy);
    }

    void reset(LocalDate day, String message) {
        date.setText(day.toString());
        status.setText(message);
        timeline.removeAll();
        refresh();
    }

    void showSchedule(ScheduleState state) {
        DailySchedule schedule = state.getDailySchedule();
        if (schedule == null) {
            return;
        }
        timeline.removeAll();
        int scheduled = schedule.getScheduledActivities().size();
        int unscheduled = schedule.getUnscheduledActivities().size();
        String summary = scheduled + " scheduled  ·  " + unscheduled + " unscheduled";
        String warning = state.getWarningMessage();
        if (warning != null) {
            summary += "\n" + warning;
        }
        if (state.isWeatherAvailable()) {
            summary += "\nDaily suitability " + state.getSuitabilityScore() + "/100 · "
                    + (state.isSuitableForOutdoor() ? "Outdoor suitable" : "Indoor recommended");
        }
        status.setText(summary);
        if (scheduled == 0 && unscheduled == 0) {
            timeline.add(PlannerStyle.label("No activities for this day.", 14, PlannerStyle.MUTED, false));
        }
        for (ScheduledActivity slot : schedule.getScheduledActivities()) {
            final Activity activity = slot.getActivity();
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
            JLabel time = PlannerStyle.label(String.format("%02d:00–%02d:00",
                    slot.getStartHour(), slot.getEndHour()), 14, PlannerStyle.INK, true);
            time.setPreferredSize(new Dimension(101, 30));
            row.add(time, BorderLayout.WEST);
            JPanel card = PlannerStyle.column(activity.isFixed() ? PlannerStyle.PAGE : PlannerStyle.MINT, 10);
            JLabel name = PlannerStyle.label(activity.getName(), 15, PlannerStyle.INK, true);
            name.setToolTipText(activity.getName());
            card.add(name);
            String detail = activity.isFixed() ? "Fixed time" : "Suggested time";
            detail += "  ·  " + EventState.categoryLabel(activity.getCategory());
            if (activity.getCity() != null) {
                detail += "  ·  " + activity.getCity().getDisplayName();
            }
            card.add(PlannerStyle.label(detail, 12, PlannerStyle.MUTED, false));
            row.add(card, BorderLayout.CENTER);
            timeline.add(row);
            timeline.add(Box.createVerticalStrut(8));
        }
        if (!schedule.getUnscheduledActivities().isEmpty()) {
            JPanel list = PlannerStyle.column(PlannerStyle.AMBER, 12);
            list.setAlignmentX(LEFT_ALIGNMENT);
            list.add(PlannerStyle.label("Unscheduled Tasks", 15, PlannerStyle.INK, true));
            for (UnscheduledActivity item : schedule.getUnscheduledActivities()) {
                Activity activity = item.getActivity();
                String place = activity.getCity() == null ? "" : "  ·  " + activity.getCity().getDisplayName();
                JTextArea reason = new JTextArea(activity.getName() + "  ·  "
                        + EventState.categoryLabel(activity.getCategory()) + place + "\n" + item.getReason());
                reason.setFont(status.getFont());
                reason.setAlignmentX(LEFT_ALIGNMENT);
                reason.setOpaque(false);
                reason.setEditable(false);
                reason.setLineWrap(true);
                reason.setWrapStyleWord(true);
                reason.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));
                list.add(reason);
            }
            timeline.add(list);
        }
        refresh();
    }

    private void refresh() {
        timeline.revalidate();
        timeline.repaint();
    }
}
