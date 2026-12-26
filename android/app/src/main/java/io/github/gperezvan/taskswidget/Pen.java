package io.github.gperezvan.taskswidget;

/** What Painter needs to draw. All lengths are in dp. No Android here, so the drawing can run on any JVM. */
interface Pen {
    void rect(float x, float y, float w, float h, float radius, int color);

    void arc(float cx, float cy, float r, float start, float sweep, float stroke, int color);

    void triangle(float x1, float y1, float x2, float y2, float x3, float y3, int color);

    float width(String text, float size, int weight);

    void text(String text, float x, float baseline, float size, int weight, int color);
}
