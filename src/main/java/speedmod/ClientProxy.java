package speedmod;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.settings.KeyBinding;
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
    public void key(InputEvent.KeyInputEvent e) {
        for (int i = 0; i < keys.length; i++)
            if (keys[i].isPressed()) SpeedMod.NET.sendToServer(new KeyMessage(i));
    }

    @SubscribeEvent
    public void models(ModelRegistryEvent e) {
        for (Item item : new Item[]{SpeedMod.HELMET, SpeedMod.CHEST, SpeedMod.LEGS, SpeedMod.BOOTS})
            ModelLoader.setCustomModelResourceLocation(item, 0,
                new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
}
