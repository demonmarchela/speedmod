package speedmod;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

public class ClientProxy extends CommonProxy {
    private final KeyBinding[] keys = {
        new KeyBinding("key.speedmod.up", Keyboard.KEY_R, "Speed Mod"),
        new KeyBinding("key.speedmod.down", Keyboard.KEY_Z, "Speed Mod"),
        new KeyBinding("key.speedmod.bolt", Keyboard.KEY_G, "Speed Mod"),
        new KeyBinding("key.speedmod.mask", Keyboard.KEY_V, "Speed Mod")
    };

    @Override
    public void init() {
        for (KeyBinding k : keys) ClientRegistry.registerKeyBinding(k);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || !HudMessage.suit) return;
        Minecraft mc = Minecraft.getMinecraft();
        int t = HudMessage.type, color = 0xFF000000 | SpeedType.COLOR[t], max = SpeedType.MAX[t];
        int x = 8, y = e.getResolution().getScaledHeight() - 24;
        String text = I18n.format("speedmod.type." + t) + "  " + HudMessage.level + "/" + max;
        if (HudMessage.seconds > 0) text += "  " + HudMessage.seconds + "s";
        Gui.drawRect(x - 4, y - 16, x + Math.max(max * 11, mc.fontRenderer.getStringWidth(text)) + 4, y + 14, 0x90000000);
        mc.fontRenderer.drawStringWithShadow(text, x, y - 12, color);
        for (int i = 0; i < max; i++) {
            int h = 6 + i * 2;
            Gui.drawRect(x + i * 11, y + 12 - h, x + i * 11 + 8, y + 12, i < HudMessage.level ? color : 0xFF404040);
        }
    }

    @SubscribeEvent
    public void key(InputEvent.KeyInputEvent e) {
        for (int i = 0; i < keys.length; i++)
            if (keys[i].isPressed()) SpeedMod.NET.sendToServer(new KeyMessage(i));
    }

    @SubscribeEvent
    public void models(ModelRegistryEvent e) {
        for (Item item : SpeedMod.SERUMS)
            ModelLoader.setCustomModelResourceLocation(item, 0,
                new ModelResourceLocation(item.getRegistryName(), "inventory"));
        for (Item item : new Item[]{SpeedMod.HELMET, SpeedMod.CHEST, SpeedMod.LEGS, SpeedMod.BOOTS})
            ModelLoader.setCustomModelResourceLocation(item, 0,
                new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
}
