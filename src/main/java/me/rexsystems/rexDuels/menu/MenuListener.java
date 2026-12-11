package me.rexsystems.rexDuels.menu;

import me.rexsystems.rexDuels.RexDuels;
import me.rexsystems.rexDuels.kit.Kit;
import me.rexsystems.rexDuels.util.SchedulerUtils;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import java.util.Map;

public final class MenuListener implements Listener {

    private final RexDuels plugin;

    public MenuListener(RexDuels plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof KitMenu menu)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        String kitId = menu.kitAt(event.getRawSlot());
        if (kitId == null) {
            return;
        }
        Kit kit = plugin.kits().get(kitId);
        if (kit == null) {
            return;
        }
        if (!kit.allowed(player)) {
            plugin.duels().send(player, "kit-no-permission", Map.of("kit", kit.displayName()));
            return;
        }
        // Closing a window inside a click event is unsafe, so it waits for the player's next tick.
        SchedulerUtils.runForPlayerLater(plugin, player, () -> {
            player.closeInventory();
            Player target = Bukkit.getPlayer(menu.target());
            plugin.duels().sendRequest(player, target, kit, menu.wager());
        }, 1L);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof KitMenu) {
            event.setCancelled(true);
        }
    }
}
