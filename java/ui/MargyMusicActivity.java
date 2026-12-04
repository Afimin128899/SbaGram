package org.telegram.ui;

import android.content.Context;
import android.view.View;

import androidx.core.graphics.ColorUtils;

import org.telegram.margelet.MargyMusic;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;

/**
 * Музыка отдельным экраном: та же страница, что и во вкладке внизу, только со
 * стрелкой «назад». Открывается строкой в настройках Margy Gram и из плеера.
 */
public class MargyMusicActivity extends BaseFragment {

    private MargyMusicPage page;

    @Override
    public boolean onFragmentCreate() {
        MargyMusic.watch();
        return super.onFragmentCreate();
    }

    @Override
    public ActionBar createActionBar(Context context) {
        return null;
    }

    @Override
    public View createView(Context context) {
        page = new MargyMusicPage(context, new MargyMusicPage.Host() {
            @Override
            public BaseFragment fragment() {
                return MargyMusicActivity.this;
            }

            @Override
            public BulletinFactory bulletins() {
                return BulletinFactory.of(MargyMusicActivity.this);
            }

            @Override
            public boolean inTabs() {
                return false;
            }

            @Override
            public void back() {
                finishFragment();
            }
        });
        fragmentView = page;
        return page;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (page != null) page.onResume();
    }

    @Override
    public boolean onBackPressed(boolean invoked) {
        if (page != null && page.isSearching()) {
            if (invoked) page.closeSearch();
            return false;
        }
        return super.onBackPressed(invoked);
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public boolean isLightStatusBar() {
        return ColorUtils.calculateLuminance(Theme.getColor(Theme.key_windowBackgroundGray)) > 0.7f;
    }

    @Override
    public ArrayList<ThemeDescription> getThemeDescriptions() {
        final ArrayList<ThemeDescription> list = new ArrayList<>();
        final ThemeDescription.ThemeDescriptionDelegate delegate = () -> {
            if (page != null) page.updateColors();
        };
        list.add(new ThemeDescription(null, 0, null, null, null, delegate, Theme.key_windowBackgroundGray));
        list.add(new ThemeDescription(null, 0, null, null, null, delegate, Theme.key_windowBackgroundWhite));
        return list;
    }
}
