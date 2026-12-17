package com.podsetnik;

import android.content.Context;
import android.content.Intent;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.StrikethroughSpan;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;

import java.util.ArrayList;
import java.util.List;

/** Puni listu u widgetu. */
public class WidgetService extends RemoteViewsService {

    @Override
    public RemoteViewsFactory onGetViewFactory(Intent intent) {
        return new Factory(getApplicationContext());
    }

    static class Factory implements RemoteViewsFactory {
        private final Context c;
        private List<Task> items = new ArrayList<>();

        Factory(Context c) {
            this.c = c;
        }

        @Override
        public void onCreate() {
        }

        @Override
        public void onDataSetChanged() {
            items = TaskStore.get(c).visible();
        }

        @Override
        public void onDestroy() {
            items.clear();
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public RemoteViews getViewAt(int position) {
            RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_item);
            if (position < 0 || position >= items.size()) return rv;
            Task t = items.get(position);

            CharSequence text = t.text;
            if (t.done && t.text.length() > 0) {
                SpannableString s = new SpannableString(t.text);
                s.setSpan(new StrikethroughSpan(), 0, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                text = s;
            }
            rv.setTextViewText(R.id.item_text, text);
            rv.setTextColor(R.id.item_text, t.done ? 0x80FFFFFF : 0xFFFFFFFF);

            int sp = Appearance.textSize(c);
            rv.setTextViewTextSize(R.id.item_text, TypedValue.COMPLEX_UNIT_SP, sp);
            rv.setTextViewTextSize(R.id.item_alarm_text, TypedValue.COMPLEX_UNIT_SP, Math.max(9, sp * 0.75f));
            int pad = Math.round(Appearance.rowPaddingDp(c) * c.getResources().getDisplayMetrics().density);
            int end = Math.round(6 * c.getResources().getDisplayMetrics().density);
            rv.setViewPadding(R.id.item_root, 0, pad, end, pad);

            rv.setInt(R.id.item_root, "setBackgroundColor", Appearance.rowColor(c, position));
            rv.setInt(R.id.item_stripe, "setBackgroundColor", t.important ? 0xFFE53935 : 0x00000000);
            rv.setViewVisibility(R.id.item_flag, t.important ? View.VISIBLE : View.GONE);

            if (t.hasAlarm()) {
                rv.setViewVisibility(R.id.item_alarm_row, View.VISIBLE);
                rv.setTextViewText(R.id.item_alarm_text, AlarmScheduler.describe(c, t));
            } else {
                rv.setViewVisibility(R.id.item_alarm_row, View.GONE);
            }

            rv.setOnClickFillInIntent(R.id.item_root, new Intent());
            return rv;
        }

        @Override
        public RemoteViews getLoadingView() {
            return null;
        }

        @Override
        public int getViewTypeCount() {
            return 1;
        }

        @Override
        public long getItemId(int position) {
            return position < items.size() ? items.get(position).id : position;
        }

        @Override
        public boolean hasStableIds() {
            return true;
        }
    }
}
