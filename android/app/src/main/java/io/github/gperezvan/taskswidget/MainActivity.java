package io.github.gperezvan.taskswidget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Where you paste the script's address. */
public final class MainActivity extends Activity {
    private TextView status;
    private EditText address;
    private Button save;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(pad, pad, pad, pad);

        TextView intro = new TextView(this);
        intro.setText(R.string.intro);
        intro.setTextSize(16);
        column.addView(intro);

        address = new EditText(this);
        address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        address.setHint("https://script.google.com/macros/s/…/exec");
        address.setText(new Store(this).url());
        column.addView(address);

        save = new Button(this);
        save.setText(R.string.save);
        save.setOnClickListener(v -> save());
        column.addView(save);

        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, pad / 2, 0, pad / 2);
        column.addView(status);

        Button add = new Button(this);
        add.setText(R.string.add);
        add.setOnClickListener(v -> add());
        column.addView(add);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(column);
        setContentView(scroll);
    }

    private void save() {
        String url = address.getText().toString().trim();
        if (!Store.isAddress(url)) {
            status.setText(R.string.bad_address);
            return;
        }
        status.setText(R.string.testing);
        save.setEnabled(false);
        new Thread(() -> {
            int answer = R.string.works;
            Store store = new Store(getApplicationContext());
            try {
                store.load(url);
                store.setUrl(url);
                TasksWidget.drawAll(getApplicationContext(), false);
            } catch (Exception e) {
                answer = R.string.failed;
            }
            int text = answer;
            runOnUiThread(() -> {
                status.setText(text);
                save.setEnabled(true);
            });
        }).start();
    }

    private void add() {
        AppWidgetManager manager = getSystemService(AppWidgetManager.class);
        if (!manager.isRequestPinAppWidgetSupported() || !manager.requestPinAppWidget(new ComponentName(this, TasksWidget.class), null, null)) status.setText(R.string.by_hand);
    }
}
