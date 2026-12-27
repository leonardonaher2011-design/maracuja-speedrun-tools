package br.maracuja.speedrun;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.LiteralText;

/** Treinos. Só funcionam em mundos cujo nome começa com "Treino". */
public class Training {
    public enum Type { MLG, CLUTCH, PEARL, COMBATE }

    private static final int X = 0, Y = 100, Z = 0;
    private Type current;
    private int ticks, height = 30;
    private long startedAt;

    public static boolean isTrainingWorld(MinecraftClient c) {
        MinecraftServer s = c.getServer();
        return s != null && s.getSaveProperties().getLevelName().toLowerCase().startsWith("treino");
    }

    public void start(MinecraftClient client, Type type) {
        ClientPlayerEntity p = client.player;
        if (p == null) return;
        if (!isTrainingWorld(client)) {
            say(client, "§cCrie um mundo com nome começando em \"Treino\".");
            return;
        }
        String n = p.getGameProfile().getName();
        current = type;
        ticks = 0;
        startedAt = System.currentTimeMillis();
        run(client,
                "gamerule keepInventory true",
                "gamerule doImmediateRespawn true",
                "difficulty normal",
                "time set midnight",
                "gamemode survival " + n,
                "clear " + n,
                "effect clear " + n,
                "effect give " + n + " minecraft:instant_health 1 10 true",
                "tp " + n + " 0.5 101 0.5",
                "kill @e[tag=maracuja]",
                "fill -15 100 -15 15 100 15 minecraft:stone",
                "fill -15 101 -15 15 110 15 minecraft:air",
                "fill -3 100 37 3 100 43 minecraft:air");
        switch (type) {
            case MLG:
                run(client, "replaceitem entity " + n + " hotbar.0 minecraft:water_bucket",
                        "tp " + n + " 0.5 " + (Y + 1 + height) + " 0.5 0 60");
                break;
            case CLUTCH:
                run(client, "replaceitem entity " + n + " hotbar.0 minecraft:hay_block 4",
                        "tp " + n + " 0.5 " + (Y + 26) + " 0.5 0 60");
                break;
            case PEARL:
                run(client, "fill -3 100 37 3 100 43 minecraft:gold_block",
                        "replaceitem entity " + n + " hotbar.0 minecraft:ender_pearl 16",
                        "effect give " + n + " minecraft:resistance 600 4 true",
                        "tp " + n + " 0.5 101 0.5 0 -10");
                break;
            case COMBATE:
                run(client, "replaceitem entity " + n + " hotbar.0 minecraft:iron_sword",
                        "replaceitem entity " + n + " armor.chest minecraft:iron_chestplate");
                for (int i = -1; i <= 1; i++)
                    run(client, "summon minecraft:zombie " + (i * 4) + " 101 9 {Tags:[\"maracuja\"]}");
                break;
        }
        say(client, "§dTreino " + type + " iniciado!");
    }

    public void tick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        if (current == null || p == null || client.world == null) return;
        if (!isTrainingWorld(client)) {
            current = null;
            return;
        }
        if (p.getHealth() <= 0) {
            say(client, "§cFalhou! Abra o menu para tentar de novo.");
            current = null;
            return;
        }
        if (++ticks < 20) return; // espera o teleporte e os mobs chegarem
        long time = System.currentTimeMillis() - startedAt;
        switch (current) {
            case MLG:
                if (landed(p)) {
                    best(client, "MLG (maior altura)", height, true);
                    height += 5;
                    current = null;
                }
                break;
            case CLUTCH:
                if (landed(p)) {
                    best(client, "Clutch (menor ms)", time, false);
                    current = null;
                }
                break;
            case PEARL:
                if (p.isOnGround() && client.world.getBlockState(p.getBlockPos().down()).getBlock() == Blocks.GOLD_BLOCK) {
                    best(client, "Pearl (menor ms)", time, false);
                    current = null;
                }
                break;
            case COMBATE:
                for (Entity e : client.world.getEntities())
                    if (e instanceof HostileEntity && e.isAlive() && e.squaredDistanceTo(p) < 900) return;
                best(client, "Combate (menor ms)", time, false);
                current = null;
                break;
        }
    }

    private static boolean landed(ClientPlayerEntity p) {
        return p.getY() < Y + 6 && (p.isOnGround() || p.isTouchingWater());
    }

    private void best(MinecraftClient c, String key, long value, boolean higher) {
        Long old = Maracuja.config.records.get(key);
        boolean record = old == null || (higher ? value > old : value < old);
        if (record) {
            Maracuja.config.records.put(key, value);
            Maracuja.config.save();
        }
        say(c, "§aSucesso! " + key + ": " + value + (record ? " §d(recorde!)" : ""));
    }

    private static void run(MinecraftClient client, String... commands) {
        MinecraftServer s = client.getServer();
        s.execute(() -> {
            for (String cmd : commands) s.getCommandManager().execute(s.getCommandSource(), cmd);
        });
    }

    private static void say(MinecraftClient c, String msg) {
        c.player.sendMessage(new LiteralText(msg), false);
    }
}
