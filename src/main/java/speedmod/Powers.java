package speedmod;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class Powers {
    private static final UUID SPEED_ID = UUID.fromString("7a1c2f6e-3b5d-4f0a-9c8e-1d2b3a4c5e6f");
    private static final int MAX = 5;

    static boolean fullSuit(EntityPlayer p) {
        return p.getItemStackFromSlot(EntityEquipmentSlot.HEAD).getItem() == SpeedMod.HELMET
            && p.getItemStackFromSlot(EntityEquipmentSlot.CHEST).getItem() == SpeedMod.CHEST
            && p.getItemStackFromSlot(EntityEquipmentSlot.LEGS).getItem() == SpeedMod.LEGS
            && p.getItemStackFromSlot(EntityEquipmentSlot.FEET).getItem() == SpeedMod.BOOTS;
    }

    static void use(EntityPlayer p, int action) {
        if (action == 3) {
            ItemStack h = p.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
            if (h.getItem() != SpeedMod.HELMET) return;
            if (!h.hasTagCompound()) h.setTagCompound(new NBTTagCompound());
            h.getTagCompound().setBoolean("maskOff", !h.getTagCompound().getBoolean("maskOff"));
            return;
        }
        if (!fullSuit(p)) return;
        NBTTagCompound d = p.getEntityData();
        if (action == 0 || action == 1) {
            int level = Math.max(0, Math.min(MAX, d.getInteger("speedLevel") + (action == 0 ? 1 : -1)));
            d.setInteger("speedLevel", level);
            p.sendStatusMessage(new TextComponentString("Speed: " + level + "/" + MAX), true);
        } else if (action == 2 && p.world.getTotalWorldTime() >= d.getLong("boltReady")) {
            d.setLong("boltReady", p.world.getTotalWorldTime() + 40);
            bolt(p);
        }
    }

    private static void bolt(EntityPlayer p) {
        Vec3d start = p.getPositionEyes(1F);
        Vec3d end = start.add(p.getLookVec().scale(32));
        RayTraceResult wall = p.world.rayTraceBlocks(start, end);
        if (wall != null) end = wall.hitVec;
        EntityLivingBase target = null;
        Vec3d hit = end;
        double best = start.distanceTo(end);
        AxisAlignedBB area = new AxisAlignedBB(start.x, start.y, start.z, end.x, end.y, end.z).grow(1);
        for (EntityLivingBase e : p.world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (e == p) continue;
            RayTraceResult r = e.getEntityBoundingBox().grow(0.3).calculateIntercept(start, end);
            if (r != null && start.distanceTo(r.hitVec) < best) {
                best = start.distanceTo(r.hitVec);
                target = e;
                hit = r.hitVec;
            }
        }
        // true = visual only, no fire
        p.world.addWeatherEffect(new EntityLightningBolt(p.world, hit.x, hit.y, hit.z, true));
        if (target != null) target.attackEntityFrom(DamageSource.LIGHTNING_BOLT, 8F);
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        EntityPlayer p = e.player;
        boolean suit = fullSuit(p);
        IAttributeInstance speed = p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        if (p.world.isRemote) {
            boolean fast = suit && speed.getModifier(SPEED_ID) != null;
            if (fast) p.stepHeight = 1.25F;
            else if (p.stepHeight == 1.25F) p.stepHeight = 0.6F;
            return;
        }
        if (!suit) p.getEntityData().setInteger("speedLevel", 0);
        double want = p.getEntityData().getInteger("speedLevel") * 0.8;
        AttributeModifier old = speed.getModifier(SPEED_ID);
        if (old != null && old.getAmount() == want) return;
        if (old != null) speed.removeModifier(SPEED_ID);
        if (want > 0) speed.applyModifier(new AttributeModifier(SPEED_ID, "speedmod", want, 2).setSaved(false));
    }

    @SubscribeEvent
    public void punch(LivingHurtEvent e) {
        Entity src = e.getSource().getImmediateSource();
        if (!(src instanceof EntityPlayer) || !"player".equals(e.getSource().getDamageType())) return;
        EntityPlayer p = (EntityPlayer) src;
        if (fullSuit(p) && p.getHeldItemMainhand().isEmpty())
            e.setAmount(e.getAmount() + 2 * p.getEntityData().getInteger("speedLevel"));
    }

    @SubscribeEvent
    public void fall(LivingFallEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayer && fullSuit((EntityPlayer) e.getEntityLiving()))
            e.setCanceled(true);
    }
}
