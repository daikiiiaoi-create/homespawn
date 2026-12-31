package de.homespawn;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Kistenmenü auf Serverseite: Clients brauchen die Mod nicht. */
public class HomeMenu extends ChestMenu {
    private static final Item[] BEDS = {Items.RED_BED, Items.BLUE_BED, Items.LIME_BED, Items.YELLOW_BED, Items.PURPLE_BED};
    private static final int FIRST_SLOT = 2;
    private final List<String> names;

    private HomeMenu(int id, Inventory inv, SimpleContainer box, List<String> names) {
        super(MenuType.GENERIC_9x1, id, inv, box, 1);
        this.names = names;
    }

    static void open(ServerPlayer player) {
        List<String> names = new ArrayList<>(Store.homes(player).keySet());
        SimpleContainer box = new SimpleContainer(9);
        for (int i = 0; i < names.size() && i < BEDS.length; i++) {
            ItemStack bed = new ItemStack(BEDS[i]);
            bed.set(DataComponents.CUSTOM_NAME, Component.literal(names.get(i)));
            box.setItem(FIRST_SLOT + i, bed);
        }
        player.openMenu(new SimpleMenuProvider(
                (id, inv, p) -> new HomeMenu(id, inv, box, names),
                Component.literal("Deine Homes")));
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // super wird absichtlich nicht aufgerufen: nichts darf verschoben werden
        setCarried(ItemStack.EMPTY);
        sendAllDataToRemote();
        int index = slot - FIRST_SLOT;
        if (type != ClickType.PICKUP || index < 0 || index >= names.size()) return;
        if (player instanceof ServerPlayer sp) {
            sp.closeContainer();
            HomeSpawn.goHome(sp, names.get(index));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}
