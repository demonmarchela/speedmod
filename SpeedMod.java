package speedmod;

import java.util.ArrayList;
import net.minecraft.creativetab.CreativeTabs;
import java.util.List;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

@Mod(modid = SpeedMod.ID, name = "Speed Mod", version = "0.3", acceptedMinecraftVersions = "[1.12.2]")
public class SpeedMod {
    public static final String ID = "speedmod";
    public static final String[] SUITS = {"iskra", "antipod", "klinok", "veteran", "miner"};
    public static SimpleNetworkWrapper NET;
    @SidedProxy(clientSide = "speedmod.ClientProxy", serverSide = "speedmod.CommonProxy")
    public static CommonProxy proxy;
    public static final List<Item> ITEMS = new ArrayList<>();

    public static Item RUBY, NAMED_PICK;

    static {
        String[] parts = {"_helmet", "_chest", "_legs", "_boots"};
        EntityEquipmentSlot[] slots = {EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET};
        for (int k = 0; k < SUITS.length; k++)
            for (int i = 0; i < 4; i++) ITEMS.add(new ItemSuit(k, slots[i], SUITS[k] + parts[i]));
        ITEMS.add(new ItemSerum("serum_pure", 1, 0));
        ITEMS.add(new ItemSerum("serum_negative", 2, 0));
        ITEMS.add(new ItemSerum("serum_v9", 3, 60));
        ITEMS.add(new ItemSerum("serum_v10", 4, 90));
        ITEMS.add(new ItemSerum("crystal", -1, 0));
        for (int i = 0; i < Skills.NAME.length; i++) {
            ItemSerum inj = new ItemSerum("inj_" + Skills.NAME[i], 0, 90);
            inj.lent = i;
            ITEMS.add(inj);
        }
        RUBY = new Item().setRegistryName(ID, "ruby").setUnlocalizedName(ID + ".ruby").setCreativeTab(CreativeTabs.MATERIALS);
        ITEMS.add(RUBY);
        ITEMS.add(new ItemDigger("drill", 1));
        ITEMS.add(new ItemDigger("vein_pick", 2));
        NAMED_PICK = new ItemDigger("flint_pick", 1);
        ITEMS.add(NAMED_PICK);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        NET = NetworkRegistry.INSTANCE.newSimpleChannel(ID);
        NET.registerMessage(KeyMessage.Handler.class, KeyMessage.class, 0, Side.SERVER);
        NET.registerMessage(HudMessage.Handler.class, HudMessage.class, 1, Side.CLIENT);
        NET.registerMessage(BoltMessage.Handler.class, BoltMessage.class, 2, Side.CLIENT);
        MinecraftForge.EVENT_BUS.register(new Powers());
        MinecraftForge.EVENT_BUS.register(this);
        proxy.init();
    }

    @SubscribeEvent
    public void items(RegistryEvent.Register<Item> e) {
        for (Item i : ITEMS) e.getRegistry().register(i);
    }
}
