package io.github.gperezvan.taskswidget;

import java.time.LocalDate;

/** Draws the widget in each size. The same design as widget/widget.js. */
final class Painter {
    /** The ground changes with the month, January first. Yellow is "done" all year. */
    static final int[] MONTHS = {0x1F5F8B, 0x7A2E6B, 0x0F5A4E, 0x5B3FA0, 0x3B6610, 0x0A4FA3, 0xA8322D, 0x00646F, 0x34348C, 0x94400A, 0x7A1F35, 0x03642B};
    static final int NORMAL = 400, SEMI = 600, BOLD = 700;

    private final Pen pen;
    private final float W, H, E, room, scale, gap;
    private final int ground, ink = 0xFFFFFFFF, soft, box, track, accent = 0xFFEFDD71, onAccent;
    private final boolean loading, failed;
    /** The center of the refresh button, for its tap area. */
    float refreshX, refreshY;

    Painter(Pen pen, float width, float height, float fontScale, LocalDate today, boolean dark, boolean loading, boolean failed) {
        this.pen = pen;
        W = width;
        H = height;
        E = W < 150 || H < 130 ? 16 : 20;
        room = W - 2 * E;
        scale = Math.max(0.85f, Math.min(fontScale, 1.15f));
        gap = W >= 250 && H >= 280 ? 6 : 3;
        this.loading = loading;
        this.failed = failed;
        int day = MONTHS[today.getMonthValue() - 1], night = mix(day, 0, 0.36f);
        ground = dark ? night : day | 0xFF000000;
        soft = dark ? mix(night, 255, 0.72f) : mix(day, 255, 0.78f);
        box = dark ? mix(night, 0, 0.28f) : mix(day, 0, 0.2f);
        track = mix(dark ? night : day, 255, 0.38f);
        onAccent = night;
    }

    static int mix(int color, int to, float share) {
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) out = out << 8 | Math.round((color >> shift & 255) * (1 - share) + to * share);
        return out;
    }

    void draw(Week s, String empty, String age) {
        pen.rect(0, 0, W, H, 0, ground);
        if (s == null) {
            drawEmpty(empty);
            return;
        }
        boolean wide = W >= 250, high = H >= 280;
        if (wide && high) large(s, age);
        else if (high) tall(s, age);
        else if (wide && H < 160) flat(s);
        else if (wide && W < 300) compact(s);
        else if (wide) wide(s, age);
        else if (W >= 170) lanesCard(s);
        else small(s, age);
    }

    private void drawEmpty(String words) {
        float middle = H / 2;
        if (H < 160) {
            refresh(W - E - 12, middle);
            say(words, E, middle - line(17) / 2, room - 44, 17, SEMI, ink);
            return;
        }
        float y = title("Tasks", false) + 12, h = H - E - y;
        pen.rect(E, y, room, h, 16, box);
        center(words, E + 12, y + (h - line(15)) / 2, room - 24, 15, SEMI, ink);
    }

    private void flat(Week s) {
        float left = room * 0.45f, size = hero(done(s), left, 28), top = (H - line(size) - 4 - line(13)) / 2;
        say(done(s), E, top, left, size, BOLD, ink);
        say(s.last.fresh + " new · " + s.percent(), E, top + line(size) + 4, left, 13, NORMAL, soft);
        bars(s, E + left + 16, 16, room - left - 16 - 40, H - 32);
        refresh(W - E - 12, H / 2);
    }

    private void wide(Week s, String age) {
        float y = title(name(s, age), true) + 8, bottom = H - E, left = room * (W < 340 ? 0.4f : 0.37f), small = W < 320 ? 13 : 15, size = hero(done(s), left, 34);
        say(done(s), E, y, left, size, BOLD, ink);
        say(s.last.fresh + " new", E, y + line(size) + 4, left, small, NORMAL, soft);
        say(s.percent() + " productive", E, bottom - line(small), left, small, SEMI, ink);
        float x = E + left + (W < 340 ? 12 : 16);
        week(s, x, y, W - E - x, bottom - y);
    }

    private void compact(Week s) {
        say((s.isToday() ? done(s) : shortDay(s)) + " · " + s.percent(), E, E + 12 - line(17) / 2, room - 36, 17, BOLD, ink);
        refresh(W - E - 12, E + 12);
        float y = E + 24 + 8;
        if (H >= 190) {
            legend(E, y);
            y += line(13) + 8;
        }
        week(s, E, y, room, H - E - y);
    }

    /** One row for each day, today first. */
    private void lanesCard(Week s) {
        String head = s.isToday() ? done(s) : shortDay(s) + ": " + s.last.done;
        float size = hero(head, room - 32, s.isToday() ? 28 : 20);
        say(head, E, E + 12 - line(size) / 2, room - 32, size, BOLD, ink);
        refresh(W - E - 12, E + 12);
        float y = E + 30;
        say(s.last.fresh + " new · " + s.percent(), E, y, room, 13, NORMAL, soft);
        y += line(13) + 6;
        lanes(s, y, H - E - y);
    }

    private void small(Week s, String age) {
        float y = title(name(s, age), false) + 4, size = hero(done(s), room, H < 190 ? 28 : 34);
        say(done(s), E, y, room, size, BOLD, ink);
        y += line(size) + 4;
        say(s.last.fresh + " new · " + s.percent(), E, y, room, 13, NORMAL, soft);
        y += line(13) + 8;
        bars(s, E, y, room, H - E - y);
    }

    private void tall(Week s, String age) {
        float y = title(name(s, age), false) + 4, bottom = H - E, size = hero(done(s), room, 34);
        say(done(s), E, y, room, size, BOLD, ink);
        y += line(size) + 4;
        say(s.last.fresh + " new", E, y, room, 15, NORMAL, soft);
        y += line(15) + 4;
        say(s.percent() + (W < 150 ? " in 7 days" : " productive"), E, y, room, 13, SEMI, ink);
        y += line(13) + 12;
        if (H >= 400) {
            bottom -= fact(s.pile(), "New vs done", E, bottom, room) + 12;
            bottom -= fact(s.usual + " a day", "Usual done", E, bottom, room) + 12;
        }
        if (H >= 340) {
            bottom -= line(13);
            legend(E, bottom);
            bottom -= 12;
        }
        if (W < 170) lanes(s, y, bottom - y);
        else week(s, E, y, room, bottom - y);
    }

    private void large(Week s, String age) {
        float y = title(name(s, age), true) + 8, bottom = H - E, half = (room - 12) / 2, right = E + half + 12;
        float size = hero(done(s), half, H >= 480 ? 48 : 34), second = hero(s.percent(), half, 28);
        say(done(s), E, y, half, size, BOLD, ink);
        say(s.percent(), right, y + line(size) - line(second), half, second, BOLD, accent);
        y += line(size) + 4;
        say(s.last.fresh + " new", E, y, half, 15, NORMAL, soft);
        say("productive", right, y, half, 15, NORMAL, soft);
        y += line(15) + 14;
        if (H >= 480) bottom = facts(bottom, s.best.done + " done", "Best: " + Week.say(s.best.date, "EEE"), s.done + " of " + s.fresh, "Done, 7 days");
        if (H >= 380) bottom = facts(bottom, s.usual + " a day", "Usual done", s.pile(), "New vs done");
        week(s, E, y, room, bottom - (H >= 380 ? 4 : 0) - y);
    }

    private float facts(float bottom, String a, String aName, String b, String bName) {
        float h = line(15) + 4 + line(13) + 24, y = bottom - h, half = (room - 40) / 2;
        pen.rect(E, y, room, h, 16, box);
        fact(a, aName, E + 14, bottom - 12, half);
        fact(b, bName, E + 26 + half, bottom - 12, half);
        return y - 8;
    }

    private float fact(String value, String name, float x, float bottom, float w) {
        float y = bottom - line(13);
        say(name, x, y, w, 13, NORMAL, soft);
        say(value, x, y - 4 - line(15), w, 15, SEMI, ink);
        return line(13) + 4 + line(15);
    }

    /** The graph with the day's letter and both counts under it. */
    private void week(Week s, float x, float y, float w, float h) {
        float row = line(13) + 2, rows = 3 * row + 2;
        bars(s, x, y, w, h - rows);
        y += h - rows + 4;
        int n = s.days.size();
        float cell = (w - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            Week.Day d = s.days.get(i);
            float left = x + i * (cell + gap);
            boolean now = i == n - 1;
            center(Week.say(d.date, "EEEEE"), left, y, cell, 13, now ? SEMI : NORMAL, now ? ink : soft);
            center(String.valueOf(d.done), left, y + row, cell, 13, SEMI, accent);
            center(String.valueOf(d.fresh), left, y + 2 * row, cell, 13, NORMAL, soft);
        }
    }

    /** The wide bar is what came in, the narrow one what got done. Done can rise above new. */
    private void bars(Week s, float x, float y, float w, float h) {
        int n = s.days.size();
        float cell = (w - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            Week.Day d = s.days.get(i);
            float left = x + i * (cell + gap), a = h * Math.max(0.05f, d.fresh / (float) s.top), b = h * Math.max(0.05f, d.done / (float) s.top);
            if (d.fresh > 0) pen.rect(left, y + h - a, cell, a, 4, track);
            if (d.done > 0) pen.rect(left + cell / 4, y + h - b, cell / 2, b, 4, accent);
        }
    }

    private void lanes(Week s, float y, float h) {
        int rows = Math.max(1, Math.min(s.days.size(), (int) (h / (12 * scale))));
        float pitch = Math.min(28, h / rows), size = pitch >= 18 * scale ? 13 : pitch >= 14 * scale ? 11 : 10, thick = Math.min(12, pitch * 0.62f);
        float label = W < 170 ? 16 : 32, count = s.top > 99 ? 26 : 18, x = E + label + 4, w = room - label - 4 - 2 * count - 8;
        for (int i = 0; i < rows; i++) {
            Week.Day d = s.days.get(s.days.size() - 1 - i);
            float mid = y + pitch * (i + 0.5f), top = mid - line(size) / 2;
            say(Week.say(d.date, W < 170 ? "EEEEE" : "EEE"), E, top, label, size, i == 0 ? SEMI : NORMAL, i == 0 ? ink : soft);
            if (d.fresh > 0) pen.rect(x, mid - thick / 2, w * Math.max(0.1f, d.fresh / (float) s.top), thick, 3, track);
            if (d.done > 0) pen.rect(x, mid - thick / 4, w * Math.max(0.1f, d.done / (float) s.top), thick / 2, 3, accent);
            end(String.valueOf(d.done), W - E - count - 4, top, size, SEMI, accent);
            end(String.valueOf(d.fresh), W - E, top, size, NORMAL, soft);
        }
    }

    /** The top row. Returns the y of its lower edge. */
    private float title(String text, boolean keyed) {
        refresh(W - E - 12, E + 12);
        float right = W - E - 36;
        if (keyed) {
            right -= legendWidth();
            legend(right, E + 12 - line(13) / 2);
            right -= 12;
        }
        say(text, E, E + 12 - line(15) / 2, right - E, 15, NORMAL, soft);
        return E + 24;
    }

    private float legendWidth() {
        return 40 + pen.width("Done", 13 * scale, NORMAL) + pen.width("New", 13 * scale, NORMAL);
    }

    private void legend(float x, float y) {
        float mid = y + line(13) / 2;
        pen.rect(x, mid - 5, 10, 10, 3, accent);
        say("Done", x + 14, y, 99, 13, NORMAL, soft);
        x += 26 + pen.width("Done", 13 * scale, NORMAL);
        pen.rect(x, mid - 5, 10, 10, 3, track);
        say("New", x + 14, y, 99, 13, NORMAL, soft);
    }

    private void refresh(float x, float y) {
        refreshX = x;
        refreshY = y;
        pen.rect(x - 16, y - 16, 32, 32, 16, loading ? track : accent);
        pen.arc(x, y, 6.5f, -20, -290, 2.2f, onAccent);
        pen.triangle(x + 8.2f, y - 8.2f, x + 8.2f, y - 1.2f, x + 1.4f, y - 1.6f, onAccent);
        if (failed && !loading) {
            pen.rect(x + 5, y - 19, 14, 14, 7, 0xFFFFFFFF);
            float size = 11 / scale;
            center("!", x + 5, y - 12 - line(size) / 2, 14, size, BOLD, 0xFFA8322D);
        }
    }

    private String done(Week s) {
        return s.last.done + " done";
    }

    private String shortDay(Week s) {
        return Week.say(s.last.date, "EEE d");
    }

    private String name(Week s, String age) {
        if (age != null) return age;
        if (failed && !loading) return "Not updated";
        if (s.isToday()) return W >= 300 || W >= 170 && W < 250 ? "Tasks today" : "Today";
        return W >= 300 && s.last.date.equals(s.today.minusDays(1)) ? "Yesterday" : shortDay(s);
    }

    private float hero(String text, float w, float most) {
        for (float size : new float[]{48, 34, 28, 24}) if (size <= most && pen.width(text, size * scale, BOLD) <= w) return size;
        return 20;
    }

    private float line(float size) {
        return size * scale * 1.2f;
    }

    private void say(String text, float x, float top, float w, float size, int weight, int color) {
        float real = size * scale;
        for (int i = 0; i < 3 && pen.width(text, real, weight) > w; i++) real *= 0.94f;
        if (pen.width(text, real, weight) > w) {
            while (text.length() > 1 && pen.width(text + "…", real, weight) > w) text = text.substring(0, text.length() - 1);
            text = text.trim() + "…";
        }
        pen.text(text, x, top + size * scale * 0.95f, real, weight, color);
    }

    private void center(String text, float x, float top, float w, float size, int weight, int color) {
        float real = size * scale;
        while (real > 7 && pen.width(text, real, weight) > w) real *= 0.94f;
        pen.text(text, x + (w - pen.width(text, real, weight)) / 2, top + size * scale * 0.95f, real, weight, color);
    }

    private void end(String text, float right, float top, float size, int weight, int color) {
        pen.text(text, right - pen.width(text, size * scale, weight), top + size * scale * 0.95f, size * scale, weight, color);
    }
}
