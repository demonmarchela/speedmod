package speedmod;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

public class ItemSuit extends ItemArmor {
    public ItemSuit(EntityEquipmentSlot slot, String name) {
        super(ArmorMaterial.IRON, 0, slot);
        setRegistryName(SpeedMod.ID, name);
        setUnlocalizedName(SpeedMod.ID + "." + name);
        setCreativeTab(CreativeTabs.COMBAT);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot, String type) {
        String file = slot == EntityEquipmentSlot.LEGS ? "iskra_layer_2" : "iskra_layer_1";
        if (slot == EntityEquipmentSlot.HEAD && stack.hasTagCompound()
                && stack.getTagCompound().getBoolean("maskOff")) file = "blank";
        return SpeedMod.ID + ":textures/models/armor/" + file + ".png";
    }
}
