package pl.chatwatch;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Store {
    public static class Data {
        public boolean enabled = true;
        public List<String> watched = new ArrayList<>();
        public List<String> history = new ArrayList<>();
    }

    public static Data data = new Data();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("chatwatch.json");

    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘʀꜱᴛᴜᴠᴡʏᴢᴌ";
    private static final String PLAIN = "abcdefghijklmnoprstuvwyzl";

    /** Sam tekst: bez kolorow, ozdobnych czcionek i polskich znakow. */
    static String plain(String s) {
        String t = s.replaceAll("§.", "");
        for (int i = 0; i < SMALL.length(); i++) t = t.replace(SMALL.charAt(i), PLAIN.charAt(i));
        return Normalizer.normalize(t, Normalizer.Form.NFKD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replace('ł', 'l')
                .replaceAll("\\s+", " ")
                .trim();
    }

    /** Liczby (ceny, ilosci) zamieniane na #, zeby inna cena tez pasowala. */
    public static String normalize(String s) {
        return plain(s).replaceAll("\\d+([ .,:]\\d+)*(\\s?(k|m|mln|tys)\\b)?", "#");
    }

    public static boolean add(String message) {
        String pattern = normalize(message);
        if (pattern.isEmpty() || data.watched.contains(pattern)) return false;
        data.watched.add(pattern);
        save();
        return true;
    }

    public static void onMessage(String message) {
        if (!data.enabled) return;
        // zakup wysylamy zawsze, bez dodawania scrollem; startsWith, zeby czat graczy nie pingowal
        if (plain(message).startsWith("pomyslnie zakupiles")) {
            Purchases.bought(message.replaceAll("§.", ""));
            return;
        }
        String text = normalize(message);
        if (data.watched.stream().map(Store::normalize).noneMatch(text::contains)) return;
        String clean = message.replaceAll("§.", "");
        // zakup: czekamy chwile, zeby zobaczyc co doszlo do eq
        if (!failed(message) && plain(message).contains("kupiles")) Purchases.bought(clean);
        else record(clean);
    }

    public static void record(String message) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM HH:mm"));
        data.history.add(0, "[" + time + "] " + message);
        while (data.history.size() > 500) data.history.remove(data.history.size() - 1);
        save();
    }

    static boolean failed(String message) {
        String t = plain(message);
        return t.contains("nie udalo") || t.contains("nie kupi")
                || t.contains("usuniety albo sprzedany");
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = new Gson().fromJson(Files.readString(FILE), Data.class);
                if (d != null) data = d;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(data));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
