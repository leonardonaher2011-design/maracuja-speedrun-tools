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
    public enum Type { MLG, CLUTCH, PEARL, COMBATE, PONTE }

    private static final int X = 0, Y = 100, Z = 0;
    /** {nome, item, quantidade}. Sem usar o item, a queda de 30+ blocos mata. */
    public static final String[][] MLGS = {
            {"Água", "water_bucket", "1"}, {"Teia", "cobweb", "4"},
            {"Barco", "oak_boat", "1"}, {"Feno", "hay_block", "4"},
            {"Slime", "slime_block", "4"}, {"Mel", "honey_block", "4"},
            {"Cama", "white_bed", "1"}, {"Escada", "ladder", "4"},
            {"Cipó", "vine", "4"}, {"Cipó retorcido", "twisting_vines", "4"},
            {"Andaime", "scaffolding", "4"}, {"Frutas doces", "sweet_berries", "4"},
            {"Pérola", "ender_pearl", "16"}};

    private Type current;
    private int ticks, mlg, floorTicks;
    public int height = 30;
    private ClientPlayerEntity trainee;
    private long startedAt;

    public static boolean isTrainingWorld(MinecraftClient c) {
        MinecraftServer s = c.getServer();
        return s != null && s.getSaveProperties().getLevelName().toLowerCase().startsWith("treino");
    }

    public void startMlg(MinecraftClient client, int index) {
        mlg = index;
        start(client, Type.MLG);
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
        floorTicks = 0;
        trainee = p;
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
                "forceload add -16 -16 16 48",
                "fill -15 129 -3 15 135 40 minecraft:air",
                "kill @e[tag=maracuja]",
                "fill -15 100 -15 15 100 15 minecraft:stone",
                "fill -15 101 -15 15 110 15 minecraft:air",
                "fill -3 100 37 3 100 43 minecraft:air");
        switch (type) {
            case MLG:
                String item = MLGS[mlg][1];
                // Escada e cipó precisam de parede; frutas doces precisam de grama
                if (item.equals("ladder") || item.equals("vine"))
                    run(client, "fill 1 101 0 1 106 0 minecraft:obsidian");
                if (item.equals("sweet_berries"))
                    run(client, "fill -3 100 -3 3 100 3 minecraft:grass_block");
                run(client, "replaceitem entity " + n + " hotbar.0 minecraft:" + item + " " + MLGS[mlg][2],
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
            case PONTE:
                // Plataformas a 30 blocos do chão, com 25 blocos de vão
                run(client, "fill -1 130 -2 1 130 0 minecraft:stone",
                        "fill -1 130 26 1 130 28 minecraft:gold_block",
                        "replaceitem entity " + n + " hotbar.0 minecraft:cobblestone 64",
                        "effect give " + n + " minecraft:resistance 600 4 true",
                        "tp " + n + " 0.5 131 -0.5 0 45");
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
        // Com respawn imediato, o jogador é recriado: isso também é falha
        if (p.getHealth() <= 0 || p != trainee) {
            say(client, "§cFalhou! Abra o menu para tentar de novo.");
            current = null;
            return;
        }
        if (++ticks < 20) return; // espera o teleporte e os mobs chegarem
        long time = System.currentTimeMillis() - startedAt;
        switch (current) {
            case MLG:
                // Sucesso = 1 segundo vivo perto do chão
                floorTicks = p.getY() < Y + 8 ? floorTicks + 1 : 0;
                if (floorTicks >= 20) {
                    best(client, "MLG " + MLGS[mlg][0] + " (altura)", height, true);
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
            case PONTE:
                if (p.getY() < 126) {
                    say(client, "§cCaiu! Tentando de novo.");
                    start(client, Type.PONTE);
                } else if (p.isOnGround() && client.world.getBlockState(p.getBlockPos().down()).getBlock() == Blocks.GOLD_BLOCK) {
                    best(client, "Ponte (menor ms)", time, false);
                    current = null;
                }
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
