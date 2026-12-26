package io.github.gperezvan.taskswidget;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The numbers that the widget shows, worked out from the rows of the script: "MM-dd", new, done. */
final class Week {
    static final class Day {
        final LocalDate date;
        final int fresh, done;

        Day(LocalDate date, int fresh, int done) {
            this.date = date;
            this.fresh = fresh;
            this.done = done;
        }
    }

    final List<Day> days = new ArrayList<>();
    final LocalDate today;
    int done, fresh, usual, top = 1;
    Day last, best;

    Week(List<String[]> rows, LocalDate today) {
        this.today = today;
        for (String[] r : rows) days.add(new Day(dateOf(r[0], today), Integer.parseInt(r[1]), Integer.parseInt(r[2])));
        for (Day d : days) {
            done += d.done;
            fresh += d.fresh;
            top = Math.max(top, Math.max(d.done, d.fresh));
            if (best == null || d.done >= best.done) best = d;
            last = d;
        }
        if (days.size() > 1) usual = Math.round((done - last.done) / (float) (days.size() - 1));
    }

    /** The script sends no year: a date more than a week ahead belongs to last year. */
    static LocalDate dateOf(String monthDay, LocalDate today) {
        String[] p = monthDay.split("-");
        int month = Integer.parseInt(p[0]), day = Integer.parseInt(p[1]);
        try {
            LocalDate d = LocalDate.of(today.getYear(), month, day);
            if (!d.isAfter(today.plusDays(7))) return d;
        } catch (DateTimeException leapDay) {
            // 29 February of last year
        }
        return LocalDate.of(today.getYear() - 1, month, day);
    }

    String percent() {
        return fresh == 0 ? "–" : Math.round(done * 100f / fresh) + "%";
    }

    String pile() {
        int net = fresh - done;
        return net > 0 ? "+" + net : String.valueOf(net);
    }

    boolean isToday() {
        return last.date.equals(today);
    }

    static String say(LocalDate date, String pattern) {
        return date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()));
    }
}
