package br.maracuja.speedrun;

import net.minecraft.advancement.Advancement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Cronômetro (tempo real) e splits da tentativa atual. Apenas lê o estado do jogo. */
public class Run {
    public static final String NETHER = "Nether", FORTRESS = "Fortaleza", BASTION = "Bastion",
            BLAZE = "Blaze Rod", EYE = "Olho do Ender", END = "End", DRAGON = "Dragão";

    private static final String[][] ADVANCEMENTS = {
            {NETHER, "story/enter_the_nether"}, {FORTRESS, "nether/find_fortress"},
            {BASTION, "nether/find_bastion"}, {END, "story/enter_the_end"}, {DRAGON, "end/kill_dragon"}};

    public final Map<String, Long> splits = new LinkedHashMap<>();
    public final long[] dimensionTime = new long[3];
    public boolean started, running, finished;
    private long accumulated, resumedAt, lastTick;
    private String worldId = "";
    private boolean wasDead, firstScan = true;
    private int ticks, manual;
    private double startX, startZ;
    private boolean hasStartPos;
    private final Set<String> ignored = new HashSet<>();
    private final ConcurrentLinkedQueue<Set<String>> scans = new ConcurrentLinkedQueue<>();

    public long elapsed() {
        return (accumulated + (running ? System.nanoTime() - resumedAt : 0)) / 1_000_000L;
    }

    public static String format(long ms) {
        return String.format("%02d:%02d:%02d.%03d", ms / 3_600_000, ms / 60_000 % 60, ms / 1000 % 60, ms % 1000);
    }

    public void toggle() {
        if (finished) return;
        if (running) {
            accumulated += System.nanoTime() - resumedAt;
            running = false;
            LiveSplit.send("pause");
        } else {
            resumedAt = System.nanoTime();
            running = true;
            LiveSplit.send(started ? "resume" : "starttimer");
            started = true;
        }
    }

    public void reset() {
        if (started && !finished) {
            Maracuja.config.resets++;
            Maracuja.config.save();
        }
        if (started) LiveSplit.send("reset");
        splits.clear();
        ignored.clear();
        scans.clear();
        Arrays.fill(dimensionTime, 0);
        started = running = finished = hasStartPos = false;
        firstScan = true;
        accumulated = 0;
        manual = 0;
    }

    public void manualSplit() {
        if (running) split("Manual " + (++manual));
    }

    private void split(String name) {
        if (!running || splits.containsKey(name)) return;
        long now = elapsed();
        splits.put(name, now);
        LiveSplit.send("split");
        if (name.equals(DRAGON)) finish(now);
    }

    private void finish(long time) {
        accumulated += System.nanoTime() - resumedAt;
        running = false;
        finished = true;
        Config c = Maracuja.config;
        c.history.add(format(time) + " " + splits);
        if (c.history.size() > 50) c.history.remove(0);
        if (c.bestTime == 0 || time < c.bestTime) {
            c.bestTime = time;
            c.bestSplits = new LinkedHashMap<>(splits);
        }
        c.save();
    }

    public static int dimensionIndex(World w) {
        if (w.getRegistryKey() == World.NETHER) return 1;
        if (w.getRegistryKey() == World.END) return 2;
        return 0;
    }

    public void tick(MinecraftClient client) {
        ClientPlayerEntity p = client.player;
        MinecraftServer server = client.getServer();
        if (p == null || client.world == null) return;

        boolean dead = p.getHealth() <= 0;
        if (dead && !wasDead) {
            Maracuja.config.deaths++;
            Maracuja.config.save();
        }
        wasDead = dead;

        // Splits automáticos só existem no mundo de um jogador
        if (server == null || server.getOverworld() == null || Training.isTrainingWorld(client)) return;

        String id = server.getSaveProperties().getLevelName() + "#" + server.getOverworld().getSeed();
        if (!id.equals(worldId)) {
            reset();
            worldId = id;
        }
        if (!hasStartPos) {
            startX = p.getX();
            startZ = p.getZ();
            hasStartPos = true;
            lastTick = System.nanoTime();
        }
        if (!started && Math.abs(p.getX() - startX) + Math.abs(p.getZ() - startZ) > 0.1) toggle();

        long now = System.nanoTime();
        if (running) dimensionTime[dimensionIndex(client.world)] += (now - lastTick) / 1_000_000L;
        lastTick = now;

        if (++ticks % 5 == 0) requestScan(server, p.getUuid());

        Set<String> done = scans.poll();
        if (done == null) return;
        if (p.inventory.count(Items.BLAZE_ROD) > 0) done.add(BLAZE);
        if (p.inventory.count(Items.ENDER_EYE) > 0) done.add(EYE);
        if (firstScan) {
            // Conquistas e itens que o mundo já tinha não contam como split
            ignored.addAll(done);
            firstScan = false;
            return;
        }
        for (String name : done) if (!ignored.contains(name)) split(name);
    }

    private void requestScan(MinecraftServer server, UUID uuid) {
        server.execute(() -> {
            ServerPlayerEntity sp = server.getPlayerManager().getPlayer(uuid);
            if (sp == null) return;
            Set<String> done = new LinkedHashSet<>();
            for (String[] a : ADVANCEMENTS) {
                Advancement adv = server.getAdvancementLoader().get(new Identifier("minecraft", a[1]));
                if (adv != null && sp.getAdvancementTracker().getProgress(adv).isDone()) done.add(a[0]);
            }
            scans.add(done);
        });
    }
}
