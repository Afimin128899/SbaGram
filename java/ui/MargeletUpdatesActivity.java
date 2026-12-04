package org.telegram.ui;

import android.view.View;

import org.telegram.margelet.MargeletConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.margelet.MargeletUpdate;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/**
 * Ветка «Обновления»: как часто спрашивать про новую версию и кнопка спросить
 * прямо сейчас.
 *
 * Раньше проверка была ровно одна — при запуске приложения. Для того, кто
 * держит телеграм открытым сутками, это значило «никогда».
 */
public class MargeletUpdatesActivity extends UniversalFragment {

    /** Кнопка и заголовок не должны попасть в номера значений интервала. */
    private static final int ID_CHECK_NOW = 1000;

    @Override
    protected CharSequence getTitle() {
        return LocaleController.getString(R.string.MargySecAbout);
    }

    @Override
    public View createView(android.content.Context context) {
        final View view = super.createView(context);
        listView.setSections();
        return view;
    }

    /** Название интервала: «3 минуты», «6 часов», «Никогда». */
    static String name(int minutes) {
        if (minutes <= 0) {
            return LocaleController.getString(R.string.MargeletUpdatesOff);
        }
        if (minutes < 60) {
            return LocaleController.formatPluralString("Minutes", minutes);
        }
        return LocaleController.formatPluralString("Hours", minutes / 60);
    }

    private static final int ID_INTERVAL = 1001;
    private static final int ID_CHANNEL = 1002;
    private static final int ID_FORUM = 1003;
    private static final int ID_FEEDBACK = 1004;
    private static final int ID_STICKERS = 1005;
    private static final int ID_SOURCE = 1006;
    private static final int ID_SOUND = 1007;

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(MargyRowCell.Factory.of(ID_CHECK_NOW, R.drawable.margy_ic_mobile_arrow_down,
                LocaleController.getString(R.string.MargeletUpdatesNow),
                LocaleController.formatString(R.string.MargyUpdatesInstalled, MargeletConfig.shownVersion(), BuildVars.BUILD_VERSION_STRING)));
        items.add(MargyRowCell.Factory.of(ID_INTERVAL, R.drawable.margy_ic_restart_alt,
                LocaleController.getString(R.string.MargyUpdatesAuto), name(MargeletConfig.updateIntervalMinutes())));
        items.add(UItem.asShadow(null));

        items.add(MargyRowCell.Factory.of(ID_CHANNEL, R.drawable.margy_ic_campaign, LocaleController.getString(R.string.MargeletChannel), "t.me/margygram"));
        items.add(MargyRowCell.Factory.of(ID_FORUM, R.drawable.margy_ic_forum, LocaleController.getString(R.string.MargeletForum), "t.me/margeletforum"));
        items.add(MargyRowCell.Factory.of(ID_FEEDBACK, R.drawable.margy_ic_feedback, LocaleController.getString(R.string.MargeletFeedback), LocaleController.getString(R.string.MargyFeedbackShort)));
        items.add(MargyRowCell.Factory.of(ID_STICKERS, R.drawable.margy_ic_sticky_note_2, LocaleController.getString(R.string.MargeletStickers), LocaleController.getString(R.string.MargyStickersShort)));
        items.add(MargyRowCell.Factory.of(ID_SOURCE, R.drawable.margy_ic_code, LocaleController.getString(R.string.MargeletSource), "git.narez.xyz/narezany/MargyGram"));
        // «Звук» появляется, только когда мяуканье уже услышали
        if (MargeletConfig.meowHeard()) {
            items.add(MargyRowCell.Factory.of(ID_SOUND, R.drawable.margy_ic_pets, LocaleController.getString(R.string.MargeletMeow), LocaleController.getString(R.string.MargeletSoundInfo)));
        }
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_CHECK_NOW:
                checkNow();
                break;
            case ID_INTERVAL:
                chooseInterval();
                break;
            case ID_CHANNEL:
                org.telegram.messenger.browser.Browser.openUrl(getContext(), MargeletConfig.CHANNEL_URL);
                break;
            case ID_FORUM:
                org.telegram.messenger.browser.Browser.openUrl(getContext(), MargeletConfig.FORUM_URL);
                break;
            case ID_FEEDBACK:
                org.telegram.messenger.browser.Browser.openUrl(getContext(), MargeletConfig.FEEDBACK_URL);
                break;
            case ID_STICKERS:
                org.telegram.messenger.browser.Browser.openUrl(getContext(), MargeletConfig.STICKERS_URL);
                break;
            case ID_SOURCE:
                org.telegram.messenger.browser.Browser.openUrl(getContext(), MargeletConfig.SOURCE_URL);
                break;
            case ID_SOUND:
                presentFragment(new MargeletSoundActivity());
                break;
        }
    }

    /** Как часто искать новую версию: выбор из списка, а не шесть строк на экране. */
    private void chooseInterval() {
        final int[] values = MargeletConfig.UPDATE_INTERVALS;
        final CharSequence[] names = new CharSequence[values.length];
        for (int i = 0; i < values.length; i++) {
            names[i] = name(values[i]);
        }
        new AlertDialog.Builder(getContext())
                .setTitle(LocaleController.getString(R.string.MargyUpdatesAuto))
                .setItems(names, (d, which) -> {
                    MargeletConfig.setUpdateIntervalMinutes(values[which]);
                    // расписание переставляется сразу, без перезапуска
                    MargeletUpdate.schedule();
                    listView.adapter.update(true);
                })
                .show();
    }

    /**
     * Проверка по кнопке работает и при выключенныхавтоматических проверках: человек
     * попросил — значит спрашиваем.
     */
    private void checkNow() {
        // Проверяем разом и версию, и значки: для человека это одно действие.
        MargeletUpdate.checkAll(() -> {
            if (getContext() == null) {
                return;
            }
            final MargeletUpdate.Info info = MargeletUpdate.available();
            if (info != null) {
                NotificationCenter.getGlobalInstance()
                        .postNotificationName(NotificationCenter.appUpdateAvailable);
                offer(info);
            } else {
                BulletinFactory.of(this).createSimpleBulletin(R.raw.chats_infotip,
                        LocaleController.getString(R.string.MargeletUpdatesLatest)).show();
            }
        });
    }

    /**
     * Окно с найденной версией и кнопкой, которая её ставит.
     *
     * Раньше здесь была подсказка внизу экрана: «вышла версия новее» — и всё.
     * Человек нажал «проверить», узнал, что обновление есть, и остался с этим
     * знанием наедине: ни скачать, ни поставить отсюда было нельзя. Сообщать
     * о работе, которую сам же и не даёшь сделать, — худший вид вежливости.
     */
    private void offer(MargeletUpdate.Info info) {
        final StringBuilder text = new StringBuilder();
        final String about = info.about();
        if (about != null && about.length() > 0) {
            text.append(about);
        }
        final AlertDialog.Builder builder = new AlertDialog.Builder(getContext())
                .setTitle(LocaleController.formatString(R.string.MargeletUpdatesFound, info.label()))
                .setMessage(text.length() > 0 ? text.toString()
                        : LocaleController.getString(R.string.MargeletUpdatesAbout))
                .setNegativeButton(LocaleController.getString(R.string.MargeletLater), null);
        if (MargeletUpdate.downloaded() != null) {
            // Уже скачано — второй раз качать незачем.
            builder.setPositiveButton(LocaleController.getString(R.string.MargeletUpdatesInstall),
                    (d, w) -> MargeletUpdate.install(getParentActivity()));
        } else {
            builder.setPositiveButton(LocaleController.getString(R.string.MargeletUpdatesDownload),
                    (d, w) -> startDownload());
        }
        builder.show();
    }

    /**
     * Качает и показывает, сколько уже. Без этого длинная закачка выглядит
     * так же, как ничего не происходящее нажатие.
     */
    private void startDownload() {
        final AlertDialog progress = new AlertDialog(getContext(), AlertDialog.ALERT_TYPE_LOADING);
        progress.setCanCancel(true);
        progress.setOnCancelListener(d -> MargeletUpdate.cancel());
        progress.show();
        MargeletUpdate.download(() -> {
            if (MargeletUpdate.downloading()) {
                return;
            }
            progress.dismiss();
            if (getContext() == null) {
                return;
            }
            if (MargeletUpdate.downloaded() != null) {
                MargeletUpdate.install(getParentActivity());
            } else {
                BulletinFactory.of(this).createSimpleBulletin(R.raw.error,
                        LocaleController.getString(R.string.MargeletUpdatesFailed)).show();
            }
        });
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    // Как экраны самого телеграма: рисуемся под полоской жестов, а список
    // получает снизу отступ на её высоту, вместо пустой полосы под ним.
    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        if (listView != null) {
            listView.setPadding(listView.getPaddingLeft(), listView.getPaddingTop(), listView.getPaddingRight(), bottom);
            listView.setClipToPadding(false);
        }
    }
}
