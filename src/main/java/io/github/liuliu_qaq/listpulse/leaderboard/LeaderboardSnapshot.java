package io.github.liuliu_qaq.listpulse.leaderboard;

import java.util.List;

public record LeaderboardSnapshot(
        String boardId,
        String title,
        String totalLabel,
        String totalValue,
        List<LeaderboardEntry> entries,
        LeaderboardEntry personalEntry,
        int color,
        boolean showRanks,
        boolean totalBoard,
        double totalRaw,
        boolean visible
) {
}
