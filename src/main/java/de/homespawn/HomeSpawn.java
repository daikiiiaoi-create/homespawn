package de.homespawn;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class HomeSpawn implements ModInitializer {
    static final int MAX_HOMES = 5;

    private static final SuggestionProvider<CommandSourceStack> HOME_NAMES = (ctx, builder) ->
            SharedSuggestionProvider.suggest(Store.homes(ctx.getSource().getPlayerOrException()).keySet(), builder);

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(Store::load);

        CommandRegistrationCallback.EVENT.register((d, registries, env) -> {
            d.register(literal("spawn").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                if (Store.data.spawn == null) return msg(p, "Es wurde noch kein Spawn festgelegt.");
                if (!Store.data.spawn.teleport(p)) return msg(p, "Die Dimension des Spawns gibt es nicht.");
                return 1;
            }));

            d.register(literal("setspawnpoint").requires(s -> s.hasPermission(2)).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                Store.data.spawn = Store.Pos.of(p);
                Store.save();
                msg(p, "Spawn gesetzt.");
                return 1;
            }));

            d.register(literal("sethome").then(argument("name", StringArgumentType.word()).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                String name = StringArgumentType.getString(c, "name");
                var homes = Store.homes(p);
                if (!homes.containsKey(name) && homes.size() >= MAX_HOMES)
                    return msg(p, "Du hast schon " + MAX_HOMES + " Homes. Lösche eins mit /delhome <name>.");
                homes.put(name, Store.Pos.of(p));
                Store.save();
                msg(p, "Home '" + name + "' gespeichert.");
                return 1;
            })));

            d.register(literal("home")
                    .executes(c -> {
                        ServerPlayer p = c.getSource().getPlayerOrException();
                        if (Store.homes(p).isEmpty()) return msg(p, "Noch keine Homes. Nutze /sethome <name>.");
                        HomeMenu.open(p);
                        return 1;
                    })
                    .then(argument("name", StringArgumentType.word()).suggests(HOME_NAMES).executes(c ->
                            goHome(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name")))));

            d.register(literal("delhome").then(argument("name", StringArgumentType.word()).suggests(HOME_NAMES).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                String name = StringArgumentType.getString(c, "name");
                if (Store.homes(p).remove(name) == null) return msg(p, "Kein Home namens '" + name + "'.");
                Store.save();
                msg(p, "Home '" + name + "' gelöscht.");
                return 1;
            })));
        });
    }

    static int goHome(ServerPlayer p, String name) {
        Store.Pos pos = Store.homes(p).get(name);
        if (pos == null) return msg(p, "Kein Home namens '" + name + "'.");
        if (!pos.teleport(p)) return msg(p, "Die Dimension dieses Homes gibt es nicht.");
        return 1;
    }

    private static int msg(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal(text));
        return 0;
    }
}
