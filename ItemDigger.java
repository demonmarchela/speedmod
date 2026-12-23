package speedmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemPickaxe;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class ItemDigger extends ItemPickaxe {
    private final int mode;

    public ItemDigger(String name, int mode) {
        super(ToolMaterial.DIAMOND);
        this.mode = mode;
        setRegistryName(SpeedMod.ID, name);
        setUnlocalizedName(SpeedMod.ID + "." + name);
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, World world, IBlockState state, BlockPos pos, EntityLivingBase user) {
        if (!world.isRemote && user instanceof EntityPlayer && !user.isSneaking()) {
            EntityPlayer p = (EntityPlayer) user;
            if (mode == 1) area(stack, world, pos, p);
            else if (state.getBlock().getRegistryName().getResourcePath().contains("ore")) vein(stack, world, state.getBlock(), pos, p);
        }
        return super.onBlockDestroyed(stack, world, state, pos, user);
    }

    private void area(ItemStack stack, World world, BlockPos pos, EntityPlayer p) {
        Vec3d look = p.getLookVec();
        for (int a = -1; a <= 1; a++)
            for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                BlockPos at = Math.abs(look.y) > 0.7 ? pos.add(a, 0, b)
                    : Math.abs(look.x) > Math.abs(look.z) ? pos.add(0, a, b) : pos.add(a, b, 0);
                mine(stack, world, at, p);
            }
    }

    private void vein(ItemStack stack, World world, Block ore, BlockPos start, EntityPlayer p) {
        List<BlockPos> queue = new ArrayList<>();
        queue.add(start);
        for (int i = 0; i < queue.size() && queue.size() < 32; i++)
            for (EnumFacing f : EnumFacing.values()) {
                BlockPos n = queue.get(i).offset(f);
                if (world.getBlockState(n).getBlock() == ore && mine(stack, world, n, p)) queue.add(n);
            }
    }

    private boolean mine(ItemStack stack, World world, BlockPos at, EntityPlayer p) {
        IBlockState s = world.getBlockState(at);
        if (s.getBlockHardness(world, at) < 0 || getDestroySpeed(stack, s) <= 1 || world.getTileEntity(at) != null) return false;
        if (!p.isAllowEdit() || !world.isBlockModifiable(p, at)) return false;
        world.setBlockToAir(at);
        if (!p.capabilities.isCreativeMode) s.getBlock().harvestBlock(world, p, at, s, null, stack);
        return true;
    }
}
