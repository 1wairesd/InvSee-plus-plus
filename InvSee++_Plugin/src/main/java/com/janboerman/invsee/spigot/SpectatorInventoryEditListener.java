package com.janboerman.invsee.spigot;

import com.janboerman.invsee.spigot.api.EnderSpectatorInventory;
import com.janboerman.invsee.spigot.api.MainSpectatorInventory;
import com.janboerman.invsee.spigot.api.Scheduler;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

public class SpectatorInventoryEditListener implements Listener {

    private static final String
            INVENTORY_EDIT_PERMISSION = "invseeplusplus.invsee.edit",
            ENDERCHEST_EDIT_PERMISSION = "invseeplusplus.endersee.edit";

    private final Scheduler scheduler;

    public SpectatorInventoryEditListener(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        Inventory inventory = event.getInventory(); //this is the top inventory from the view, not the clicked inventory!
        HumanEntity player = event.getWhoClicked();
        if ((inventory instanceof MainSpectatorInventory && !player.hasPermission(INVENTORY_EDIT_PERMISSION))
                || (inventory instanceof EnderSpectatorInventory && !player.hasPermission(ENDERCHEST_EDIT_PERMISSION))) {
            // A viewer without edit permission must not be able to change the spectated inventory at all.
            event.setCancelled(true);

            // Cancelling is not always enough for a hotbar swap (pressing a number key 1-9, or the off-hand
            // key while hovering a slot of the spectated inventory). Some server versions still let the
            // client's optimistic swap leak: the item visually lands in the viewer's own hotbar and, when the
            // window is dismissed with ESC, that item is kept - effectively duplicating it out of a view-only
            // inventory. Re-assert the authoritative server state to the viewer's client on the next tick, once
            // the click packet has finished processing, so no ghost/duped item can survive.
            ClickType click = event.getClick();
            if ((player instanceof Player) && (click == ClickType.NUMBER_KEY || click == ClickType.SWAP_OFFHAND)) {
                final Player viewer = (Player) player;
                scheduler.executeLaterGlobal(new Runnable() {
                    @Override
                    public void run() {
                        if (viewer.isOnline()) {
                            viewer.updateInventory();
                        }
                    }
                }, 1L);
            }
        }
    }

}
