package pl.chatwatch;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class ChatWatch implements ClientModInitializer {
    public static KeyBinding addKey;

    private static KeyBinding register(String name, InputUtil.Type type, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, type, code, "ChatWatch"));
    }

    @Override
    public void onInitializeClient() {
        Store.load();
        Discord.load();
        KeyBinding menu = register("Otworz menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M);
        KeyBinding toggle = register("Wlacz / wylacz moda", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K);
        KeyBinding clear = register("Wyczysc historie", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN);
        addKey = register("Dodaj wiadomosc z czatu", InputUtil.Type.MOUSE, GLFW.GLFW_MOUSE_BUTTON_MIDDLE);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Store.data.enabled) Purchases.tick(client);
            while (menu.wasPressed()) client.setScreen(new WatchScreen());
            while (toggle.wasPressed()) {
                Store.data.enabled = !Store.data.enabled;
                Store.save();
                Purchases.reset();
                if (Store.data.enabled) Discord.send("ChatWatch: test, polaczenie dziala");
                if (client.player != null) {
                    client.player.sendMessage(Text.literal(
                            Store.data.enabled ? "ChatWatch: WLACZONY" : "ChatWatch: WYLACZONY"), true);
                }
            }
            while (clear.wasPressed()) {
                Store.data.history.clear();
                Store.save();
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("ChatWatch: wyczyszczono historie"), true);
                }
            }
        });
    }
}
