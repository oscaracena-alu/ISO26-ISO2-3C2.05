package es.uclm.esi.iso2.c5.cliente.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.Locale;

/**
 * Selector visual de fecha y hora (sin segundos) en Swing puro con popup de calendario
 * mensual y desplegables de hora/minuto, coherente con UiTheme.
 */
public class DateTimePicker extends JPanel {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter ISO_NO_SECONDS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final Locale ES_LOCALE = Locale.forLanguageTag("es-ES");

    private final JTextField dateField = new JTextField(10);
    private final JButton calendarButton = RoundedButton.lightBlue("",
            new MaterialIcon("calendar_month", 18, UiTheme.PRIMARY));
    private final JComboBox<String> hourCombo = new JComboBox<>();
    private final JComboBox<String> minuteCombo = new JComboBox<>();

    private LocalDate selectedDate;
    private YearMonth displayedMonth;

    public DateTimePicker() {
        super(new FlowLayout(FlowLayout.LEFT, 6, 0));
        setOpaque(false);

        for (int h = 0; h < 24; h++) {
            hourCombo.addItem(String.format("%02d", h));
        }
        for (int m = 0; m < 60; m++) {
            minuteCombo.addItem(String.format("%02d", m));
        }

        dateField.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
        dateField.setForeground(UiTheme.TEXT);
        dateField.setBackground(Color.WHITE);
        dateField.setPreferredSize(new Dimension(112, 38));
        dateField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        calendarButton.setPreferredSize(new Dimension(38, 38));
        calendarButton.setToolTipText("Elegir fecha en calendario");
        calendarButton.addActionListener(e -> showCalendarPopup());

        styleCombo(hourCombo);
        styleCombo(minuteCombo);

        JLabel sep = new JLabel(":");
        sep.setFont(UiTheme.FONT_BOLD.deriveFont(14f));
        sep.setForeground(UiTheme.TEXT_MUTED);

        add(dateField);
        add(calendarButton);
        add(hourCombo);
        add(sep);
        add(minuteCombo);

        setDateTime(LocalDateTime.now());
    }

    private void styleCombo(JComboBox<String> combo) {
        combo.setFont(UiTheme.FONT_BASE.deriveFont(13.5f));
        combo.setForeground(UiTheme.TEXT);
        combo.setBackground(Color.WHITE);
        combo.setPrototypeDisplayValue("00");
        combo.setPreferredSize(new Dimension(78, 38));
        combo.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
    }

    public void setDateTime(LocalDateTime dateTime) {
        LocalDateTime dt = dateTime != null ? dateTime : LocalDateTime.now();
        this.selectedDate = dt.toLocalDate();
        this.displayedMonth = YearMonth.from(selectedDate);
        dateField.setText(selectedDate.format(DATE_FMT));
        hourCombo.setSelectedIndex(dt.getHour());
        minuteCombo.setSelectedIndex(dt.getMinute());
    }

    public String getIsoDateTime() {
        String dateText = dateField.getText() == null ? "" : dateField.getText().trim();
        try {
            LocalDate d = LocalDate.parse(dateText, DATE_FMT);
            int h = hourCombo.getSelectedIndex();
            int m = minuteCombo.getSelectedIndex();
            return LocalDateTime.of(d, LocalTime.of(h, m)).format(ISO_NO_SECONDS);
        } catch (DateTimeParseException ex) {
            return dateText;
        }
    }

    private void showCalendarPopup() {
        try {
            selectedDate = LocalDate.parse(dateField.getText().trim(), DATE_FMT);
            displayedMonth = YearMonth.from(selectedDate);
        } catch (DateTimeParseException ignored) {
            if (selectedDate == null) {
                selectedDate = LocalDate.now();
            }
            displayedMonth = YearMonth.from(selectedDate);
        }

        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        popup.setBackground(Color.WHITE);

        JPanel container = new JPanel(new BorderLayout(0, 8));
        container.setBackground(Color.WHITE);
        container.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel monthLabel = new JLabel("", SwingConstants.CENTER);
        monthLabel.setFont(UiTheme.FONT_LABEL);
        monthLabel.setForeground(UiTheme.TEXT);

        JButton prevBtn = new JButton("‹");
        JButton nextBtn = new JButton("›");
        styleNavBtn(prevBtn);
        styleNavBtn(nextBtn);

        JPanel nav = new JPanel(new BorderLayout());
        nav.setOpaque(false);
        nav.add(prevBtn, BorderLayout.WEST);
        nav.add(monthLabel, BorderLayout.CENTER);
        nav.add(nextBtn, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(0, 7, 4, 4));
        grid.setOpaque(false);

        Runnable refreshGrid = () -> {
            grid.removeAll();
            String monthName = displayedMonth.getMonth().getDisplayName(TextStyle.FULL, ES_LOCALE);
            monthLabel.setText(Character.toUpperCase(monthName.charAt(0))
                    + monthName.substring(1) + " " + displayedMonth.getYear());

            String[] days = {"L", "M", "X", "J", "V", "S", "D"};
            for (String d : days) {
                JLabel lbl = new JLabel(d, SwingConstants.CENTER);
                lbl.setFont(UiTheme.FONT_SMALL);
                lbl.setForeground(UiTheme.TEXT_MUTED);
                grid.add(lbl);
            }

            LocalDate first = displayedMonth.atDay(1);
            int offset = first.getDayOfWeek().getValue() - 1;
            for (int i = 0; i < offset; i++) {
                grid.add(new JLabel(""));
            }

            int length = displayedMonth.lengthOfMonth();
            for (int day = 1; day <= length; day++) {
                LocalDate date = displayedMonth.atDay(day);
                JButton dayBtn = new JButton(String.valueOf(day));
                dayBtn.setFont(UiTheme.FONT_SMALL);
                dayBtn.setFocusPainted(false);
                dayBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                dayBtn.setPreferredSize(new Dimension(32, 28));
                dayBtn.setMargin(new java.awt.Insets(2, 2, 2, 2));

                if (date.equals(selectedDate)) {
                    dayBtn.setBackground(UiTheme.PRIMARY);
                    dayBtn.setForeground(Color.WHITE);
                    dayBtn.setBorder(BorderFactory.createLineBorder(UiTheme.PRIMARY));
                } else {
                    dayBtn.setBackground(Color.WHITE);
                    dayBtn.setForeground(UiTheme.TEXT);
                    dayBtn.setBorder(BorderFactory.createLineBorder(new Color(0xE2E8F0)));
                }

                dayBtn.addActionListener(ev -> {
                    selectedDate = date;
                    dateField.setText(date.format(DATE_FMT));
                    popup.setVisible(false);
                });
                grid.add(dayBtn);
            }
            grid.revalidate();
            grid.repaint();
            popup.pack();
        };

        prevBtn.addActionListener(e -> {
            displayedMonth = displayedMonth.minusMonths(1);
            refreshGrid.run();
        });
        nextBtn.addActionListener(e -> {
            displayedMonth = displayedMonth.plusMonths(1);
            refreshGrid.run();
        });

        refreshGrid.run();
        container.add(nav, BorderLayout.NORTH);
        container.add(grid, BorderLayout.CENTER);
        popup.add(container);
        popup.show(dateField, 0, dateField.getHeight() + 4);
    }

    private void styleNavBtn(JButton btn) {
        btn.setFont(UiTheme.FONT_BOLD.deriveFont(15f));
        btn.setForeground(UiTheme.PRIMARY);
        btn.setBackground(new Color(0xE0F2FE));
        btn.setBorder(BorderFactory.createEmptyBorder(2, 10, 2, 10));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
}
