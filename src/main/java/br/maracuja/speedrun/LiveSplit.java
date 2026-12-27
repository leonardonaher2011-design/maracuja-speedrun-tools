package br.maracuja.speedrun;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Envia comandos ao componente LiveSplit Server (porta 16834), fora da thread do jogo. */
public final class LiveSplit {
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "maracuja-livesplit");
        t.setDaemon(true);
        return t;
    });

    public static void send(String command) {
        if (!Maracuja.config.liveSplit) return;
        EXEC.execute(() -> {
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress("127.0.0.1", 16834), 200);
                OutputStream out = s.getOutputStream();
                out.write((command + "\r\n").getBytes(StandardCharsets.UTF_8));
                out.flush();
            } catch (Exception ignored) {
                // LiveSplit fechado: segue sem integração
            }
        });
    }
}
