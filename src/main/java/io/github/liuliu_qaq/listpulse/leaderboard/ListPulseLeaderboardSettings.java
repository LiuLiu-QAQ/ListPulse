package io.github.liuliu_qaq.listpulse.leaderboard;

import io.github.liuliu_qaq.listpulse.config.ListPulseConfig;
import io.github.liuliu_qaq.listpulse.i18n.ListPulseMessages;

public final class ListPulseLeaderboardSettings {
    private ListPulseLeaderboardSettings() {
    }

    public static boolean includeTotemDeaths() {
        return ListPulseConfig.includeTotemDeaths;
    }

    public static int vanillaTopCount() {
        return ListPulseConfig.leaderboardTopCount;
    }

    public static String totalTitle() {
        String title = ListPulseConfig.totalLeaderboardTitle;
        return title == null || title.isBlank() ? ListPulseMessages.get("board.total") : title;
    }
}
