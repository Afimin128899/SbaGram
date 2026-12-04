package org.telegram.ui;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.view.View;

import android.graphics.Canvas;
import android.widget.LinearLayout;

import org.telegram.margelet.MargeletBanner;
import org.telegram.margelet.MargeletConfig;
import org.telegram.margelet.MargeletGradient;
import org.telegram.margelet.MargeletGroup;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.ColorPicker;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/**
 * Ветка «Профиль»: баннер за аватаркой и стены.
 *
 * Обе вещи живут в общей группе, а не у нас на сервере, и это стоит сказать
 * человеку прямо на экране, а не спрятать: то, что он сюда положит, увидят
 * все, включая тех, у кого форка нет.
 */
public class MargeletProfileActivity extends UniversalFragment {

    private static final int ID_BANNER = 1;
    private static final int ID_BANNER_OFF = 2;
    private static final int ID_BANNERS_SHOW = 3;
    private static final int ID_WALL_SHOW = 4;
    private static final int ID_MY_WALL = 5;
    private static final int ID_GROUP = 6;
    private static final int ID_GRADIENT = 7;
    private static final int ID_GRADIENT_OFF = 8;
    private static final int ID_GRADIENTS_SHOW = 9;
    private static final int ID_SHOW_IDS = 10;
    private static final int ID_MY_BADGE = 1000;
    private static final int ID_BADGES = 11;
    private static final int ID_GALLERY = 12;
    private static final int ID_OTHERGRAM = 13;

    /**
     * С чего начинается выбор, если своего градиента ещё нет.
     *
     * Те же два цвета, что у значков форка: зелёный и лавандовый. Начинать с
     * чёрного и белого — значит показать человеку не градиент, а полосу.
     */
    private static final int ЗЕЛЁНЫЙ = 0xFF8DD1B0;
    private static final int ЛАВАНДА = 0xFFB7A8E0;

    private static final int PICK_BANNER = 4833;

    @Override
    protected CharSequence getTitle() {
        return LocaleController.getString(R.string.MargySecProfile);
    }

    @Override
    public View createView(Context context) {
        look = null;
        badgeManager = null;
        final View view = super.createView(context);
        listView.setSections();
        return view;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final String s = null;
        // что стоит сейчас: спрашиваем сервер Margy при открытии экрана
        final org.telegram.margelet.MargyHelperBot.Info own =
                org.telegram.margelet.MargyHelperBot.known(getUserConfig().getClientUserId());
        final String checking = LocaleController.getString(R.string.MargyStateChecking);
        final String none = LocaleController.getString(R.string.MargyStateNone);
        items.add(UItem.asHeader(LocaleController.getString(R.string.MargyMyProfile)));
        if (look == null && getContext() != null) {
            look = new OwnLook(getContext());
        }
        if (look != null) {
            items.add(UItem.asCustom(look));
        }
        // корзина в конце строки, за разделителем, только когда есть что убирать
        items.add(MargyRowCell.Factory.withAction(ID_BANNER, R.drawable.margy_ic_image,
                LocaleController.getString(R.string.MargeletBannerHeader),
                own == null ? checking : own.banner > 0 ? LocaleController.getString(R.string.MargyBannerSet) : none,
                own != null && own.banner > 0 ? R.drawable.margy_ic_delete : 0));
        items.add(MargyRowCell.Factory.withAction(ID_GRADIENT, R.drawable.margy_ic_gradient,
                LocaleController.getString(R.string.MargeletGradientHeader),
                own == null ? checking : own.gradient != null
                        ? String.format("#%06X → #%06X", own.gradient[0] & 0xFFFFFF, own.gradient[1] & 0xFFFFFF) : none,
                own != null && own.gradient != null ? R.drawable.margy_ic_delete : 0));
        items.add(MargyRowCell.Factory.of(ID_MY_WALL, R.drawable.margy_ic_article,
                LocaleController.getString(R.string.MargeletWallOpenMine), s));
        items.add(UItem.asShadow(LocaleController.getString(R.string.MargyOwnAbout)));

        // свои значки: порядок (верхний стоит у имени) и какие скрыть
        final long me = getUserConfig().getClientUserId();
        final java.util.List<org.telegram.margelet.MargeletBadge.Badge> mine = org.telegram.margelet.MargeletBadge.ordered(me);
        if (!mine.isEmpty()) {
            items.add(UItem.asHeader(LocaleController.getString(R.string.MargyMyBadges)));
            if (badgeManager == null && getContext() != null) {
                badgeManager = new MargyBadgeManager(getContext());
            }
            if (badgeManager != null) {
                items.add(UItem.asCustom(badgeManager));
            }
            items.add(UItem.asShadow(LocaleController.getString(R.string.MargyMyBadgesAbout)));
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.MargyOtherProfiles)));
        items.add(MargyRowCell.Factory.check(ID_BANNERS_SHOW, R.drawable.margy_ic_wallpaper,
                LocaleController.getString(R.string.MargeletBannerShow), s, MargeletConfig.bannersEnabled()));
        items.add(MargyRowCell.Factory.check(ID_GRADIENTS_SHOW, R.drawable.margy_ic_palette,
                LocaleController.getString(R.string.MargeletGradientShow), s, MargeletConfig.gradientsEnabled()));
        items.add(MargyRowCell.Factory.check(ID_WALL_SHOW, R.drawable.margy_ic_forum,
                LocaleController.getString(R.string.MargeletWallShow), s, MargeletConfig.wallEnabled()));
        items.add(MargyRowCell.Factory.check(ID_SHOW_IDS, R.drawable.margy_ic_tag,
                LocaleController.getString(R.string.MargeletShowIds), s, MargeletConfig.showIds()));
        items.add(MargyRowCell.Factory.check(ID_BADGES, R.drawable.margy_ic_badge,
                LocaleController.getString(R.string.MargeletBadges), s, MargeletConfig.badgesEnabled()));
        items.add(MargyRowCell.Factory.check(ID_OTHERGRAM, R.drawable.margy_ic_badge,
                LocaleController.getString(R.string.MargyOtherGramBadges), s, org.telegram.margelet.MargyOtherGram.enabled()));
        items.add(MargyRowCell.Factory.of(ID_GALLERY, R.drawable.margy_ic_visibility,
                LocaleController.getString(R.string.MargeletBadgeGallery), s));
        items.add(UItem.asShadow(null));

    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        // нажали корзину в конце строки баннера или градиента
        if ((item.id == ID_BANNER || item.id == ID_GRADIENT) && item.object2 instanceof Integer && (Integer) item.object2 != 0
                && x > MargyRowCell.actionEdge(view)) {
            onClick(UItem.asButton(item.id == ID_BANNER ? ID_BANNER_OFF : ID_GRADIENT_OFF, ""), view, position, x, y);
            return;
        }
        if (item.id >= ID_MY_BADGE) {
            badgeActions(item.id - ID_MY_BADGE);
            return;
        }
        if (item.id == ID_SHOW_IDS) {
            MargeletConfig.setShowIds(!MargeletConfig.showIds());
            listView.adapter.update(true);
            return;
        } else if (item.id == ID_BADGES) {
            MargeletConfig.setBadgesEnabled(!MargeletConfig.badgesEnabled());
            listView.adapter.update(true);
            return;
        } else if (item.id == ID_OTHERGRAM) {
            org.telegram.margelet.MargyOtherGram.setEnabled(!org.telegram.margelet.MargyOtherGram.enabled());
            listView.adapter.update(true);
            return;
        } else if (item.id == ID_GALLERY) {
            presentFragment(new MargeletBadgeGalleryActivity());
            return;
        }
        if (item.id == ID_BANNER) {
            pick();
        } else if (item.id == ID_BANNER_OFF) {
            MargeletBanner.clear(what -> {
                listView.adapter.update(true);
                if (look != null) look.invalidate();
                if (what == MargeletGroup.REMOVED) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.info,
                            LocaleController.getString(R.string.MargeletBannerRemoved)).show();
                } else if (what == MargeletGroup.NOTHING) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.info,
                            LocaleController.getString(R.string.MargeletBannerNone)).show();
                } else {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.error,
                            LocaleController.getString(R.string.MargeletGroupUnreachable)).show();
                }
            });
        } else if (item.id == ID_GRADIENT) {
            pickGradient();
        } else if (item.id == ID_GRADIENT_OFF) {
            MargeletGradient.clear(what -> {
                listView.adapter.update(true);
                if (look != null) look.invalidate();
                if (what == MargeletGroup.REMOVED) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.info,
                            LocaleController.getString(R.string.MargeletGradientRemoved)).show();
                } else if (what == MargeletGroup.NOTHING) {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.info,
                            LocaleController.getString(R.string.MargeletGradientNone)).show();
                } else {
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.error,
                            LocaleController.getString(R.string.MargeletGroupUnreachable)).show();
                }
            });
        } else if (item.id == ID_GRADIENTS_SHOW) {
            MargeletConfig.setGradientsEnabled(!MargeletConfig.gradientsEnabled());
            listView.adapter.update(true);
        } else if (item.id == ID_BANNERS_SHOW) {
            MargeletConfig.setBannersEnabled(!MargeletConfig.bannersEnabled());
            listView.adapter.update(true);
        } else if (item.id == ID_WALL_SHOW) {
            MargeletConfig.setWallEnabled(!MargeletConfig.wallEnabled());
            listView.adapter.update(true);
        } else if (item.id == ID_MY_WALL) {
            final long me = UserConfig.getInstance(currentAccount).getClientUserId();
            MargeletWallActivity.open(this, me,
                    LocaleController.getString(R.string.MargeletWallMine));
        } else if (item.id == ID_GROUP) {
            Browser.openUrl(getContext(), "https://t.me/" + MargeletGroup.USERNAME);
        }
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    /**
     * Образец: тот же радиальный градиент, каким телеграм красит шапку профиля.
     *
     * Считается по тем же правилам, что и там: второй цвет в середине, первый
     * по краю. Иначе человек выбирал бы вслепую и получал не то, что видел —
     * а это худший род сюрприза, потому что винить он будет себя.
     */
    private static final class GradientPreview extends View {

        private int color1, color2;

        GradientPreview(Context context, int color1, int color2) {
            super(context);
            this.color1 = color1;
            this.color2 = color2;
        }

        void setColors(int color1, int color2) {
            this.color1 = color1;
            this.color2 = color2;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            // так же, как на самом профиле: снизу первый цвет, сверху второй
            MargeletGradient.paint(canvas, new int[]{color1, color2}, 0, 0, getWidth(), getHeight(), 255);
        }
    }

    /**
     * Выбрать себе градиент.
     *
     * Предупреждаем до выбора, а не после отправки — по той же причине, что и
     * с баннером: пара цветов уходит в общую группу отдельным сообщением, и
     * видно её всем. Разница только в том, что уходит не картинка, а строка.
     */
    private void pickGradient() {
        final Context context = getContext();
        if (context == null) {
            return;
        }
        final long me = UserConfig.getInstance(currentAccount).getClientUserId();
        final int[] mine = MargeletGradient.of(me, null);
        final int[] chosen = mine != null
                ? new int[]{mine[0], mine[1]}
                : new int[]{ЗЕЛЁНЫЙ, ЛАВАНДА};

        // свой выбор: слоты «первый/второй» в том же порядке, что и в превью, без полей ввода
        final MargyGradientEditor box = new MargyGradientEditor(context, chosen[0], chosen[1], (a, b) -> {
            chosen[0] = a;
            chosen[1] = b;
        });

        new AlertDialog.Builder(context)
                .setTitle(LocaleController.getString(R.string.MargeletGradientHeader))
                .setView(box)
                .setPositiveButton(LocaleController.getString(R.string.MargeletGradientSave), (d, w) ->
                        MargeletGradient.set(chosen[0], chosen[1], () -> {
                            if (getContext() == null) {
                                return;
                            }
                            listView.adapter.update(true);
                            if (look != null) look.invalidate();
                            confirmLater();
                            BulletinFactory.of(this).createSimpleBulletin(R.raw.info,
                                    LocaleController.getString(R.string.MargeletGradientSaved)).show();
                        }))
                .setNegativeButton(LocaleController.getString(R.string.Cancel), null)
                .show()
                // пока тянешь кружок цвета, палец может уйти за край окна: окно от этого не закрывается
                .setCanceledOnTouchOutside(false);
    }

    private void pick() {
        // баннер уходит боту Margy Helper, не в публичную группу: предупреждать не о чем
        final Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, PICK_BANNER);
        } catch (Exception ignored) {
        }
    }

    private OwnLook look;
    private MargyBadgeManager badgeManager;

    private static int firstVisible(long me, java.util.List<org.telegram.margelet.MargeletBadge.Badge> list) {
        for (int i = 0; i < list.size(); i++) {
            if (!org.telegram.margelet.MargeletBadge.isHidden(me, list.get(i))) return i;
        }
        return -1;
    }

    /** Что сделать со своим значком: в основные, выше, ниже, скрыть или показать. */
    private void badgeActions(int index) {
        final long me = getUserConfig().getClientUserId();
        final java.util.List<org.telegram.margelet.MargeletBadge.Badge> list = new java.util.ArrayList<>(org.telegram.margelet.MargeletBadge.ordered(me));
        if (index < 0 || index >= list.size()) {
            return;
        }
        final java.util.ArrayList<String> hidden = new java.util.ArrayList<>();
        for (org.telegram.margelet.MargeletBadge.Badge b : list) {
            if (org.telegram.margelet.MargeletBadge.isHidden(me, b)) hidden.add(b.id());
        }
        final org.telegram.margelet.MargeletBadge.Badge badge = list.get(index);
        final boolean isHidden = hidden.contains(badge.id());
        final CharSequence[] actions = {
                LocaleController.getString(R.string.MargyBadgeMakeMain),
                LocaleController.getString(R.string.MargyBadgeUp),
                LocaleController.getString(R.string.MargyBadgeDown),
                LocaleController.getString(isHidden ? R.string.MargyBadgeShow : R.string.MargyBadgeHide)};
        new AlertDialog.Builder(getContext())
                .setTitle(badge.title())
                .setItems(actions, (d, which) -> {
                    if (which == 0) {
                        list.remove(index);
                        list.add(0, badge);
                        hidden.remove(badge.id());
                    } else if (which == 1 && index > 0) {
                        java.util.Collections.swap(list, index, index - 1);
                    } else if (which == 2 && index < list.size() - 1) {
                        java.util.Collections.swap(list, index, index + 1);
                    } else if (which == 3) {
                        if (isHidden) hidden.remove(badge.id()); else hidden.add(badge.id());
                    }
                    final String[] order = new String[list.size()];
                    for (int i = 0; i < order.length; i++) order[i] = list.get(i).id();
                    final String[] hide = hidden.toArray(new String[0]);
                    org.telegram.margelet.MargeletBadge.setLocalPrefs(me, order, hide);
                    org.telegram.margelet.MargyHelperBot.send("/gram_badges order=" + android.text.TextUtils.join(",", order)
                            + " hide=" + android.text.TextUtils.join(",", hide), null, null);
                    listView.adapter.update(true);
                })
                .show();
    }

    /** Свой баннер или градиент как есть, крупно. Нет ни того ни другого — так и написано. */
    private class OwnLook extends android.view.View {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.text.TextPaint text = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Rect src = new android.graphics.Rect();
        private final android.graphics.RectF dst = new android.graphics.RectF();

        OwnLook(android.content.Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), org.telegram.messenger.AndroidUtilities.dp(140));
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            final long me = getUserConfig().getClientUserId();
            final int w = getWidth();
            final int[] pair = MargeletGradient.of(me, this::invalidate);
            final android.graphics.Bitmap banner = MargeletBanner.of(me, this::invalidate);
            // градиент полосой снизу, баннер над ним: друг друга не закрывают
            final int strip = pair != null ? org.telegram.messenger.AndroidUtilities.dp(44) : 0;
            final int h = getHeight() - strip;
            if (pair != null) {
                MargeletGradient.paint(canvas, pair, 0, banner != null ? h : 0, w, getHeight(), 255);
            }
            if (banner != null) {
                final float scale = Math.max((float) w / banner.getWidth(), (float) h / banner.getHeight());
                final float bw = w / scale, bh = h / scale;
                src.set((int) ((banner.getWidth() - bw) / 2), (int) ((banner.getHeight() - bh) / 2),
                        (int) ((banner.getWidth() + bw) / 2), (int) ((banner.getHeight() + bh) / 2));
                dst.set(0, 0, w, h);
                canvas.drawBitmap(banner, src, dst, paint);
            } else if (pair == null) {
                final int hh = getHeight();
                text.setTextSize(org.telegram.messenger.AndroidUtilities.dp(15));
                text.setColor(org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteGrayText2));
                final String none = LocaleController.getString(R.string.MargyOwnNothing);
                canvas.drawText(none, (w - text.measureText(none)) / 2f, hh / 2f + org.telegram.messenger.AndroidUtilities.dp(5), text);
            }
        }
    }

    /** Через несколько секунд спросить сервер, принял ли бот изменение, и обновить экран. */
    private void confirmLater() {
        final long me = getUserConfig().getClientUserId();
        for (int delay : new int[]{6000, 20000}) {
            AndroidUtilities.runOnUIThread(() -> org.telegram.margelet.MargyHelperBot.recheck(me, info -> {
                if (listView != null && listView.adapter != null) {
                    listView.adapter.update(true);
                }
                if (look != null) {
                    look.invalidate();
                }
            }), delay);
        }
    }

    /** Спросить сервер заново, что стоит у меня, и перерисовать экран. */
    private void refreshOwn() {
        final long me = getUserConfig().getClientUserId();
        org.telegram.margelet.MargyHelperBot.forget(me);
        org.telegram.margelet.MargyHelperBot.info(me, info -> {
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
            if (look != null) {
                look.invalidate();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshOwn();
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode != PICK_BANNER || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        MargeletBanner.set(uri, () -> {
            if (getContext() == null) {
                return;
            }
            listView.adapter.update(true);
            if (look != null) {
                look.invalidate();
            }
            confirmLater();
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info,
                    LocaleController.getString(R.string.MargeletBannerSaved)).show();
        });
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
