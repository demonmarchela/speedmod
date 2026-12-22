package speedmod;

import net.minecraft.item.Item;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = SpeedMod.ID, name = "Speed Mod", version = "0.1", acceptedMinecraftVersions = "[1.12.2]")
public class SpeedMod {
    public static final String ID = "speedmod";
    public static SimpleNetworkWrapper NET;
    @SidedProxy(clientSide = "speedmod.ClientProxy", serverSide = "speedmod.CommonProxy")
    public static CommonProxy proxy;

    public static final Item HELMET = new ItemSuit(EntityEquipmentSlot.HEAD, "iskra_helmet");
    public static final Item CHEST = new ItemSuit(EntityEquipmentSlot.CHEST, "iskra_chest");
    public static final Item LEGS = new ItemSuit(EntityEquipmentSlot.LEGS, "iskra_legs");
    public static final Item BOOTS = new ItemSuit(EntityEquipmentSlot.FEET, "iskra_boots");

    public static final Item[] SERUMS = {
        new ItemSerum("serum_pure", 1, 0), new ItemSerum("serum_negative", 2, 0),
        new ItemSerum("serum_v9", 3, 60), new ItemSerum("serum_v10", 4, 90)
    };

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        NET = NetworkRegistry.INSTANCE.newSimpleChannel(ID);
        NET.registerMessage(KeyMessage.Handler.class, KeyMessage.class, 0, Side.SERVER);
        NET.registerMessage(HudMessage.Handler.class, HudMessage.class, 1, Side.CLIENT);
        MinecraftForge.EVENT_BUS.register(new Powers());
        MinecraftForge.EVENT_BUS.register(this);
        proxy.init();
    }

    @SubscribeEvent
    public void items(RegistryEvent.Register<Item> e) {
        e.getRegistry().registerAll(HELMET, CHEST, LEGS, BOOTS);
        e.getRegistry().registerAll(SERUMS);
    }
}
