package speedmod;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

public class ItemSerum extends Item {
    private final int type, seconds;

    public ItemSerum(String name, int type, int seconds) {
        this.type = type;
        this.seconds = seconds;
        setRegistryName(SpeedMod.ID, name);
        setUnlocalizedName(SpeedMod.ID + "." + name);
        setCreativeTab(CreativeTabs.COMBAT);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer p, EnumHand hand) {
        ItemStack stack = p.getHeldItem(hand);
        if (!world.isRemote) {
            NBTTagCompound d = Powers.data(p);
            if (type < 0) {
                Powers.addXp(p, 100);
            } else if (seconds == 0) {
                d.setInteger("baseType", type);
                d.setLong("tempUntil", 0);
            } else {
                d.setInteger("tempType", type);
                d.setLong("tempUntil", world.getTotalWorldTime() + seconds * 20L);
            }
            if (!p.capabilities.isCreativeMode) stack.shrink(1);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
