package pl.chatwatch.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.chatwatch.ChatWatch;
import pl.chatwatch.Store;

import java.util.List;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void chatwatch$click(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (ChatWatch.addKey.matchesMouse(button) && chatwatch$add(mouseX, mouseY)) cir.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void chatwatch$key(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (!ChatWatch.addKey.matchesKey(keyCode, scanCode)) return;
        MinecraftClient client = MinecraftClient.getInstance();
        double x = client.mouse.getX() * client.getWindow().getScaledWidth() / client.getWindow().getWidth();
        double y = client.mouse.getY() * client.getWindow().getScaledHeight() / client.getWindow().getHeight();
        if (chatwatch$add(x, y)) cir.setReturnValue(true);
    }

    @Unique
    private boolean chatwatch$add(double mouseX, double mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        ChatHudAccessor hud = (ChatHudAccessor) client.inGameHud.getChatHud();
        List<ChatHudLine.Visible> lines = hud.chatwatch$lines();
        int i = hud.chatwatch$index(hud.chatwatch$lineX(mouseX), hud.chatwatch$lineY(mouseY));
        if (i < 0 || i >= lines.size()) return false;

        // dluga wiadomosc zajmuje kilka linii - skladamy ja w calosc
        while (i > 0 && !lines.get(i).endOfEntry()) i--;
        int top = i;
        while (top + 1 < lines.size() && !lines.get(top + 1).endOfEntry()) top++;
        StringBuilder text = new StringBuilder();
        for (int j = top; j >= i; j--) {
            lines.get(j).content().accept((index, style, codePoint) -> {
                text.appendCodePoint(codePoint);
                return true;
            });
            if (j > i) text.append(' ');
        }

        boolean added = Store.add(text.toString());
        if (client.player != null) {
            client.player.sendMessage(Text.literal(added ? "ChatWatch: dodano" : "ChatWatch: juz dodane"), true);
        }
        return true;
    }
}
