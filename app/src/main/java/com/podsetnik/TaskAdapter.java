package com.podsetnik;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.TypedValue;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Lista zadataka u modu za uređivanje (dodir, držanje 2 s, zastavica). */
public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.VH> {
    static final long HOLD_MS = 2000;
    private static final int RED = 0xFFE53935;

    public interface Listener {
        void onTap(Task t);

        void onHoldComplete(Task t);

        void onFlag(Task t);
    }

    private final Context context;
    private final Listener listener;
    private final int touchSlop;
    private final List<Task> items = new ArrayList<>();
    private long selectedId = -1;

    public TaskAdapter(Context c, Listener l) {
        context = c;
        listener = l;
        touchSlop = ViewConfiguration.get(c).getScaledTouchSlop();
        setHasStableIds(true);
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setItems(List<Task> list, long selected) {
        items.clear();
        items.addAll(list);
        selectedId = selected;
        notifyDataSetChanged();
    }

    public Task getItem(int pos) {
        return items.get(pos);
    }

    public void removeAt(int pos) {
        items.remove(pos);
        notifyItemRemoved(pos);
        notifyItemRangeChanged(pos, items.size() - pos);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).id;
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Task t = items.get(position);
        h.bind(t, position, t.id == selectedId);
    }

    class VH extends RecyclerView.ViewHolder {
        final View root;
        final View progress;
        final View stripe;
        final TextView text;
        final View textBox;
        final View alarmRow;
        final TextView alarmText;
        final ImageView flag;

        boolean triggered;
        float downX, downY;
        final Runnable holdRunnable;

        @SuppressLint("ClickableViewAccessibility")
        VH(View v) {
            super(v);
            root = v.findViewById(R.id.item_root);
            progress = v.findViewById(R.id.item_progress);
            stripe = v.findViewById(R.id.item_stripe);
            text = v.findViewById(R.id.item_text);
            textBox = v.findViewById(R.id.item_text_box);
            alarmRow = v.findViewById(R.id.item_alarm_row);
            alarmText = v.findViewById(R.id.item_alarm_text);
            flag = v.findViewById(R.id.item_flag);
            progress.setPivotX(0f);

            holdRunnable = () -> {
                triggered = true;
                hideProgress();
                root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                int p = getBindingAdapterPosition();
                if (p != RecyclerView.NO_POSITION) listener.onHoldComplete(items.get(p));
            };

            root.setOnTouchListener((view, e) -> {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        triggered = false;
                        downX = e.getX();
                        downY = e.getY();
                        startHold();
                        return false;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.abs(e.getX() - downX) > touchSlop || Math.abs(e.getY() - downY) > touchSlop) {
                            cancelHold();
                        }
                        return false;
                    case MotionEvent.ACTION_UP:
                        cancelHold();
                        if (triggered) {
                            triggered = false;
                            view.setPressed(false);
                            return true; // ne računa se kao običan dodir
                        }
                        return false;
                    case MotionEvent.ACTION_CANCEL:
                        cancelHold();
                        return false;
                    default:
                        return false;
                }
            });

            root.setOnClickListener(x -> {
                int p = getBindingAdapterPosition();
                if (p != RecyclerView.NO_POSITION) listener.onTap(items.get(p));
            });

            flag.setOnClickListener(x -> {
                int p = getBindingAdapterPosition();
                if (p != RecyclerView.NO_POSITION) listener.onFlag(items.get(p));
            });
        }

        void bind(Task t, int position, boolean selected) {
            cancelHold();
            text.setText(t.text);
            int sp = Appearance.textSize(context);
            text.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
            alarmText.setTextSize(TypedValue.COMPLEX_UNIT_SP, Math.max(9, sp * 0.75f));
            int pad = Math.round(Appearance.rowPaddingDp(context)
                    * context.getResources().getDisplayMetrics().density);
            textBox.setPadding(0, pad, 0, pad);
            if (t.done) {
                text.setPaintFlags(text.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
                text.setAlpha(0.5f);
            } else {
                text.setPaintFlags(text.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
                text.setAlpha(1f);
            }
            stripe.setBackgroundColor(t.important ? RED : Color.TRANSPARENT);
            flag.setColorFilter(t.important ? RED : 0x55FFFFFF);
            flag.setContentDescription(context.getString(
                    t.important ? R.string.cd_flag_on : R.string.cd_flag_off));

            if (t.hasAlarm()) {
                alarmRow.setVisibility(View.VISIBLE);
                alarmText.setText(AlarmScheduler.describe(context, t));
            } else {
                alarmRow.setVisibility(View.GONE);
            }

            int bg = Appearance.rowColor(context, position);
            if (selected) bg = ColorUtils.compositeColors(0x40FFFFFF, bg);
            root.setBackgroundColor(bg);
        }

        void startHold() {
            progress.animate().cancel();
            progress.setScaleX(0f);
            progress.setVisibility(View.VISIBLE);
            progress.animate().scaleX(1f).setDuration(HOLD_MS)
                    .setInterpolator(new LinearInterpolator()).start();
            root.postDelayed(holdRunnable, HOLD_MS);
        }

        void cancelHold() {
            root.removeCallbacks(holdRunnable);
            hideProgress();
        }

        void hideProgress() {
            progress.animate().cancel();
            progress.setVisibility(View.INVISIBLE);
        }
    }
}
