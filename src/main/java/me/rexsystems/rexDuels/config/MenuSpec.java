package me.rexsystems.rexDuels.config;

import java.util.List;

/**
 * Layout of the kit picker menu.
 */
public record MenuSpec(
        String title,
        int rows,
        String filler,
        String kitName,
        List<String> kitLore,
        List<String> lockedLore
) {

    public static MenuSpec defaults() {
        return new MenuSpec(
                "<dark_gray>Pick a kit for <white>{target}",
                3,
                "GRAY_STAINED_GLASS_PANE",
                "{kit}",
                List.of("<gray>Click to challenge <white>{target}<gray>.", "<gray>Wager: <white>{wager}"),
                List.of("<red>You can't use this kit."));
    }

    public int size() {
        return Math.max(1, Math.min(6, rows)) * 9;
    }
}
