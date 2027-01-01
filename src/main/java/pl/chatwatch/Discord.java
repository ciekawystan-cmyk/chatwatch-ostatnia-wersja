package pl.chatwatch;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Discord {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("chatwatch-webhook.txt");
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static String url = "";
    private static String userId = "";

    /** Linia 1: adres webhooka, linia 2: Twoje ID uzytkownika (do pinga). */
    public static void load() {
        try {
            if (!Files.exists(FILE)) {
                Files.writeString(FILE, "");
                return;
            }
            List<String> lines = Files.readAllLines(FILE);
            url = lines.size() > 0 ? lines.get(0).replace("\uFEFF", "").trim() : "";
            userId = lines.size() > 1 ? lines.get(1).trim() : "";
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void send(String message) {
        send(message, ItemStack.EMPTY);
    }

    public static void send(String message, ItemStack item) {
        load(); // czytamy za kazdym razem, nie trzeba restartowac gry
        if (!url.startsWith("https://")) {
            info("brak adresu webhooka w pliku " + FILE.toAbsolutePath());
            return;
        }
        try {
            String content = userId.isEmpty() ? message : "<@" + userId + "> " + message;
            byte[] icon = Icons.png(item);
            Map<String, Object> payload = new HashMap<>();
            payload.put("content", content);
            payload.put("allowed_mentions", Map.of("users", userId.isEmpty() ? List.of() : List.of(userId)));

            String boundary = "chatwatch" + System.nanoTime();
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            write(body, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"payload_json\"\r\n"
                    + "Content-Type: application/json\r\n\r\n" + new Gson().toJson(payload) + "\r\n");
            if (icon != null) {
                write(body, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"files[0]\"; "
                        + "filename=\"item.png\"\r\nContent-Type: image/png\r\n\r\n");
                body.write(icon);
                write(body, "\r\n");
            }
            write(body, "--" + boundary + "--\r\n");

            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                    .build();
            // w tle, zeby gra sie nie zacinala
            HTTP.sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((response, error) -> {
                if (error != null) info("nie mozna polaczyc z Discordem: " + error.getClass().getSimpleName());
                else if (response.statusCode() >= 300) info("Discord odrzucil, blad " + response.statusCode());
                else info("wyslano na Discorda");
            });
        } catch (Exception e) {
            info("zly adres webhooka");
        }
    }

    private static void write(ByteArrayOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.UTF_8));
    }

    /** Napis na czacie, widoczny tylko dla Ciebie. */
    private static void info(String text) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.execute(() -> client.inGameHud.getChatHud().addMessage(Text.literal("[ChatWatch] " + text)));
    }
}
