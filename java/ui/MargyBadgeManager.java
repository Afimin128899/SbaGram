package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.margelet.MargeletBadge;
import org.telegram.margelet.MargyHelperBot;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.MessagesController;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;

/**
 * Свои значки: сверху ник с основным значком, как его видят другие, ниже
 * список с настоящими картинками. Порядок меняется перетаскиванием (зажать и
 * тащить, или за ручку), скрыть или показать — глазик в конце строки.
 * Сохраняется через бота сразу после изменения.
 */
@SuppressLint("ViewConstructor")
public class MargyBadgeManager extends LinearLayout {

    private final long me;
    private final ArrayList<MargeletBadge.Badge> list = new ArrayList<>();
    private final HashSet<String> hidden = new HashSet<>();
    private final TextView preview;
    private final RecyclerView recycler;
    private final ItemTouchHelper touch;

    public MargyBadgeManager(Context context) {
        super(context);
        setOrientation(VERTICAL);
        me = UserConfig.getInstance(UserConfig.selectedAccount).getClientUserId();
        list.addAll(MargeletBadge.ordered(me));
        for (MargeletBadge.Badge b : list) {
            if (MargeletBadge.isHidden(me, b)) hidden.add(b.id());
        }

        preview = new TextView(context);
        preview.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        preview.setTypeface(AndroidUtilities.bold());
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(dp(16), dp(16), dp(16), dp(12));
        addView(preview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        recycler = new RecyclerView(context);
        recycler.setLayoutManager(new LinearLayoutManager(context));
        recycler.setNestedScrollingEnabled(false);
        recycler.setOverScrollMode(OVER_SCROLL_NEVER);
        recycler.setAdapter(new Adapter());
        addView(recycler, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        touch = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder from, @NonNull RecyclerView.ViewHolder to) {
                final int a = from.getAdapterPosition(), b = to.getAdapterPosition();
                if (a < 0 || b < 0) return false;
                Collections.swap(list, a, b);
                rv.getAdapter().notifyItemMoved(a, b);
                return true;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            }

            @Override
            public boolean isLongPressDragEnabled() {
                return false;   // тянем сами: за ручку сразу, по строке после долгого нажатия
            }

            @Override
            public void onSelectedChanged(RecyclerView.ViewHolder holder, int state) {
                super.onSelectedChanged(holder, state);
                if (state == ItemTouchHelper.ACTION_STATE_DRAG && holder != null) {
                    holder.itemView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    holder.itemView.setElevation(dp(6));
                    AndroidUtilities.vibrateCursor(holder.itemView);
                }
            }

            @Override
            public void clearView(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder) {
                super.clearView(rv, holder);
                holder.itemView.setBackground(null);
                holder.itemView.setElevation(0);
                save();
            }
        });
        touch.attachToRecyclerView(recycler);
        refreshPreview();
    }

    private int firstVisible() {
        for (int i = 0; i < list.size(); i++) {
            if (!hidden.contains(list.get(i).id())) return i;
        }
        return -1;
    }

    private void refreshPreview() {
        CharSequence name = UserObject.getUserName(MessagesController.getInstance(UserConfig.selectedAccount).getUser(me));
        preview.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        preview.setText(MargeletBadge.withBadge(getContext(), name, me));
    }

    private void save() {
        final String[] order = new String[list.size()];
        for (int i = 0; i < order.length; i++) order[i] = list.get(i).id();
        final String[] hide = hidden.toArray(new String[0]);
        MargeletBadge.setLocalPrefs(me, order, hide);
        MargyHelperBot.send("/gram_badges order=" + TextUtils.join(",", order) + " hide=" + TextUtils.join(",", hide), null, null);
        refreshPreview();
        if (recycler.getAdapter() != null) {
            recycler.getAdapter().notifyItemRangeChanged(0, list.size());
        }
    }

    private class Adapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            final Row row = new Row(parent.getContext());
            row.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));
            return new RecyclerView.ViewHolder(row) {};
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            ((Row) holder.itemView).bind(holder, position);
        }

        @Override
        public int getItemCount() {
            return list.size();
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private class Row extends LinearLayout {
        private final ImageView icon;
        private final TextView title;
        private final TextView state;
        private final ImageView eye;
        private final ImageView handle;

        Row(Context context) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            icon = new ImageView(context);
            addView(icon, LayoutHelper.createLinear(28, 28, Gravity.CENTER_VERTICAL, 16, 0, 0, 0));
            final LinearLayout texts = new LinearLayout(context);
            texts.setOrientation(VERTICAL);
            title = new TextView(context);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            title.setSingleLine();
            title.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(title);
            state = new TextView(context);
            state.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            texts.addView(state);
            addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL, 16, 0, 8, 0));
            eye = new ImageView(context);
            eye.setScaleType(ImageView.ScaleType.CENTER);
            eye.setBackground(Theme.createSelectorDrawable(Theme.getColor(Theme.key_listSelector), Theme.RIPPLE_MASK_CIRCLE_20DP));
            addView(eye, LayoutHelper.createLinear(44, 44, Gravity.CENTER_VERTICAL));
            handle = new ImageView(context);
            handle.setScaleType(ImageView.ScaleType.CENTER);
            handle.setImageResource(R.drawable.margy_ic_drag_indicator);
            addView(handle, LayoutHelper.createLinear(44, 44, Gravity.CENTER_VERTICAL, 0, 0, 8, 0));
        }

        void bind(RecyclerView.ViewHolder holder, int position) {
            final MargeletBadge.Badge badge = list.get(position);
            final boolean isHidden = hidden.contains(badge.id());
            icon.setImageDrawable(MargeletBadge.iconDrawable(getContext(), badge));
            icon.setAlpha(isHidden ? 0.4f : 1f);
            title.setText(badge.title());
            title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            state.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            state.setText(LocaleController.getString(isHidden ? R.string.MargyBadgeHiddenState
                    : position == firstVisible() ? R.string.MargyBadgeMainState : R.string.MargyBadgeShownState));
            final int gray = Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon);
            eye.setImageResource(isHidden ? R.drawable.margy_ic_visibility_off : R.drawable.margy_ic_visibility);
            eye.setColorFilter(new PorterDuffColorFilter(gray, PorterDuff.Mode.SRC_IN));
            handle.setColorFilter(new PorterDuffColorFilter(gray, PorterDuff.Mode.SRC_IN));
            eye.setOnClickListener(v -> {
                if (hidden.contains(badge.id())) hidden.remove(badge.id()); else hidden.add(badge.id());
                save();
            });
            // за ручку тащится сразу, остальная строка после долгого нажатия
            handle.setOnTouchListener((v, e) -> {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    touch.startDrag(holder);
                }
                return true;
            });
            setOnLongClickListener(v -> {
                touch.startDrag(holder);
                return true;
            });
        }
    }
}
