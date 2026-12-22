package speedmod;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.world.WorldServer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class Powers {
    private static final UUID SPEED_ID = UUID.fromString("7a1c2f6e-3b5d-4f0a-9c8e-1d2b3a4c5e6f");

    static int type(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        return d.getLong("tempUntil") > p.world.getTotalWorldTime() ? d.getInteger("tempType") : d.getInteger("baseType");
    }

    // jagged line of coloured dust
    static void arc(EntityPlayer p, Vec3d from, Vec3d to, double jitter) {
        int c = SpeedType.COLOR[type(p)];
        double r = Math.max(0.001, (c >> 16 & 255) / 255.0), g = (c >> 8 & 255) / 255.0, b = (c & 255) / 255.0;
        int parts = Math.max(2, (int) (from.distanceTo(to) * 2));
        Vec3d last = from;
        for (int i = 1; i <= parts; i++) {
            Vec3d next = from.add(to.subtract(from).scale((double) i / parts));
            if (i < parts) next = next.addVector((p.world.rand.nextDouble() - 0.5) * jitter,
                (p.world.rand.nextDouble() - 0.5) * jitter, (p.world.rand.nextDouble() - 0.5) * jitter);
            for (int k = 0; k < 5; k++) {
                Vec3d q = last.add(next.subtract(last).scale(k / 5.0));
                ((WorldServer) p.world).spawnParticle(EnumParticleTypes.REDSTONE, q.x, q.y, q.z, 0, r, g, b, 1.0);
            }
            last = next;
        }
    }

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
            int level = Math.max(0, Math.min(SpeedType.MAX[type(p)], d.getInteger("speedLevel") + (action == 0 ? 1 : -1)));
            d.setInteger("speedLevel", level);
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
        arc(p, start.addVector(0, -0.4, 0).add(p.getLookVec()), hit, 0.9);
        p.world.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_LIGHTNING_IMPACT, SoundCategory.PLAYERS, 1F, 1.5F);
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
        NBTTagCompound d = p.getEntityData();
        int type = type(p);
        int level = Math.min(d.getInteger("speedLevel"), SpeedType.MAX[type]);
        d.setInteger("speedLevel", level);
        if (p.ticksExisted % 5 == 0) {
            int left = (int) Math.max(0, (d.getLong("tempUntil") - p.world.getTotalWorldTime()) / 20);
            SpeedMod.NET.sendTo(new HudMessage(suit, level, type, left), (EntityPlayerMP) p);
        }
        if (level > 0 && p.ticksExisted % 3 == 0) {
            double mx = p.posX - d.getDouble("lastX"), mz = p.posZ - d.getDouble("lastZ");
            d.setDouble("lastX", p.posX);
            d.setDouble("lastZ", p.posZ);
            double moved = Math.sqrt(mx * mx + mz * mz);
            if (moved > 0.3) {
                for (int i = 0; i < 2; i++) {
                    Vec3d at = new Vec3d(p.posX, p.posY + 0.2 + p.world.rand.nextDouble() * 1.1, p.posZ);
                    Vec3d back = new Vec3d(-mx / moved, 0, -mz / moved);
                    arc(p, at.add(back.scale(0.6)), at.add(back.scale(2.5)), 0.6);
                }
            } else if (p.ticksExisted % 15 == 0) {
                Vec3d feet = new Vec3d(p.posX, p.posY, p.posZ);
                arc(p, feet.addVector(0.5, 0.2, 0), feet.addVector(-0.4, 1.3, 0.3), 0.5);
            }
        }
        double want = level * 0.8;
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
