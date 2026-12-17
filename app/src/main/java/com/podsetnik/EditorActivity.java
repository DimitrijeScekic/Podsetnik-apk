package com.podsetnik;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;

import java.util.Calendar;
import java.util.List;

/**
 * Mod za uređivanje. Izgleda kao widget (ista pozadina, prozirna preko pozadinske slike),
 * a u prvom redu su alatke: + , mikrofon, alarm, brisanje, sortiranje, skrivanje, podešavanja.
 */
public class EditorActivity extends AppCompatActivity {

    private TaskStore store;
    private TaskAdapter adapter;
    private View root;
    private View card;
    private TextView empty;
    private ImageButton btnSort;
    private ImageButton btnHide;
    private long selectedId = -1;

    private final ActivityResultLauncher<Intent> voiceLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
                if (r.getResultCode() == RESULT_OK) {
                    VoiceInput.Result res = VoiceInput.parse(r.getData());
                    if (res != null) {
                        store.add(res.text, res.important);
                        refresh();
                    }
                }
            });

    private final ActivityResultLauncher<String> notifPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) Toast.makeText(this, R.string.notif_denied, Toast.LENGTH_LONG).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor);
        store = TaskStore.get(this);

        root = findViewById(R.id.editor_root);
        card = findViewById(R.id.editor_card);
        empty = findViewById(R.id.empty);
        btnSort = findViewById(R.id.btn_sort);
        btnHide = findViewById(R.id.btn_hide);

        RecyclerView list = findViewById(R.id.list);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        adapter = new TaskAdapter(this, new TaskAdapter.Listener() {
            @Override
            public void onTap(Task t) {
                if (selectedId == t.id) {
                    showTaskDialog(t);
                } else {
                    selectedId = t.id;
                    refresh();
                }
            }

            @Override
            public void onHoldComplete(Task t) {
                store.toggleDone(t.id);
                Task now = store.find(t.id);
                Toast.makeText(EditorActivity.this,
                        now != null && now.done ? R.string.marked_done : R.string.marked_undone,
                        Toast.LENGTH_SHORT).show();
                refresh();
            }

            @Override
            public void onFlag(Task t) {
                store.toggleImportant(t.id);
                refresh();
            }
        });
        list.setAdapter(adapter);
        new ItemTouchHelper(new SwipeToDelete()).attachToRecyclerView(list);

        findViewById(R.id.btn_add).setOnClickListener(v -> showTaskDialog(null));
        findViewById(R.id.btn_voice).setOnClickListener(v -> startVoice());
        findViewById(R.id.btn_alarm).setOnClickListener(v -> onAlarm());
        findViewById(R.id.btn_delete).setOnClickListener(v -> onDelete());
        btnSort.setOnClickListener(v -> {
            boolean now = !store.sortByImportance();
            store.setSortByImportance(now);
            Toast.makeText(this, now ? R.string.sort_importance : R.string.sort_entry, Toast.LENGTH_SHORT).show();
            refresh();
        });
        btnHide.setOnClickListener(v -> {
            boolean now = !store.hideDone();
            store.setHideDone(now);
            Toast.makeText(this, now ? R.string.hide_on : R.string.hide_off, Toast.LENGTH_SHORT).show();
            refresh();
        });
        findViewById(R.id.btn_settings).setOnClickListener(v -> showSettings());
        findViewById(R.id.btn_close).setOnClickListener(v -> finish());

        applyAppearance();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        List<Task> items = store.visible();
        boolean found = false;
        for (Task t : items) if (t.id == selectedId) found = true;
        if (!found) selectedId = -1;
        adapter.setItems(items, selectedId);
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        btnSort.setImageResource(store.sortByImportance() ? R.drawable.ic_flag_red : R.drawable.ic_sort);
        btnHide.setImageResource(store.hideDone() ? R.drawable.ic_visibility_off : R.drawable.ic_visibility);
    }

    private void applyAppearance() {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(24 * getResources().getDisplayMetrics().density);
        bg.setColor(Appearance.bgColorWithAlpha(this, 55));
        card.setBackground(bg);
    }

    private Task selected() {
        return selectedId < 0 ? null : store.find(selectedId);
    }

    // ---------- Glas ----------

    private void startVoice() {
        try {
            voiceLauncher.launch(VoiceInput.recognizerIntent(this));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.voice_not_available, Toast.LENGTH_LONG).show();
        }
    }

    // ---------- Dodavanje / izmena ----------

    private void showTaskDialog(Task existing) {
        View v = getLayoutInflater().inflate(R.layout.dialog_task, null);
        EditText input = v.findViewById(R.id.input);
        CheckBox important = v.findViewById(R.id.important);
        if (existing != null) {
            input.setText(existing.text);
            input.setSelection(input.getText().length());
            important.setChecked(existing.important);
        }
        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle(existing == null ? R.string.new_task : R.string.edit_task)
                .setView(v)
                .setPositiveButton(R.string.save, (d, w) -> {
                    String s = input.getText().toString().trim();
                    if (s.isEmpty()) return;
                    if (existing == null) {
                        store.add(s, important.isChecked());
                    } else {
                        Task f = store.find(existing.id);
                        if (f != null) {
                            f.text = s;
                            f.important = important.isChecked();
                            store.update(f);
                        }
                    }
                    refresh();
                })
                .setNegativeButton(R.string.cancel, null)
                .create();
        if (dlg.getWindow() != null) {
            dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        dlg.show();
        input.requestFocus();
    }

    // ---------- Alarm ----------

    private void onAlarm() {
        final Task t = selected();
        if (t == null) {
            Toast.makeText(this, R.string.select_first, Toast.LENGTH_LONG).show();
            return;
        }
        String[] opts = t.hasAlarm()
                ? new String[]{getString(R.string.alarm_once), getString(R.string.alarm_daily),
                getString(R.string.alarm_yearly), getString(R.string.alarm_remove)}
                : new String[]{getString(R.string.alarm_once), getString(R.string.alarm_daily),
                getString(R.string.alarm_yearly)};
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.alarm_title, t.text))
                .setItems(opts, (d, which) -> {
                    if (which == 3) {
                        Task f = store.find(t.id);
                        if (f != null) {
                            f.alarmRepeat = Task.REPEAT_NONE;
                            f.alarmTime = 0;
                            store.update(f);
                            AlarmScheduler.cancel(this, f.id);
                        }
                        Toast.makeText(this, R.string.alarm_removed, Toast.LENGTH_SHORT).show();
                        refresh();
                    } else {
                        pickDateTime(t, which + 1);
                    }
                })
                .show();
    }

    private void pickDateTime(Task t, int repeat) {
        final Calendar cal = Calendar.getInstance();
        if (t.hasAlarm()) {
            cal.setTimeInMillis(t.alarmTime);
        } else {
            cal.add(Calendar.HOUR_OF_DAY, 1);
            cal.set(Calendar.MINUTE, 0);
        }
        if (repeat == Task.REPEAT_DAILY) {
            pickTime(t, repeat, cal);
        } else {
            new DatePickerDialog(this, (view, y, m, d) -> {
                cal.set(Calendar.YEAR, y);
                cal.set(Calendar.MONTH, m);
                cal.set(Calendar.DAY_OF_MONTH, d);
                pickTime(t, repeat, cal);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        }
    }

    private void pickTime(Task t, int repeat, Calendar cal) {
        new TimePickerDialog(this, (view, h, min) -> {
            cal.set(Calendar.HOUR_OF_DAY, h);
            cal.set(Calendar.MINUTE, min);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            if (repeat == Task.REPEAT_ONCE && cal.getTimeInMillis() <= System.currentTimeMillis()) {
                Toast.makeText(this, R.string.alarm_past, Toast.LENGTH_LONG).show();
                return;
            }
            Task f = store.find(t.id);
            if (f == null) return;
            f.alarmTime = cal.getTimeInMillis();
            f.alarmRepeat = repeat;
            store.update(f);
            AlarmScheduler.schedule(this, f);
            Toast.makeText(this, getString(R.string.alarm_set, AlarmScheduler.describe(this, f)),
                    Toast.LENGTH_LONG).show();
            ensureAlarmPermissions();
            refresh();
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();
    }

    private void ensureAlarmPermissions() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (Build.VERSION.SDK_INT >= 31 && !AlarmScheduler.canExact(this)) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.exact_title)
                    .setMessage(R.string.exact_msg)
                    .setPositiveButton(R.string.open_settings, (d, w) -> {
                        try {
                            startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:" + getPackageName())));
                        } catch (ActivityNotFoundException ignored) {
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        }
    }

    // ---------- Brisanje ----------

    private void onDelete() {
        Task t = selected();
        if (t != null) {
            deleteWithUndo(t);
            refresh();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setItems(new String[]{getString(R.string.delete_done), getString(R.string.delete_all)},
                        (d, which) -> {
                            if (which == 0) {
                                store.deleteDone();
                                refresh();
                            } else {
                                new AlertDialog.Builder(this)
                                        .setMessage(R.string.delete_all_confirm)
                                        .setPositiveButton(R.string.delete, (d2, w2) -> {
                                            store.deleteAll();
                                            refresh();
                                        })
                                        .setNegativeButton(R.string.cancel, null)
                                        .show();
                            }
                        })
                .show();
    }

    private void deleteWithUndo(Task t) {
        store.delete(t.id);
        if (selectedId == t.id) selectedId = -1;
        Snackbar.make(root, getString(R.string.deleted, t.text), Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> {
                    store.insert(t);
                    refresh();
                })
                .show();
    }

    /** Prevlačenje reda udesno = brisanje. */
    private class SwipeToDelete extends ItemTouchHelper.SimpleCallback {
        private final Paint paint = new Paint();
        private final Drawable icon;
        private final int iconSize;
        private final int margin;

        SwipeToDelete() {
            super(0, ItemTouchHelper.RIGHT);
            paint.setColor(0xFFD32F2F);
            icon = ContextCompat.getDrawable(EditorActivity.this, R.drawable.ic_delete);
            float dp = getResources().getDisplayMetrics().density;
            iconSize = Math.round(24 * dp);
            margin = Math.round(18 * dp);
        }

        @Override
        public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                              @NonNull RecyclerView.ViewHolder target) {
            return false;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
            int pos = vh.getBindingAdapterPosition();
            if (pos == RecyclerView.NO_POSITION) return;
            Task t = adapter.getItem(pos);
            adapter.removeAt(pos);
            deleteWithUndo(t);
            empty.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        }

        @Override
        public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                float dX, float dY, int actionState, boolean isActive) {
            if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE && dX > 0) {
                View v = vh.itemView;
                c.drawRect(v.getLeft(), v.getTop(), v.getLeft() + dX, v.getBottom(), paint);
                if (icon != null && dX > margin + iconSize) {
                    int top = v.getTop() + (v.getHeight() - iconSize) / 2;
                    int left = v.getLeft() + margin;
                    icon.setBounds(left, top, left + iconSize, top + iconSize);
                    icon.draw(c);
                }
            }
            super.onChildDraw(c, rv, vh, dX, dY, actionState, isActive);
        }
    }

    // ---------- Podešavanja izgleda ----------

    private void showSettings() {
        View v = getLayoutInflater().inflate(R.layout.dialog_settings, null);
        TextView opacityLabel = v.findViewById(R.id.opacity_label);
        SeekBar opacity = v.findViewById(R.id.opacity);
        LinearLayout colorRow = v.findViewById(R.id.color_row);
        SwitchCompat alt = v.findViewById(R.id.alt_rows);
        TextView contrastLabel = v.findViewById(R.id.contrast_label);
        SeekBar contrast = v.findViewById(R.id.contrast);
        TextView textSizeLabel = v.findViewById(R.id.text_size_label);
        SeekBar textSize = v.findViewById(R.id.text_size);

        textSize.setMax(Appearance.TEXT_MAX - Appearance.TEXT_MIN);
        textSize.setProgress(Appearance.textSize(this) - Appearance.TEXT_MIN);
        textSizeLabel.setText(getString(R.string.set_text_size, Appearance.textSize(this)));
        textSize.setOnSeekBarChangeListener(new SimpleSeek() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                int sp = Appearance.TEXT_MIN + p;
                textSizeLabel.setText(getString(R.string.set_text_size, sp));
                Appearance.setTextSize(EditorActivity.this, sp);
                refresh();
            }
        });

        opacity.setProgress(Appearance.opacity(this));
        opacityLabel.setText(getString(R.string.set_opacity, Appearance.opacity(this)));
        alt.setChecked(Appearance.altRows(this));
        contrast.setProgress(Appearance.contrast(this));
        contrast.setEnabled(alt.isChecked());
        contrastLabel.setText(getString(R.string.set_contrast, Appearance.contrast(this)));

        opacity.setOnSeekBarChangeListener(new SimpleSeek() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                opacityLabel.setText(getString(R.string.set_opacity, p));
                Appearance.setOpacity(EditorActivity.this, p);
                applyAppearance();
            }
        });
        contrast.setOnSeekBarChangeListener(new SimpleSeek() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                contrastLabel.setText(getString(R.string.set_contrast, p));
                Appearance.setContrast(EditorActivity.this, p);
                refresh();
            }
        });
        alt.setOnCheckedChangeListener((b, checked) -> {
            Appearance.setAltRows(this, checked);
            contrast.setEnabled(checked);
            refresh();
            WidgetUpdater.refresh(this);
        });

        buildColorRow(colorRow);

        new AlertDialog.Builder(this)
                .setTitle(R.string.settings_title)
                .setView(v)
                .setPositiveButton(R.string.ok, null)
                .setOnDismissListener(d -> WidgetUpdater.refresh(this))
                .show();
    }

    private void buildColorRow(LinearLayout row) {
        row.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        int size = Math.round(36 * dp);
        int m = Math.round(5 * dp);
        int current = Appearance.baseColor(this);
        for (int color : Appearance.COLORS) {
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(color);
            g.setStroke(Math.round((color == current ? 3 : 1) * dp), color == current ? 0xFFFFFFFF : 0x66FFFFFF);
            dot.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(m, m, m, m);
            dot.setLayoutParams(lp);
            dot.setOnClickListener(x -> {
                Appearance.setBaseColor(this, color);
                applyAppearance();
                buildColorRow(row);
                WidgetUpdater.refresh(this);
            });
            row.addView(dot);
        }
    }

    private abstract static class SimpleSeek implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar seekBar) {
        }

        @Override
        public void onStopTrackingTouch(SeekBar seekBar) {
            WidgetUpdater.refresh(seekBar.getContext());
        }
    }
}
