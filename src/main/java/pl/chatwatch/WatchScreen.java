package pl.chatwatch;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

public class WatchScreen extends Screen {
    private boolean showWatched = false;
    private int scroll = 0;
    private final List<Integer> rowOwner = new ArrayList<>();

    public WatchScreen() {
        super(Text.literal("ChatWatch"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 155;
        addDrawableChild(ButtonWidget.builder(Text.literal("Historia"), b -> { showWatched = false; scroll = 0; })
                .dimensions(x, 22, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Dodane"), b -> { showWatched = true; scroll = 0; })
                .dimensions(x + 105, 22, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wyczysc historie"), b -> {
            Store.data.history.clear();
            Store.save();
            scroll = 0;
        }).dimensions(x + 210, 22, 100, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        context.drawCenteredTextWithShadow(textRenderer, Store.data.enabled ? "ChatWatch: WLACZONY" : "ChatWatch: WYLACZONY",
                width / 2, 8, Store.data.enabled ? 0x55FF55 : 0xFF5555);
        List<String> entries = showWatched ? Store.data.watched : Store.data.history;

        List<OrderedText> rows = new ArrayList<>();
        rowOwner.clear();
        for (int i = 0; i < entries.size(); i++) {
            for (OrderedText line : textRenderer.wrapLines(Text.literal(entries.get(i)), width - 40)) {
                rows.add(line);
                rowOwner.add(i);
            }
        }

        int visible = Math.max(1, (height - 70) / 12);
        scroll = Math.max(0, Math.min(scroll, rows.size() - visible));
        for (int i = scroll; i < rows.size() && i < scroll + visible; i++) {
            context.drawTextWithShadow(textRenderer, rows.get(i), 20, 50 + (i - scroll) * 12, 0xFFFFFF);
        }

        String hint = entries.isEmpty()
                ? (showWatched ? "Nic nie dodane: otworz czat i kliknij wiadomosc scrollem" : "Brak wpisow")
                : (showWatched ? "Kliknij prawym, zeby usunac" : "Najnowsze na gorze");
        context.drawCenteredTextWithShadow(textRenderer, hint, width / 2, height - 14, 0xAAAAAA);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (showWatched && button == 1 && mouseY >= 50) {
            int row = scroll + (int) ((mouseY - 50) / 12);
            if (row < rowOwner.size()) {
                Store.data.watched.remove((int) rowOwner.get(row));
                Store.save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        scroll -= (int) Math.signum(amount) * 3;
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
