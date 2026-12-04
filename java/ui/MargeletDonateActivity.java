package org.telegram.ui;

import android.view.View;

import org.telegram.margelet.MargeletConfig;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Gifts.GiftSheet;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;

import java.util.ArrayList;

/**
 * Ветка «Донат»: куда можно отправить деньги автору форка.
 *
 * Кнопок оплаты внутри приложения нет намеренно. Форк мессенджера — последнее
 * место, где стоит вводить платёжные данные, и просить об этом человека я не
 * буду. Здесь только реквизиты, которые копируются нажатием; платит человек
 * там, где обычно платит.
 *
 * Номер разбит по четыре цифры для глаза, а копируется сплошным: пробелы в
 * поле перевода мешают.
 */
public class MargeletDonateActivity extends UniversalFragment {

    private static final int ID_YOOMONEY = 1;
    private static final int ID_ROBLOX = 2;
    private static final int ID_GIFT = 3;
    private static final int ID_PAGE = 4;

    /** false — просто донат, true — покупка значка саппортера. Платить одинаково, экраны разные. */
    private final boolean badge;

    public MargeletDonateActivity() {
        this(false);
    }

    public MargeletDonateActivity(boolean badge) {
        this.badge = badge;
    }

    @Override
    protected CharSequence getTitle() {
        return LocaleController.getString(badge ? R.string.MargyBadgeBuyTitle : R.string.MargeletDonate);
    }

    @Override
    public View createView(android.content.Context context) {
        final View view = super.createView(context);
        listView.setSections();
        return view;
    }

    private static String spaced(String digits) {
        final StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && i % 4 == 0) {
                sb.append(' ');
            }
            sb.append(digits.charAt(i));
        }
        return sb.toString();
    }

    private static final String YOOMONEY = "https://yoomoney.ru/to/4100118196133693";
    private static final String BOOSTY = "https://boosty.to/ega_link";
    private static final String FUNPAY = "https://funpay.com/lots/offer?id=80127335";
    private static final String WRITE = "https://t.me/margygram?direct";
    private static final int ID_BOOSTY = 5;
    private static final int ID_FUNPAY = 6;
    private static final int ID_MY_ID = 7;
    private static final int ID_WRITE = 8;

    private static String s(int res) {
        return LocaleController.getString(res);
    }

    /**
     * Как в MargyT: что даёт поддержка, три шага (перевести, скопировать
     * свой айди, написать в канал), значок выдаётся вручную.
     */
    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (!badge) {
            // просто поддержать: без шагов и без обещаний чего-то взамен
            items.add(UItem.asShadow(s(R.string.MargyDonateJust)));
            items.add(MargyRowCell.Factory.of(ID_YOOMONEY, R.drawable.margy_ic_star, s(R.string.MargeletDonateYoomoney), s(R.string.MargyDonateYoomoneyNote)));
            items.add(MargyRowCell.Factory.of(ID_BOOSTY, R.drawable.margy_ic_public, "Boosty", s(R.string.MargyDonateBoostyNote)));
            items.add(MargyRowCell.Factory.of(ID_GIFT, R.drawable.margy_ic_star, s(R.string.MargyDonateStars), s(R.string.MargyDonateStarsAny)));
            items.add(UItem.asShadow(null));
            return;
        }
        items.add(UItem.asShadow(s(R.string.MargyDonateWhat)));

        items.add(UItem.asHeader(s(R.string.MargyDonateStepPay)));
        items.add(MargyRowCell.Factory.of(ID_YOOMONEY, R.drawable.margy_ic_star, s(R.string.MargeletDonateYoomoney), s(R.string.MargyDonateYoomoneyNote)));
        items.add(MargyRowCell.Factory.of(ID_BOOSTY, R.drawable.margy_ic_public, "Boosty", s(R.string.MargyDonateBoostyNote)));
        items.add(MargyRowCell.Factory.of(ID_FUNPAY, R.drawable.margy_ic_public, "FunPay", s(R.string.MargyDonateFunpayNote)));
        items.add(MargyRowCell.Factory.of(ID_GIFT, R.drawable.margy_ic_star, s(R.string.MargyDonateStars), s(R.string.MargyDonateStarsNote)));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(s(R.string.MargyDonateStepId)));
        items.add(MargyRowCell.Factory.of(ID_MY_ID, R.drawable.margy_ic_tag, String.valueOf(getUserConfig().getClientUserId()), s(R.string.MargyDonateIdNote)));
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(s(R.string.MargyDonateStepWrite)));
        items.add(MargyRowCell.Factory.of(ID_WRITE, R.drawable.margy_ic_chat, s(R.string.MargyDonateWrite), s(R.string.MargyDonateWriteNote)));
        items.add(UItem.asShadow(s(R.string.MargyDonateAfter)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_YOOMONEY:
                Browser.openUrl(getContext(), YOOMONEY);
                break;
            case ID_BOOSTY:
                Browser.openUrl(getContext(), BOOSTY);
                break;
            case ID_FUNPAY:
                Browser.openUrl(getContext(), FUNPAY);
                break;
            case ID_GIFT:
                openGift();
                break;
            case ID_MY_ID:
                AndroidUtilities.addToClipboard(String.valueOf(getUserConfig().getClientUserId()));
                BulletinFactory.of(this).createCopyBulletin(s(R.string.MargeletDonateCopied)).show();
                break;
            case ID_WRITE:
                Browser.openUrl(getContext(), WRITE);
                break;
        }
    }

    /**
     * Открывает окно покупки подарка за звёзды.
     *
     * Номер известен заранее, но человека может не быть в памяти приложения —
     * тогда окну нечего показывать. Поэтому если его нет, сначала спрашиваем
     * сервер по нику, и только потом открываем. Не вышло и это — открываем
     * переписку, дальше человек справится сам.
     */
    private void openGift() {
        if (getContext() == null) {
            return;
        }
        if (getMessagesController().getUser(MargeletConfig.DONATE_GIFT_USER) != null) {
            showDialog(new GiftSheet(getContext(), currentAccount, MargeletConfig.DONATE_GIFT_USER, null, null));
            return;
        }
        getMessagesController().getUserNameResolver().resolve(MargeletConfig.DONATE_GIFT_USERNAME, id -> {
            if (getContext() == null) {
                return;
            }
            if (id == null || id <= 0) {
                Browser.openUrl(getContext(), "https://t.me/" + MargeletConfig.DONATE_GIFT_USERNAME);
                return;
            }
            showDialog(new GiftSheet(getContext(), currentAccount, id, null, null));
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
