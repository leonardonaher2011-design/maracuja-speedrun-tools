package br.maracuja.speedrun;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/** Preferências e recordes, salvos em config/maracuja.json. */
public class Config {
    public boolean hud = true, timer = true, coords = true, facing = true, dimension = true,
            fps = true, biome = true, splits = true, stats = true, compass = true, liveSplit = false;
    public int corner = 0; // 0 sup. esq., 1 sup. dir., 2 inf. esq., 3 inf. dir.
    public int deaths = 0, resets = 0;
    public long bestTime = 0;
    public Map<String, Long> bestSplits = new LinkedHashMap<>();
    public Map<String, Long> records = new LinkedHashMap<>();
    public List<String> history = new ArrayList<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static File file() {
        return new File(FabricLoader.getInstance().getGameDirectory(), "config/maracuja.json");
    }

    public static Config load() {
        File f = file();
        if (f.exists()) {
            try (Reader r = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
                Config c = GSON.fromJson(r, Config.class);
                if (c != null) return c;
            } catch (Exception e) {
                System.err.println("[Maracuja] Erro ao ler config: " + e);
                f.renameTo(new File(f.getPath() + ".bak"));
            }
        }
        return new Config();
    }

    public void save() {
        try {
            file().getParentFile().mkdirs();
            try (Writer w = Files.newBufferedWriter(file().toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(this, w);
            }
        } catch (Exception e) {
            System.err.println("[Maracuja] Erro ao salvar config: " + e);
        }
    }
}
