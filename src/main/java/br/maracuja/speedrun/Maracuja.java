package br.maracuja.speedrun;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Ponto de entrada: atalhos, ticks e HUD. */
public class Maracuja implements ClientModInitializer {
    public static Config config;
    public static final Run run = new Run();
    public static final Training training = new Training();
    private final Hud hud = new Hud();

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyBinding timer = key("timer", GLFW.GLFW_KEY_K), toggleHud = key("hud", GLFW.GLFW_KEY_H),
                menu = key("menu", GLFW.GLFW_KEY_O), split = key("split", GLFW.GLFW_KEY_J),
                reset = key("reset", GLFW.GLFW_KEY_U);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (timer.wasPressed()) run.toggle();
            while (split.wasPressed()) run.manualSplit();
            while (reset.wasPressed()) run.reset();
            while (toggleHud.wasPressed()) {
                config.hud = !config.hud;
                config.save();
            }
            while (menu.wasPressed()) client.openScreen(new MenuScreen());
            run.tick(client);
            training.tick(client);
            hud.update(client);
        });
        HudRenderCallback.EVENT.register((matrices, delta) -> hud.render(matrices));
    }

    private static KeyBinding key(String name, int code) {
        return KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.maracuja." + name, InputUtil.Type.KEYSYM, code, "category.maracuja"));
    }
}
