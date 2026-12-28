package br.maracuja.speedrun;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;

import java.util.Map;
import java.util.function.BooleanSupplier;

/** Menu do mod: HUD, treino, calculadora do Nether e recordes. */
public class MenuScreen extends Screen {
    private enum Tab { HUD, TREINO, MLG, NETHER, RECORDES }

    private static Tab tab = Tab.HUD;
    private TextFieldWidget xField, zField;
    private String result = "Digite X e Z e escolha a conversão.";

    public MenuScreen() {
        super(new LiteralText("Maracuja Speedrun Tools"));
    }

    @Override
    protected void init() {
        xField = zField = null;
        int i = 0;
        for (Tab t : Tab.values())
            button(width / 2 - 162 + i++ * 65, 24, 63, (tab == t ? "§d" : "") + t.name(), () -> {
                tab = t;
                reopen();
            });
        Config c = Maracuja.config;
        if (tab == Tab.HUD) {
            toggle(0, "HUD", () -> c.hud, () -> c.hud = !c.hud);
            toggle(1, "Cronômetro", () -> c.timer, () -> c.timer = !c.timer);
            toggle(2, "Coordenadas", () -> c.coords, () -> c.coords = !c.coords);
            toggle(3, "Direção", () -> c.facing, () -> c.facing = !c.facing);
            toggle(4, "Dimensão", () -> c.dimension, () -> c.dimension = !c.dimension);
            toggle(5, "FPS", () -> c.fps, () -> c.fps = !c.fps);
            toggle(6, "Bioma", () -> c.biome, () -> c.biome = !c.biome);
            toggle(7, "Splits", () -> c.splits, () -> c.splits = !c.splits);
            toggle(8, "Mortes/Resets", () -> c.stats, () -> c.stats = !c.stats);
            toggle(9, "Bússola", () -> c.compass, () -> c.compass = !c.compass);
            toggle(10, "LiveSplit", () -> c.liveSplit, () -> c.liveSplit = !c.liveSplit);
            button(width / 2 + 2, 52 + 5 * 22, 150, "Mudar canto do HUD", () -> {
                c.corner = (c.corner + 1) % 4;
                c.save();
            });
        } else if (tab == Tab.TREINO) {
            int row = 0;
            for (Training.Type t : Training.Type.values()) {
                if (t == Training.Type.MLG) continue;
                button(width / 2 - 75, 56 + row++ * 24, 150, "Treinar " + t.name(), () -> {
                    client.openScreen(null);
                    Maracuja.training.start(client, t);
                });
            }
        } else if (tab == Tab.MLG) {
            for (int m = 0; m < Training.MLGS.length; m++) {
                int index = m;
                button(width / 2 - 152 + m % 2 * 154, 48 + m / 2 * 20, 150, Training.MLGS[m][0], () -> {
                    client.openScreen(null);
                    Maracuja.training.startMlg(client, index);
                });
            }
            button(width / 2 + 2, 48 + 6 * 20, 150, "§dAleatório", () -> {
                client.openScreen(null);
                Maracuja.training.startMlg(client, new java.util.Random().nextInt(Training.MLGS.length));
            });
            Training tr = Maracuja.training;
            button(width / 2 - 152, 48 + 7 * 20, 150, "Altura -10 (atual: " + tr.height + ")", () -> {
                tr.height = Math.max(30, tr.height - 10);
                reopen();
            });
            button(width / 2 + 2, 48 + 7 * 20, 150, "Altura +10", () -> {
                tr.height = Math.min(120, tr.height + 10);
                reopen();
            });
        } else if (tab == Tab.NETHER) {
            xField = field(width / 2 - 105, "X");
            zField = field(width / 2 + 5, "Z");
            button(width / 2 - 154, 100, 150, "Overworld → Nether", () -> convert(false));
            button(width / 2 + 4, 100, 150, "Nether → Overworld", () -> convert(true));
            button(width / 2 - 75, 124, 150, "Desligar bússola", () -> Hud.target = null);
        }
        button(width / 2 - 75, height - 28, 150, "Fechar", () -> client.openScreen(null));
    }

    private TextFieldWidget field(int x, String name) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, 70, 100, 20, new LiteralText(name));
        children.add(f);
        return f;
    }

    /** Converte e aponta a bússola para o resultado, na dimensão de destino. */
    private void convert(boolean fromNether) {
        try {
            int x = Integer.parseInt(xField.getText().trim()), z = Integer.parseInt(zField.getText().trim());
            int nx = fromNether ? x * 8 : Math.floorDiv(x, 8), nz = fromNether ? z * 8 : Math.floorDiv(z, 8);
            Hud.target = new int[]{nx, nz, fromNether ? 0 : 1};
            result = "No " + (fromNether ? "Overworld" : "Nether") + ": X " + nx + "  Z " + nz + " (bússola ativada)";
        } catch (NumberFormatException e) {
            result = "Use apenas números inteiros.";
        }
    }

    private void toggle(int i, String name, BooleanSupplier value, Runnable flip) {
        int x = width / 2 + (i % 2 == 0 ? -152 : 2), y = 52 + i / 2 * 22;
        button(x, y, 150, name + ": " + (value.getAsBoolean() ? "§aligado" : "§7desligado"), () -> {
            flip.run();
            Maracuja.config.save();
            reopen();
        });
    }

    private void button(int x, int y, int w, String label, Runnable action) {
        addButton(new ButtonWidget(x, y, w, 20, new LiteralText(label), b -> action.run()));
    }

    private void reopen() {
        client.openScreen(new MenuScreen());
    }

    private void center(MatrixStack m, String s, int y, int color) {
        textRenderer.drawWithShadow(m, s, (width - textRenderer.getWidth(s)) / 2f, y, color);
    }

    @Override
    public void render(MatrixStack m, int mouseX, int mouseY, float delta) {
        renderBackground(m);
        center(m, "Maracuja Speedrun Tools", 9, 0xFFB57BFF);
        if (tab == Tab.NETHER) {
            center(m, "X (esquerda) e Z (direita)", 56, 0xFFAAAAAA);
            xField.render(m, mouseX, mouseY, delta);
            zField.render(m, mouseX, mouseY, delta);
            center(m, result, 152, 0xFFFFFFFF);
        } else if (tab == Tab.RECORDES) {
            Config c = Maracuja.config;
            int y = 56;
            center(m, "Melhor run: " + (c.bestTime == 0 ? "nenhuma" : Run.format(c.bestTime)), y, 0xFFFFFFFF);
            for (Map.Entry<String, Long> e : c.records.entrySet())
                center(m, e.getKey() + ": " + e.getValue(), y += 12, 0xFFDDDDDD);
            y += 8;
            for (int i = c.history.size() - 1; i >= 0 && y < height - 50; i--) {
                String h = c.history.get(i);
                center(m, h.substring(0, Math.min(h.length(), 12)), y += 11, 0xFF999999);
            }
        }
        super.render(m, mouseX, mouseY, delta);
    }
}
