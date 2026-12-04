package org.telegram.margelet;

import org.telegram.messenger.FileLog;
import org.telegram.ui.ActionBar.Theme;

/**
 * Тема по умолчанию — тёмная с зелёным акцентом.
 *
 * Своей темы не рисую: такая уже есть в самом телеграме. «Night» — чёрная
 * основа, а зелёный берётся её же готовым акцентом (0xff4ab841). Из
 * четырнадцати акцентов ночной темы зелёных два; второй, кроме зелёного,
 * красит сообщения в фиолетовый, поэтому взят этот.
 *
 * Ставится ровно один раз, при первом запуске. Если человек потом выберет
 * другую тему, форк в этот выбор больше не лезет.
 */
public class MargeletTheme {

    private static final int GREEN_ACCENT_ID = 2;

    public static void applyOnFirstLaunch() {
        try {
            if (!MargeletConfig.claimFirstLaunch()) {
                return;
            }
            Theme.ThemeInfo night = Theme.getTheme("Night");
            if (night == null) {
                return;
            }
            night.setCurrentAccentId(GREEN_ACCENT_ID);
            Theme.saveThemeAccents(night, true, false, true, false);
            Theme.applyTheme(night);
        } catch (Exception e) {
            // Тема — не то, ради чего стоит ронять запуск.
            FileLog.e(e);
        }
    }

    /**
     * Material You светлый днём и тёмный ночью, как телефон: дневная тема
     * светлая, ночная тёмная, переключение по системе. Делается один раз при
     * первом запуске с Material You (или когда его включают руками), дальше
     * выбор человека не трогаем.
     */
    public static void followSystemDayNight(boolean force) {
        try {
            if (!MargyYou.enabled()) {
                return;
            }
            android.content.SharedPreferences prefs = MargeletConfig.prefs();
            if (!force && prefs.getBoolean("md3_day_night", false)) {
                return;
            }
            prefs.edit().putBoolean("md3_day_night", true).apply();
            Theme.ThemeInfo night = Theme.getCurrentNightTheme();
            if (night == null || !night.isDark()) {
                night = Theme.getTheme("Night");
            }
            if (night != null) {
                Theme.setCurrentNightTheme(night);
            }
            Theme.ThemeInfo day = Theme.getCurrentTheme();
            if (day == null || day.isDark()) {
                Theme.ThemeInfo blue = Theme.getTheme("Blue");
                if (blue != null) {
                    Theme.applyTheme(blue, false);
                }
            }
            Theme.selectedAutoNightType = Theme.AUTO_NIGHT_TYPE_SYSTEM;
            Theme.saveAutoNightThemeConfig();
            Theme.checkAutoNightThemeConditions(true);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
