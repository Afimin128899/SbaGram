package org.telegram.ui;

import android.view.Gravity;
import org.telegram.messenger.AndroidUtilities;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.margelet.MargeletConfig;
import org.telegram.margelet.MargeletFonts;
import org.telegram.margelet.MargeletPlane3D;
import org.telegram.margelet.MargeletProxy;
import org.telegram.margelet.MargeletSeizure;
import org.telegram.margelet.MargyYou;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/**
 * Корень раздела Margy Gram. Всё разложено по смыслу: вид, чаты, профиль,
 * приватность, плагины и сам Margy Gram. Простые переключатели живут прямо
 * здесь, своим экраном открывается только то, где настроек несколько.
 *
 * Пояснение под строкой короткое, в одну-две строки: что делает, а не
 * почему. Подробности, если нужны, на экране самой функции.
 */
public class MargeletSettingsActivity extends UniversalFragment {

    private static final int ID_HELP = 1;

    private static final int ID_MATERIAL_YOU = 10;
    private static final int ID_FONTS = 11;
    private static final int ID_INPUT = 12;
    private static final int ID_MARKUP = 13;
    private static final int ID_SEIZURE = 14;
    private static final int ID_DISCORD = 15;
    private static final int ID_EDIT_HISTORY = 16;
    private static final int ID_OWN_PLAYER = 17;
    private static final int ID_MUSIC_TAB = 18;
    private static final int ID_MUSIC = 19;
    private static final int ID_SAVE_DELETED = 24;
    private static final int ID_STREAK_FLAMES = 25;
    private static final int ID_STREAK_PET = 26;
    private static final int ID_PET_IN_CHAT = 27;

    private static final int ID_HIDE_ALL = 20;
    private static final int ID_TRACKS = 21;
    private static final int ID_COPY = 22;

    private static final int ID_MY_PROFILE = 30;
    private static final int ID_PROFILES = 31;
    private static final int ID_BUBBLES = 32;

    private static final int ID_STREAMER = 40;
    private static final int ID_PROXY = 41;

    private static final int ID_PLUGINS = 50;

    private static final int ID_UPDATES = 60;
    private static final int ID_SOUND = 61;
    private static final int ID_STICKERS = 62;
    private static final int ID_CHANNEL = 63;
    private static final int ID_FORUM = 64;
    private static final int ID_FEEDBACK = 65;
    private static final int ID_DONATE = 66;
    private static final int ID_SOURCE = 67;

    // категории: корень показывает их списком, каждая открывается этим же классом
    private static final int CAT_ROOT = 0;
    private static final int CAT_LOOK = 1;
    private static final int CAT_CHATS = 2;
    private static final int CAT_PROFILE = 3;
    private static final int CAT_PRIVACY = 4;
    private static final int CAT_ABOUT = 5;
    private static final int ID_CAT = 70;
    private static final int ID_MESSAGES = 80;
    private static final int ID_PROFILE = 81;
    private static final int ID_PRIVACY = 82;

    private final int category;
    private FrameLayout header;
    private MargySeedPicker seedPicker;
    private MargyShapePicker shapePicker;
    private MargyChatPreview chat;

    public MargeletSettingsActivity() {
        this(CAT_ROOT);
    }

    private MargeletSettingsActivity(int category) {
        this.category = category;
    }

    @Override
    protected CharSequence getTitle() {
        switch (category) {
            case CAT_LOOK: return s(R.string.MargySecLook);
            case CAT_CHATS: return s(R.string.MargySecChats);
            case CAT_PROFILE: return s(R.string.MargySecProfile);
            case CAT_PRIVACY: return s(R.string.MargySecPrivacy);
            case CAT_ABOUT: return s(R.string.MargySecAbout);
        }
        return MargeletConfig.APP_NAME;
    }

    private static String s(int res) {
        return LocaleController.getString(res);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        switch (category) {
            case CAT_LOOK:
                // настоящий кусок чата: видно, во что Material You красит переписку
                if (chat == null && getContext() != null) {
                    chat = new MargyChatPreview(getContext(), false,
                            new MargyChatPreview.Message(s(R.string.MargyPreviewIn), false),
                            new MargyChatPreview.Message(s(R.string.MargyPreviewOut), true));
                }
                if (chat != null) {
                    items.add(UItem.asCustom(chat));
                }
                items.add(MargyRowCell.Factory.check(ID_MATERIAL_YOU, R.drawable.margy_ic_palette, s(R.string.MargyMaterialYou),
                        s(MargyYou.isMonet() ? R.string.MargyMaterialYouShort : R.string.MargyMaterialYouShortOld), MargyYou.enabled()));
                // свои цвета: кружки как в настройках обоев андроида, первый — цвета обоев телефона
                if (MargyYou.enabled() && getContext() != null) {
                    if (seedPicker == null) {
                        seedPicker = new MargySeedPicker(getContext(), () -> {
                            if (parentLayout != null) {
                                parentLayout.rebuildAllFragmentViews(true, true);
                            }
                        });
                    }
                    items.add(UItem.asCustom(seedPicker));
                }
                // формы аватарок, как в MargyT
                if (getContext() != null) {
                    if (shapePicker == null) {
                        shapePicker = new MargyShapePicker(getContext(), () -> {
                            if (parentLayout != null) {
                                parentLayout.rebuildAllFragmentViews(false, false);
                            }
                        });
                    }
                    items.add(UItem.asCustom(shapePicker));
                }
                items.add(MargyRowCell.Factory.of(ID_FONTS, R.drawable.margy_ic_font_download, s(R.string.MargeletFonts), fontName()));
                items.add(MargyRowCell.Factory.check(ID_DISCORD, R.drawable.margy_ic_forum, s(R.string.MargyDiscord), s(R.string.MargyDiscordShort), MargeletConfig.discordMode()));
                items.add(MargyRowCell.Factory.check(ID_SEIZURE, R.drawable.margy_ic_looks, s(R.string.MargeletSeizure), s(R.string.MargySeizureShort), MargeletSeizure.enabled()));
                items.add(UItem.asShadow(null));
                return;
            case CAT_CHATS:
                // по смыслу: список чатов, сообщения, серии, музыка
                items.add(UItem.asHeader(s(R.string.MargyChatsGroupList)));
                items.add(MargyRowCell.Factory.check(ID_HIDE_ALL, R.drawable.margy_ic_tab, s(R.string.MargeletHideAllChats), s(R.string.MargyHideAllShort), MargeletConfig.hideAllChatsTab()));
                items.add(UItem.asHeader(s(R.string.MargyChatsGroupMessages)));
                items.add(MargyRowCell.Factory.check(ID_SAVE_DELETED, R.drawable.margy_ic_visibility, s(R.string.MargySaveDeleted), s(R.string.MargySaveDeletedShort), org.telegram.margelet.MargyDeleted.enabled()));
                items.add(MargyRowCell.Factory.check(ID_EDIT_HISTORY, R.drawable.margy_ic_history, s(R.string.MargyEditHistory), s(R.string.MargyEditHistoryShort), org.telegram.margelet.MargyEdits.enabled()));
                items.add(UItem.asHeader(s(R.string.MargyChatsGroupStreaks)));
                // огоньки и тилкайо одним переключателем
                items.add(MargyRowCell.Factory.check(ID_STREAK_FLAMES, R.drawable.margy_ic_local_fire_department, s(R.string.MargyStreakAll), s(R.string.MargyStreakAllShort), org.telegram.margelet.MargyStreaks.flamesEnabled()));
                if (org.telegram.margelet.MargyStreaks.flamesEnabled()) {
                    items.add(MargyRowCell.Factory.check(ID_PET_IN_CHAT, R.drawable.margy_ic_pets, s(R.string.MargyPetInChat), s(R.string.MargyPetInChatShort), MargyPetFloat.inChatEnabled()));
                }
                items.add(UItem.asHeader(s(R.string.MargyChatsGroupMusic)));
                items.add(MargyRowCell.Factory.check(ID_MUSIC_TAB, R.drawable.margy_ic_library_music, s(R.string.MargyMusicTab), s(R.string.MargyMusicTabShort), org.telegram.margelet.MargyMusic.musicTab()));
                items.add(UItem.asShadow(null));
                return;
        }

        if (header == null && getContext() != null) {
            header = new FrameLayout(getContext());
            // Значок сидит в своём квадрате, а не во всю ширину строки: тогда
            // список тянется пальцем везде, кроме самого значка.
            header.addView(new MargeletPlane3D(getContext()),
                    LayoutHelper.createFrame(150, 150, Gravity.CENTER));
        }
        if (header != null) {
            items.add(UItem.asCustomShadow(header, 168));
        }
        items.add(MargyRowCell.Factory.of(ID_CAT + CAT_LOOK, R.drawable.margy_ic_palette, s(R.string.MargySecLook), s(R.string.MargySecLookShort)));
        items.add(MargyRowCell.Factory.of(ID_MESSAGES, R.drawable.margy_ic_format_paint, s(R.string.MargySecMessages), s(R.string.MargySecMessagesShort)));
        items.add(MargyRowCell.Factory.of(ID_CAT + CAT_CHATS, R.drawable.margy_ic_chat_bubble, s(R.string.MargySecChats), s(R.string.MargySecChatsShort)));
        items.add(MargyRowCell.Factory.of(ID_PROFILE, R.drawable.margy_ic_account_circle, s(R.string.MargySecProfile), s(R.string.MargySecProfileShort)));
        items.add(MargyRowCell.Factory.of(ID_PRIVACY, R.drawable.margy_ic_shield_person, s(R.string.MargySecPrivacy), s(R.string.MargySecPrivacyShort)));
        items.add(MargyRowCell.Factory.of(ID_PLUGINS, R.drawable.margy_ic_extension, s(R.string.MargeletPlugins), s(R.string.MargyPluginsShort)));
        items.add(UItem.asShadow(null));
        // плашка «Значок саппортера»: перед «О Margy Gram», закрывается до перезапуска
        if (!badgeOfferClosed && getContext() != null) {
            items.add(UItem.asCustom(badgeOffer(getContext())));
            items.add(UItem.asShadow(null));
        }
        items.add(MargyRowCell.Factory.of(ID_UPDATES, R.drawable.margy_ic_info, s(R.string.MargySecAbout),
                LocaleController.formatString(R.string.MargySecAboutShort, MargeletConfig.shownVersion())));
        items.add(MargyRowCell.Factory.of(ID_DONATE, R.drawable.margy_ic_volunteer_activism, s(R.string.MargeletDonate), s(R.string.MargyDonateShort)));
        items.add(UItem.asShadow(null));
    }

    /** Закрытая плашка не возвращается до перезапуска приложения. */
    private static boolean badgeOfferClosed;
    private android.view.View badgeOfferView;

    private android.view.View badgeOffer(android.content.Context context) {
        if (badgeOfferView != null) {
            return badgeOfferView;
        }
        MargyYou.ensureRoles();
        final android.widget.LinearLayout card = new android.widget.LinearLayout(context);
        card.setOrientation(android.widget.LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14), AndroidUtilities.dp(16), AndroidUtilities.dp(16));
        final android.widget.FrameLayout top = new android.widget.FrameLayout(context);
        final android.widget.TextView title = new android.widget.TextView(context);
        title.setText(s(R.string.MargyBadgeBuyTitle));
        title.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 18);
        title.setTypeface(AndroidUtilities.bold());
        title.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteBlackText));
        top.addView(title, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.CENTER_VERTICAL, 0, 0, 40, 0));
        final android.widget.ImageView close = new android.widget.ImageView(context);
        close.setImageResource(R.drawable.ic_close_white);
        close.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        close.setColorFilter(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteGrayIcon));
        close.setOnClickListener(v -> {
            // the list hears the same tap after it: removed at once, the plaque left "About
            // Margy Gram" under the finger and that opened. Removed when the tap is over.
            badgeOfferClosed = true;
            v.setEnabled(false);
            AndroidUtilities.runOnUIThread(() -> listView.adapter.update(true), 350);
        });
        top.addView(close, LayoutHelper.createFrame(36, 36, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
        card.addView(top);
        final android.widget.TextView text = new android.widget.TextView(context);
        text.setText(s(R.string.MargyBadgeBuyShort));
        text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 14);
        text.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteGrayText2));
        card.addView(text, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 12));
        final android.widget.TextView more = new android.widget.TextView(context);
        more.setText(s(R.string.MargyBadgeBuyMore));
        more.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 15);
        more.setTypeface(AndroidUtilities.bold());
        more.setGravity(Gravity.CENTER);
        more.setTextColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_featuredStickers_buttonText));
        more.setBackground(org.telegram.ui.ActionBar.Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(24),
                org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_featuredStickers_addButton), 0x22FFFFFF));
        more.setOnClickListener(v -> presentFragment(new MargeletDonateActivity(true)));
        card.addView(more, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 44));
        card.setClickable(true);
        badgeOfferView = card;
        return card;
    }

    private static String fontName() {
        final String chosen = MargeletFonts.chosen();
        if (chosen != null && !chosen.isEmpty()) {
            for (MargeletFonts.Font font : MargeletFonts.list()) {
                if (chosen.equals(font.id)) {
                    return font.name;
                }
            }
        }
        return s(R.string.MargeletFontsDefault);
    }

    private static String inputSummary() {
        final int lines = MargeletConfig.inputMaxLinesRaw();
        return LocaleController.formatString(R.string.MargyInputShort,
                lines == 0 ? s(R.string.MargeletLinesMax) : String.valueOf(lines),
                Math.round(MargeletConfig.inputTextSize()),
                s(MargeletConfig.inputOnTop() ? R.string.MargyInputTop : R.string.MargyInputBottom));
    }

    @Override
    public void onResume() {
        super.onResume();
        // подписи под строками (шрифт, поле ввода) могли поменяться на вложенных экранах
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(false);
        }
    }

    @Override
    public View createView(android.content.Context context) {
        header = null;      // прошлый экран уносит с собой своё окно
        seedPicker = null;
        badgeOfferView = null;
        chat = null;
        final View view = super.createView(context);
        if (category == CAT_ROOT) {
            actionBar.createMenu().addItem(ID_HELP, R.drawable.outline_question_mark);
        }
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == ID_HELP) {
                    new AlertDialog.Builder(getContext())
                            .setTitle(LocaleController.getString(R.string.MargeletAboutTitle))
                            .setMessage(LocaleController.getString(R.string.MargeletAboutText))
                            .setPositiveButton(LocaleController.getString(R.string.Close), null)
                            .show();
                }
            }
        });
        listView.setSections();
        return view;
    }

    private void toggled(View view, boolean on) {
        if (view instanceof MargyRowCell) {
            ((MargyRowCell) view).setChecked(on);
        }
        listView.adapter.update(true);
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_MESSAGES) {
            presentFragment(new MargeletMarkupActivity());
            return;
        } else if (item.id == ID_PROFILE) {
            presentFragment(new MargeletProfileActivity());
            return;
        } else if (item.id == ID_PRIVACY) {
            presentFragment(new MargeletStreamerActivity());
            return;
        }
        if (item.id > ID_CAT && item.id <= ID_CAT + CAT_ABOUT) {
            presentFragment(new MargeletSettingsActivity(item.id - ID_CAT));
            return;
        }
        switch (item.id) {
            case ID_MATERIAL_YOU:
                MargyYou.setEnabled(!MargyYou.enabled());
                if (MargyYou.enabled()) {
                    org.telegram.margelet.MargeletTheme.followSystemDayNight(true);
                }
                // формы (карточки, углы, кнопки) строятся при создании экранов
                // и текущий экран тоже, чтобы новое было видно сразу
                if (parentLayout != null) {
                    parentLayout.rebuildAllFragmentViews(true, true);
                }
                break;
            case ID_SEIZURE:
                toggleSeizure(view);
                break;
            case ID_SAVE_DELETED:
                org.telegram.margelet.MargyDeleted.setEnabled(!org.telegram.margelet.MargyDeleted.enabled());
                toggled(view, org.telegram.margelet.MargyDeleted.enabled());
                break;
            case ID_EDIT_HISTORY:
                org.telegram.margelet.MargyEdits.setEnabled(!org.telegram.margelet.MargyEdits.enabled());
                listView.adapter.update(true);
                return;
            case ID_STREAK_FLAMES: {
                final boolean on = !org.telegram.margelet.MargyStreaks.flamesEnabled();
                org.telegram.margelet.MargyStreaks.setFlamesEnabled(on);
                org.telegram.margelet.MargyStreaks.setPetEnabled(on);
                // строка «Тилкайо в переписке» видна только при включённых сериях
                listView.adapter.update(true);
                break;
            }
            case ID_PET_IN_CHAT:
                MargyPetFloat.setInChatEnabled(!MargyPetFloat.inChatEnabled());
                toggled(view, MargyPetFloat.inChatEnabled());
                break;
            case ID_STREAK_PET:
                org.telegram.margelet.MargyStreaks.setPetEnabled(!org.telegram.margelet.MargyStreaks.petEnabled());
                toggled(view, org.telegram.margelet.MargyStreaks.petEnabled());
                break;
            case ID_DISCORD:
                MargeletConfig.setDiscordMode(!MargeletConfig.discordMode());
                toggled(view, MargeletConfig.discordMode());
                // ячейки и разметка сообщений строятся при открытии чата: перестраиваем экраны
                if (parentLayout != null) {
                    parentLayout.rebuildAllFragmentViews(false, false);
                }
                break;
            case ID_OWN_PLAYER:
                org.telegram.margelet.MargyMusic.setOwnPlayer(!org.telegram.margelet.MargyMusic.ownPlayer());
                toggled(view, org.telegram.margelet.MargyMusic.ownPlayer());
                break;
            case ID_MUSIC_TAB:
                // вкладка появится или уйдёт, когда главный экран снова станет виден
                org.telegram.margelet.MargyMusic.setMusicTab(!org.telegram.margelet.MargyMusic.musicTab());
                toggled(view, org.telegram.margelet.MargyMusic.musicTab());
                break;
            case ID_MUSIC:
                presentFragment(new MargyMusicActivity());
                break;
            case ID_HIDE_ALL:
                MargeletConfig.setHideAllChatsTab(!MargeletConfig.hideAllChatsTab());
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.dialogFiltersUpdated);
                toggled(view, MargeletConfig.hideAllChatsTab());
                break;
            case ID_TRACKS:
                MargeletConfig.setTagsEnabled(!MargeletConfig.tagsEnabled());
                toggled(view, MargeletConfig.tagsEnabled());
                break;
            case ID_COPY:
                MargeletConfig.setCopyFormatting(!MargeletConfig.copyFormatting());
                toggled(view, MargeletConfig.copyFormatting());
                break;
            case ID_PROXY:
                MargeletProxy.enable(!MargeletConfig.proxyEnabled());
                // включение может не удаться: показываем то, что вышло на деле
                toggled(view, MargeletConfig.proxyEnabled());
                break;
            case ID_FONTS:
                presentFragment(new MargeletFontsActivity());
                break;
            case ID_INPUT:
            case ID_MARKUP:
                presentFragment(new MargeletMarkupActivity());
                break;
            case ID_MY_PROFILE:
                presentFragment(new MargeletProfileActivity());
                break;
            case ID_STREAMER:
                presentFragment(new MargeletStreamerActivity());
                break;
            case ID_PLUGINS:
                presentFragment(new MargeletPluginsActivity());
                break;
            case ID_UPDATES:
                presentFragment(new MargeletUpdatesActivity());
                break;
            case ID_SOUND:
                presentFragment(new MargeletSoundActivity());
                break;
            case ID_STICKERS:
                Browser.openUrl(getContext(), MargeletConfig.STICKERS_URL);
                break;
            case ID_CHANNEL:
                Browser.openUrl(getContext(), MargeletConfig.CHANNEL_URL);
                break;
            case ID_FORUM:
                Browser.openUrl(getContext(), MargeletConfig.FORUM_URL);
                break;
            case ID_FEEDBACK:
                Browser.openUrl(getContext(), MargeletConfig.FEEDBACK_URL);
                break;
            case ID_DONATE:
                presentFragment(new MargeletDonateActivity());
                break;
            case ID_SOURCE:
                Browser.openUrl(getContext(), MargeletConfig.SOURCE_URL);
                break;
        }
    }

    /**
     * Выключается молча, включается только через предупреждение: подвижная
     * картинка бывает опасна не в переносном смысле.
     */
    private void toggleSeizure(View view) {
        if (MargeletSeizure.enabled()) {
            MargeletSeizure.set(false);
            toggled(view, false);
            return;
        }
        new AlertDialog.Builder(getContext())
                .setTitle(s(R.string.MargeletSeizureWarning))
                .setMessage(s(R.string.MargeletSeizureWarningText))
                .setPositiveButton(s(R.string.MargeletSeizureEnable), (d, w) -> {
                    MargeletSeizure.set(true);
                    toggled(view, true);
                })
                .setNegativeButton(s(R.string.Cancel), null)
                .show();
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
