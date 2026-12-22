package speedmod;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

public class ItemSuit extends ItemArmor {
    public final int kind;

    public ItemSuit(int kind, EntityEquipmentSlot slot, String name) {
        super(ArmorMaterial.IRON, 0, slot);
        this.kind = kind;
        setRegistryName(SpeedMod.ID, name);
        setUnlocalizedName(SpeedMod.ID + "." + name);
        setCreativeTab(CreativeTabs.COMBAT);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot, String type) {
        String file = SpeedMod.SUITS[kind] + (slot == EntityEquipmentSlot.LEGS ? "_layer_2" : "_layer_1");
        if (slot == EntityEquipmentSlot.HEAD && stack.hasTagCompound()
                && stack.getTagCompound().getBoolean("maskOff")) file = "blank";
        return SpeedMod.ID + ":textures/models/armor/" + file + ".png";
    }
}
