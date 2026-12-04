package org.telegram.ui;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;

import org.telegram.margelet.MargyMusic;
import org.telegram.margelet.MargyMusicOnline;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;

/** Общие действия над треком: меню, лайк, «показать в чате», похожее. */
final class MargyMusicActions {

    private MargyMusicActions() {}

    /**
     * Меню трека. Есть track или message (или оба). from: плейлист, из
     * которого трек можно убрать, или null.
     */
    static void menu(BaseFragment fragment, View anchor, MargyMusic.Track track, MessageObject message,
                     BulletinFactory bulletins, MargyMusic.Playlist from, Runnable changed) {
        if (fragment == null || anchor == null) return;
        if (message == null && track != null) message = MargyMusicTiles.message(track);
        final MessageObject msg = message;
        final MargyMusic.Track one = track != null ? track : MargyMusic.track(msg);
        if (one == null) return;
        final boolean liked = MargyMusic.isLiked(one);
        final ItemOptions options = ItemOptions.makeOptions(fragment, anchor);
        options.add(liked ? R.drawable.margy_ic_favorite_fill : R.drawable.margy_ic_favorite,
                LocaleController.getString(liked ? R.string.MargyUnlike : R.string.MargyLike),
                () -> like(one, msg, bulletins, changed));
        options.addIf(msg != null && MargyMusic.canAdd(msg), R.drawable.margy_ic_playlist_add,
                LocaleController.getString(R.string.MargyAddToPlaylist),
                () -> MargyPlaylistPicker.show(fragment.getParentActivity(), msg, bulletins));
        options.addIf(one.external() && MargyMusicOnline.available(), R.drawable.margy_ic_radio,
                LocaleController.getString(R.string.MargySimilar), () -> similar(one, bulletins));
        options.addIf(!one.external() && one.account == UserConfig.selectedAccount, R.drawable.margy_ic_chat,
                LocaleController.getString(R.string.MargyOpenInChat), () -> openInChat(fragment, one.dialogId, one.messageId));
        if (from != null) {
            options.add(R.drawable.margy_ic_playlist_remove, LocaleController.getString(
                    from.liked() ? R.string.MargyUnlike : R.string.MargyPlaylistRemove), true, () -> {
                if (from.liked()) {
                    MargyMusic.toggleLike(one, changed);
                } else {
                    MargyMusic.remove(from, one);
                    if (changed != null) changed.run();
                }
            });
        }
        options.setGravity(Gravity.RIGHT);
        options.show();
    }

    static void like(MargyMusic.Track track, MessageObject message, BulletinFactory bulletins, Runnable changed) {
        final Runnable done = () -> {
            final boolean now = track != null ? MargyMusic.isLiked(track) : MargyMusic.isLiked(message);
            if (bulletins != null) {
                bulletins.createSimpleBulletin(now ? R.raw.contact_check : R.raw.chats_infotip,
                        LocaleController.getString(now ? R.string.MargyLikedAdded : R.string.MargyLikedRemoved)).show();
            }
            if (changed != null) changed.run();
        };
        if (message != null && (track == null || !track.external())) {
            MargyMusic.toggleLike(message, done);
        } else {
            MargyMusic.toggleLike(track, done);
        }
    }

    static void openInChat(BaseFragment fragment, long dialogId, int messageId) {
        final Bundle args = new Bundle();
        if (dialogId > 0) args.putLong("user_id", dialogId);
        else args.putLong("chat_id", -dialogId);
        args.putInt("message_id", messageId);
        fragment.presentFragment(new ChatActivity(args));
    }

    /** Похожее на трек из сети: радио YouTube Music или рекомендации SoundCloud. */
    static void similar(MargyMusic.Track track, BulletinFactory bulletins) {
        MargyMusicOnline.related(track, 25, result -> {
            if (!result.ok || result.items.isEmpty()) {
                if (bulletins != null) {
                    bulletins.createSimpleBulletin(R.raw.chats_infotip, result.ok
                            ? LocaleController.getString(R.string.MargySearchNothing) : result.errorText()).show();
                }
                return;
            }
            final java.util.ArrayList<MargyMusic.Track> list = new java.util.ArrayList<>();
            list.add(track);
            list.addAll(result.items);
            MargyMusic.play(list, 0, null, LocaleController.getString(R.string.MargySimilar));
        });
    }
}
