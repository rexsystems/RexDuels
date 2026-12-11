package me.rexsystems.rexDuels.config;

import me.rexsystems.rexDuels.util.Money;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One immutable read of config.yml. A reload swaps in a new instance.
 */
public record Settings(
        boolean enabled,
        int requestTimeoutSeconds,
        String defaultKit,
        boolean kitMenu,
        List<String> disabledWorlds,
        int countdownSeconds,
        boolean freezeCountdown,
        int timeLimitSeconds,
        int endDelaySeconds,
        boolean preventDeath,
        boolean allowItemDrop,
        boolean allowBuild,
        boolean hunger,
        boolean blockCommands,
        List<String> allowedCommands,
        boolean broadcastResult,
        boolean wagerEnabled,
        BigDecimal wagerMin,
        BigDecimal wagerMax,
        BigDecimal wagerTaxPercent,
        boolean compactNumbers,
        String currencyFormat,
        int topSize,
        String countdownTitle,
        String countdownSubtitle,
        String fightTitle,
        String fightSubtitle,
        MenuSpec menu,
        Map<String, SoundSpec> sounds,
        Map<String, String> messages,
        List<String> help,
        List<String> adminHelp,
        List<String> statsLines
) {

    public String money(BigDecimal amount) {
        String number = Money.format(amount, compactNumbers);
        String format = currencyFormat == null || currencyFormat.isBlank() ? "{amount}" : currencyFormat;
        return format.replace("{amount}", number);
    }

    public boolean worldDisabled(String world) {
        if (world == null) {
            return false;
        }
        for (String name : disabledWorlds) {
            if (name != null && name.equalsIgnoreCase(world)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param root the command without the slash or a namespace, lower case
     */
    public boolean commandAllowed(String root) {
        for (String allowed : allowedCommands) {
            if (allowed != null && allowed.equalsIgnoreCase(root)) {
                return true;
            }
        }
        return false;
    }

    public SoundSpec sound(String key) {
        return sounds.get(key.toLowerCase(Locale.ROOT));
    }

    public String message(String path) {
        return messages.getOrDefault(path, "");
    }

    public String prefix() {
        return message("prefix");
    }

    public String prefixed(String path) {
        return withPrefix(message(path));
    }

    public String withPrefix(String text) {
        return text.replace("<prefix>", prefix()).replace("{prefix}", prefix());
    }
}
