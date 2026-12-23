package speedmod;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

public class ItemSerum extends Item {
    private final int type, seconds;
    int lent = -1;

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
            boolean used = true;
            if (type < 0) Powers.addXp(p, 100);
            else if (type == 0) used = true;
            else if (seconds == 0) used = Powers.gainPower(p, type);
            else if (type != 0) Powers.boost(p, type, seconds);
            if (type == 0) Powers.lend(p, lent, seconds);
            if (used && !p.capabilities.isCreativeMode) stack.shrink(1);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }
}
