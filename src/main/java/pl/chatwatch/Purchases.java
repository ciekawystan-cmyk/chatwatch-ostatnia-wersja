package pl.chatwatch;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Po komunikacie o zakupie porownuje eq sprzed zakupu z eq po nim. */
public class Purchases {
    private record Item(int count, ItemStack stack) {}

    private static class Buy {
        final String message;
        final Map<String, Item> before;
        int ticks = 0;

        Buy(String message, Map<String, Item> before) {
            this.message = message;
            this.before = before;
        }
    }

    // eq z ostatnich 2 sekund, bo przedmiot moze przyjsc przed komunikatem
    private static final ArrayDeque<Map<String, Item>> history = new ArrayDeque<>();
    private static final List<Buy> pending = new ArrayList<>();

    public static void bought(String message) {
        Map<String, Item> before = history.peekFirst();
        pending.add(new Buy(message, before == null ? null : new HashMap<>(before)));
    }

    public static void reset() {
        history.clear();
        pending.clear();
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.player.age < 100) {
            history.clear();
            return;
        }
        Map<String, Item> current = snapshot(client.player);
        history.addLast(current);
        while (history.size() > 40) history.removeFirst();

        for (Buy buy : pending) buy.ticks++;
        // po 3 sekundach chwilowe przedmioty z menu juz znikaja
        while (!pending.isEmpty() && pending.get(0).ticks >= 60) {
            finish(pending.remove(0), current);
        }
    }

    private static void finish(Buy buy, Map<String, Item> current) {
        List<String> names = new ArrayList<>();
        ItemStack icon = ItemStack.EMPTY;
        if (buy.before != null) {
            for (Map.Entry<String, Item> e : current.entrySet()) {
                Item old = buy.before.get(e.getKey());
                int added = e.getValue().count() - (old == null ? 0 : old.count());
                if (added <= 0) continue;
                names.add(e.getValue().stack().getName().getString() + " x" + added);
                if (icon.isEmpty()) icon = e.getValue().stack();
            }
        }
        // zeby nastepny zakup nie policzyl tych samych przedmiotow
        for (Buy other : pending) {
            if (other.before != null) other.before.putAll(current);
        }
        String text = buy.message + " → "
                + (names.isEmpty() ? "(nie widze nowego przedmiotu w eq)" : String.join(", ", names));
        Store.record(text);
        Discord.send(text, icon);
    }

    private static Map<String, Item> snapshot(PlayerEntity player) {
        Map<String, Item> items = new HashMap<>();
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            String key = stack.getItem().getTranslationKey() + "|" + stack.getName().getString();
            Item old = items.get(key);
            items.put(key, new Item(stack.getCount() + (old == null ? 0 : old.count()), stack.copy()));
        }
        return items;
    }
}
