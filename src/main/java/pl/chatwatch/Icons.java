package pl.chatwatch;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.Sprite;
import net.minecraft.item.ItemStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Optional;

public class Icons {
    /** Tekstura przedmiotu powiekszona do 128x128 jako PNG, albo null. */
    public static byte[] png(ItemStack stack) {
        if (stack.isEmpty()) return null;
        try {
            MinecraftClient client = MinecraftClient.getInstance();
            Sprite sprite = client.getItemRenderer().getModel(stack, null, null, 0).getParticleSprite();
            Identifier id = sprite.getContents().getId();
            Identifier file = new Identifier(id.getNamespace(), "textures/" + id.getPath() + ".png");
            Optional<Resource> resource = client.getResourceManager().getResource(file);
            if (resource.isEmpty()) return null;
            try (InputStream in = resource.get().getInputStream()) {
                BufferedImage source = ImageIO.read(in);
                // animowane tekstury to pasek klatek - bierzemy pierwsza
                int side = Math.min(source.getWidth(), source.getHeight());
                BufferedImage big = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = big.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(source, 0, 0, 128, 128, 0, 0, side, side, null);
                g.dispose();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                ImageIO.write(big, "png", out);
                return out.toByteArray();
            }
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
