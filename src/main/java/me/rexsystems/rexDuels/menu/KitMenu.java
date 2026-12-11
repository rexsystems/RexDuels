package me.rexsystems.rexDuels.menu;

import me.rexsystems.rexDuels.RexDuels;
import me.rexsystems.rexDuels.config.MenuSpec;
import me.rexsystems.rexDuels.config.Settings;
import me.rexsystems.rexDuels.duel.DuelManager;
import me.rexsystems.rexDuels.kit.Kit;
import me.rexsystems.rexDuels.util.TextParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Kit picker shown by {@code /duel <player>} when no kit is given. Clicking a kit sends the request.
 */
public final class KitMenu implements InventoryHolder {

    private final UUID target;
    private final String targetName;
    private final BigDecimal wager;
    private final Map<Integer, String> kitsBySlot = new HashMap<>();
    private Inventory inventory;

    private KitMenu(UUID target, String targetName, BigDecimal wager) {
        this.target = target;
        this.targetName = targetName;
        this.wager = wager == null ? BigDecimal.ZERO : wager;
    }

    public static void open(RexDuels plugin, Player viewer, Player target, BigDecimal wager) {
        Settings s = plugin.getConfigManager().settings();
        MenuSpec spec = s.menu();
        KitMenu menu = new KitMenu(target.getUniqueId(), target.getName(), wager);
        Map<String, String> values = DuelManager.vars(
                "target", target.getName(),
                "wager", menu.wager.signum() > 0 ? s.money(menu.wager) : s.message("no-wager"));
        Inventory inventory = Bukkit.createInventory(menu, spec.size(),
                TextParser.parse(DuelManager.fill(spec.title(), values)));
        menu.inventory = inventory;

        List<Kit> kits = new ArrayList<>(plugin.kits().all());
        // Kits with a fixed slot go first, the rest fill the free slots in order.
        for (Kit kit : kits) {
            if (kit.slot() >= 0 && kit.slot() < spec.size() && !menu.kitsBySlot.containsKey(kit.slot())) {
                menu.place(inventory, kit.slot(), kit, viewer, spec, values);
            }
        }
        int next = 0;
        for (Kit kit : kits) {
            if (menu.kitsBySlot.containsValue(kit.id())) {
                continue;
            }
            while (next < spec.size() && menu.kitsBySlot.containsKey(next)) {
                next++;
            }
            if (next >= spec.size()) {
                break;
            }
            menu.place(inventory, next, kit, viewer, spec, values);
        }
        Material fillerType = Material.matchMaterial(spec.filler());
        if (fillerType != null && !fillerType.isAir() && fillerType.isItem()) {
            ItemStack filler = new ItemStack(fillerType);
            ItemMeta meta = filler.getItemMeta();
            if (meta != null) {
                meta.displayName(Component.text(" "));
                filler.setItemMeta(meta);
            }
            for (int slot = 0; slot < spec.size(); slot++) {
                if (inventory.getItem(slot) == null) {
                    inventory.setItem(slot, filler);
                }
            }
        }
        viewer.openInventory(inventory);
    }

    private void place(Inventory inventory, int slot, Kit kit, Player viewer, MenuSpec spec, Map<String, String> values) {
        Material type = Material.matchMaterial(kit.icon());
        if (type == null || type.isAir() || !type.isItem()) {
            type = Material.IRON_SWORD;
        }
        Map<String, String> kitValues = new HashMap<>(values);
        kitValues.put("kit", kit.displayName());
        kitValues.put("id", kit.id());
        ItemStack icon = new ItemStack(type);
        ItemMeta meta = icon.getItemMeta();
        if (meta != null) {
            meta.displayName(line(spec.kitName(), kitValues));
            List<Component> lore = new ArrayList<>();
            for (String text : kit.allowed(viewer) ? spec.kitLore() : spec.lockedLore()) {
                lore.add(line(text, kitValues));
            }
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.values());
            icon.setItemMeta(meta);
        }
        inventory.setItem(slot, icon);
        kitsBySlot.put(slot, kit.id());
    }

    private static Component line(String text, Map<String, String> values) {
        return TextParser.parse(DuelManager.fill(text, values)).decoration(TextDecoration.ITALIC, false);
    }

    public String kitAt(int slot) {
        return kitsBySlot.get(slot);
    }

    public UUID target() {
        return target;
    }

    public String targetName() {
        return targetName;
    }

    public BigDecimal wager() {
        return wager;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
