package br.maracuja.speedrun;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.registry.Registry;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Desenha o painel. As linhas são refeitas no tick (20x/s), não a cada quadro. */
public class Hud {
    private static final String[] DIMS = {"Overworld", "Nether", "End"};
    private final List<String> lines = new ArrayList<>();
    private int frames, fps;
    private long fpsSince = System.currentTimeMillis();
    /** Alvo da bússola (X, Z) e a dimensão dele; null = desligado. */
    public static int[] target;

    public void update(MinecraftClient client) {
        lines.clear();
        ClientPlayerEntity p = client.player;
        if (p == null || client.world == null) return;
        Config c = Maracuja.config;
        Run run = Maracuja.run;
        int dim = Run.dimensionIndex(client.world);
        if (c.coords) lines.add(String.format("XYZ: %.1f %.1f %.1f", p.getX(), p.getY(), p.getZ()));
        if (c.facing) {
            String[] dirs = {"Sul", "Oeste", "Norte", "Leste"};
            float yaw = MathHelper.wrapDegrees(p.yaw);
            lines.add("Direção: " + dirs[Math.floorMod(Math.round(yaw / 90f), 4)] + String.format(" (%.0f°)", yaw));
        }
        if (c.dimension) lines.add("Dimensão: " + DIMS[dim]);
        if (c.biome) {
            Identifier id = Registry.BIOME.getId(client.world.getBiome(p.getBlockPos()));
            if (id != null) lines.add("Bioma: " + I18n.translate("biome." + id.getNamespace() + "." + id.getPath()));
        }
        if (c.fps) lines.add("FPS: " + fps);
        if (c.compass && target != null && target[2] == dim) {
            double dx = target[0] - p.getX(), dz = target[1] - p.getZ();
            float turn = MathHelper.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - p.yaw);
            String side = Math.abs(turn) < 3 ? "em frente" : String.format("%.0f° à %s", Math.abs(turn), turn > 0 ? "direita" : "esquerda");
            lines.add(String.format("Alvo: %.0f blocos, %s", Math.hypot(dx, dz), side));
        }
        if (c.stats) lines.add("Mortes: " + c.deaths + "  Resets: " + c.resets);
        if (c.splits) {
            for (Map.Entry<String, Long> e : run.splits.entrySet()) {
                Long best = c.bestSplits.get(e.getKey());
                String delta = "";
                if (best != null) {
                    long d = e.getValue() - best;
                    delta = String.format(" %s%+.1fs", d <= 0 ? "§a" : "§c", d / 1000.0);
                }
                lines.add("§d" + e.getKey() + "§r " + Run.format(e.getValue()) + delta);
            }
            if (run.started)
                for (int i = 0; i < 3; i++)
                    if (run.dimensionTime[i] > 0) lines.add("§7Tempo no " + DIMS[i] + ": " + Run.format(run.dimensionTime[i]));
        }
    }

    public void render(MatrixStack m) {
        frames++;
        long now = System.currentTimeMillis();
        if (now - fpsSince >= 1000) {
            fps = frames;
            frames = 0;
            fpsSince = now;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        Config c = Maracuja.config;
        if (!c.hud || client.options.debugEnabled || client.player == null) return;
        String time = c.timer ? "§l" + Run.format(Maracuja.run.elapsed()) : null;
        int count = lines.size() + (time != null ? 1 : 0);
        if (count == 0) return;
        int width = time != null ? client.textRenderer.getWidth(time) : 0;
        for (String s : lines) width = Math.max(width, client.textRenderer.getWidth(s));
        int w = width + 10, h = count * 10 + 6;
        int x = c.corner % 2 == 0 ? 4 : client.getWindow().getScaledWidth() - w - 4;
        int y = c.corner < 2 ? 4 : client.getWindow().getScaledHeight() - h - 4;
        DrawableHelper.fill(m, x, y, x + w, y + h, 0xB0101014);
        DrawableHelper.fill(m, x, y, x + 2, y + h, 0xFF9B59F6);
        int ty = y + 4;
        if (time != null) {
            client.textRenderer.drawWithShadow(m, time, x + 6, ty, 0xFFC9A0FF);
            ty += 10;
        }
        for (String s : lines) {
            client.textRenderer.drawWithShadow(m, s, x + 6, ty, 0xFFEEEEEE);
            ty += 10;
        }
    }
}
