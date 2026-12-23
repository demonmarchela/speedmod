package speedmod;

import java.util.Random;
import java.util.UUID;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.EntityWitherSkeleton;
import net.minecraft.entity.monster.IMob;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;

public class Powers {
    private static final UUID SPEED_ID = UUID.fromString("7a1c2f6e-3b5d-4f0a-9c8e-1d2b3a4c5e6f");

    static NBTTagCompound data(EntityPlayer p) {
        if (!p.getEntityData().hasKey("speedmod")) p.getEntityData().setTag("speedmod", new NBTTagCompound());
        return p.getEntityData().getCompoundTag("speedmod");
    }

    static long now(EntityPlayer p) { return p.world.getTotalWorldTime(); }

    static int suit(EntityPlayer p) {
        int kind = -1;
        for (EntityEquipmentSlot s : new EntityEquipmentSlot[]{EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET}) {
            Item i = p.getItemStackFromSlot(s).getItem();
            if (!(i instanceof ItemSuit) || kind >= 0 && ((ItemSuit) i).kind != kind) return -1;
            kind = ((ItemSuit) i).kind;
        }
        return kind;
    }

    static int type(EntityPlayer p) {
        NBTTagCompound d = data(p);
        if (d.getLong("tempUntil") > now(p)) return d.getInteger("tempType");
        return d.getInteger("power") == 2 ? 2 : 1;
    }

    static int rank(EntityPlayer p) { return Math.min(10, 1 + data(p).getInteger("xp") / 100); }

    static boolean boosted(EntityPlayer p) { return data(p).getLong("tempUntil") > now(p); }

    static int skills(EntityPlayer p) {
        return data(p).getInteger("skills") | (boosted(p) ? data(p).getInteger("tempSkills") : 0);
    }

    static boolean has(EntityPlayer p, int id) {
        if ((skills(p) & 1 << id) != 0) return true;
        say(p, "speedmod.locked");
        return false;
    }

    static void learn(EntityPlayer p, int id) {
        NBTTagCompound d = data(p);
        int mask = d.getInteger("skills"), parent = Skills.PARENT[id];
        if (d.getInteger("power") == 0 || (mask & 1 << id) != 0 || parent >= 0 && (mask & 1 << parent) == 0
                || rank(p) - 1 - Skills.spent(mask) < Skills.COST[id]) return;
        d.setInteger("skills", mask | 1 << id);
        thunder(p);
    }

    // returns false when the requirements are not met
    static boolean gainPower(EntityPlayer p, int power) {
        boolean free = p.capabilities.isCreativeMode;
        if (data(p).getInteger("power") == power) return false;
        if (!free && power == 1 && !(p.world.isThundering() && p.world.canSeeSky(p.getPosition().up()))) {
            say(p, "speedmod.need.pure");
            return false;
        }
        if (!free && power == 2 && (p.world.isDaytime() || p.experienceLevel < 10)) {
            say(p, "speedmod.need.negative");
            return false;
        }
        if (!free && power == 2) p.addExperienceLevel(-10);
        data(p).setInteger("power", power);
        p.world.addWeatherEffect(new EntityLightningBolt(p.world, p.posX, p.posY, p.posZ, true));
        if (!free) p.attackEntityFrom(DamageSource.MAGIC, 8F);
        say(p, "speedmod.gained");
        return true;
    }

    // velocity 9: every dose lends one more skill
    static void boost(EntityPlayer p, int type, int seconds) {
        NBTTagCompound d = data(p);
        if (!boosted(p)) d.setInteger("tempSkills", 0);
        if (type == 3) {
            for (int i = 0; i < Skills.NAME.length; i++)
                if (((d.getInteger("skills") | d.getInteger("tempSkills")) & 1 << i) == 0) {
                    d.setInteger("tempSkills", d.getInteger("tempSkills") | 1 << i);
                    break;
                }
        }
        d.setInteger("tempType", type);
        d.setLong("tempUntil", now(p) + seconds * 20L);
    }

    static void lend(EntityPlayer p, int skill, int seconds) {
        NBTTagCompound d = data(p);
        int mask = boosted(p) ? d.getInteger("tempSkills") : 0;
        d.setInteger("tempSkills", mask | 1 << skill);
        d.setInteger("tempType", 4);
        d.setLong("tempUntil", now(p) + seconds * 20L);
    }

    static int max(EntityPlayer p) {
        if (data(p).getInteger("power") == 0 && !boosted(p)) return 0;
        int t = type(p);
        return Math.min(20, rank(p) * 2 + (t == 3 ? 4 : t == 4 ? 2 : 0));
    }

    static void say(EntityPlayer p, String key, Object... args) {
        p.sendStatusMessage(new TextComponentTranslation(key, args), true);
    }

    static void addXp(EntityPlayer p, int amount) {
        int before = rank(p);
        data(p).setInteger("xp", data(p).getInteger("xp") + amount);
        if (rank(p) > before) say(p, "speedmod.rankup", rank(p));
    }

    static void arc(EntityPlayer p, Vec3d a, Vec3d b) {
        SpeedMod.NET.sendToAllAround(new BoltMessage(a, b, SpeedType.COLOR[type(p)]),
            new NetworkRegistry.TargetPoint(p.dimension, p.posX, p.posY, p.posZ, 64));
    }

    private static boolean ready(EntityPlayer p, String name, int cooldown) {
        if (now(p) < data(p).getLong(name)) return false;
        data(p).setLong(name, now(p) + cooldown);
        return true;
    }

    private static boolean unlocked(EntityPlayer p, int need) {
        if (rank(p) >= need) return true;
        say(p, "speedmod.locked", need);
        return false;
    }

    private static void thunder(EntityPlayer p) {
        p.world.playSound(null, p.posX, p.posY, p.posZ, SoundEvents.ENTITY_LIGHTNING_IMPACT, SoundCategory.PLAYERS, 0.8F, 1.6F);
    }

    // first living thing on the line of sight
    private static EntityLivingBase aim(EntityPlayer p, double range) {
        Vec3d start = p.getPositionEyes(1F);
        Vec3d end = start.add(p.getLookVec().scale(range));
        RayTraceResult wall = p.world.rayTraceBlocks(start, end);
        if (wall != null) end = wall.hitVec;
        EntityLivingBase target = null;
        double best = start.distanceTo(end);
        AxisAlignedBB area = new AxisAlignedBB(start.x, start.y, start.z, end.x, end.y, end.z).grow(1);
        for (EntityLivingBase e : p.world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            if (e == p) continue;
            RayTraceResult r = e.getEntityBoundingBox().grow(0.3).calculateIntercept(start, end);
            if (r != null && start.distanceTo(r.hitVec) < best) {
                best = start.distanceTo(r.hitVec);
                target = e;
            }
        }
        return target;
    }

    private static Vec3d middle(EntityLivingBase e) {
        return new Vec3d(e.posX, e.posY + e.height / 2, e.posZ);
    }

    static void use(EntityPlayer p, int action) {
        if (action == 3) {
            ItemStack h = p.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
            if (!(h.getItem() instanceof ItemSuit)) return;
            if (!h.hasTagCompound()) h.setTagCompound(new NBTTagCompound());
            h.getTagCompound().setBoolean("maskOff", !h.getTagCompound().getBoolean("maskOff"));
            return;
        }
        if (action >= 100) {
            if (action - 100 < Skills.NAME.length) learn(p, action - 100);
            return;
        }
        int kind = suit(p);
        if (max(p) == 0) return;
        NBTTagCompound d = data(p);
        Vec3d chest = new Vec3d(p.posX, p.posY + 1.1, p.posZ);
        if (action == 0 || action == 1) {
            d.setInteger("level", Math.max(0, Math.min(max(p), d.getInteger("level") + (action == 0 ? 1 : -1))));
        } else if (action == 2 && has(p, 4) && ready(p, "bolt", 40)) {
            EntityLivingBase t = aim(p, 32);
            Vec3d end = t != null ? middle(t) : p.getPositionEyes(1F).add(p.getLookVec().scale(20));
            arc(p, chest.add(p.getLookVec().scale(0.7)), end);
            thunder(p);
            if (t != null) t.attackEntityFrom(DamageSource.LIGHTNING_BOLT, 8F);
        } else if (action == 4 && has(p, 2) && ready(p, "phase", 100)) {
            d.setBoolean("phasing", true);
            d.setLong("phaseUntil", now(p) + 60);
        } else if (action == 5 && has(p, 3) && ready(p, "slowCd", 400)) {
            d.setLong("slowUntil", now(p) + 160);
            thunder(p);
        } else if (action == 6 && kind >= 0 && kind < 4 && ready(p, "special", 80)) {
            special(p, kind, chest);
        } else if (action == 9 && has(p, 7) && ready(p, "stopCd", 900)) {
            d.setLong("stopUntil", now(p) + 100);
            thunder(p);
        } else if (action == 7 && has(p, 6) && ready(p, "remnantCd", 600)) {
            remnant(p);
        }
    }

    private static final List<EntityArmorStand> REMNANTS = new ArrayList<>();

    private static void remnant(EntityPlayer p) {
        EntityArmorStand s = new EntityArmorStand(p.world, p.posX, p.posY, p.posZ);
        s.rotationYaw = p.rotationYaw;
        for (EntityEquipmentSlot slot : new EntityEquipmentSlot[]{EntityEquipmentSlot.HEAD, EntityEquipmentSlot.CHEST, EntityEquipmentSlot.LEGS, EntityEquipmentSlot.FEET})
            s.setItemStackToSlot(slot, p.getItemStackFromSlot(slot).copy());
        s.setEntityInvulnerable(true);
        s.getEntityData().setBoolean("speedRemnant", true);
        s.getEntityData().setInteger("speedColor", SpeedType.COLOR[type(p)]);
        REMNANTS.add(s);
        p.world.spawnEntity(s);
        thunder(p);
        if (p.world.rand.nextFloat() < 0.15F) reaper(p);
    }

    private static void reaper(EntityPlayer p) {
        EntityWitherSkeleton r = new EntityWitherSkeleton(p.world);
        r.setPosition(p.posX + 4, p.posY + 1, p.posZ + 4);
        r.setCustomNameTag("\u0427\u0451\u0440\u043d\u044b\u0439 \u0424\u043b\u0435\u0448");
        r.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(100);
        r.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.45);
        r.setHealth(100);
        r.enablePersistence();
        r.setAttackTarget(p);
        p.world.spawnEntity(r);
        say(p, "speedmod.reaper");
    }

    @SubscribeEvent
    public void remnants(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote) return;
        for (Iterator<EntityArmorStand> it = REMNANTS.iterator(); it.hasNext();) {
            EntityArmorStand s = it.next();
            if (s.world != e.world) continue;
            if (s.isDead || s.ticksExisted > 200) {
                s.setDead();
                it.remove();
            } else if (s.ticksExisted % 20 == 0) {
                for (EntityLivingBase t : s.world.getEntitiesWithinAABB(EntityLivingBase.class, s.getEntityBoundingBox().grow(8))) {
                    if (!(t instanceof IMob)) continue;
                    SpeedMod.NET.sendToAllAround(new BoltMessage(new Vec3d(s.posX, s.posY + 1.2, s.posZ), middle(t),
                        s.getEntityData().getInteger("speedColor")),
                        new NetworkRegistry.TargetPoint(s.dimension, s.posX, s.posY, s.posZ, 64));
                    t.attackEntityFrom(DamageSource.LIGHTNING_BOLT, 5F);
                    break;
                }
            }
        }
    }

    // nobody may take the suit off a remnant
    @SubscribeEvent
    public void guard(PlayerInteractEvent.EntityInteractSpecific e) {
        if (e.getTarget().getEntityData().getBoolean("speedRemnant")) e.setCanceled(true);
    }

    @SubscribeEvent
    public void guardHit(AttackEntityEvent e) {
        if (e.getTarget().getEntityData().getBoolean("speedRemnant")) e.setCanceled(true);
    }

    // remove remnants left over in a saved world
    @SubscribeEvent
    public void stale(EntityJoinWorldEvent e) {
        if (!e.getWorld().isRemote && e.getEntity().getEntityData().getBoolean("speedRemnant")
                && !REMNANTS.contains(e.getEntity())) e.setCanceled(true);
    }

    private static void phase(EntityPlayer p) {
        Vec3d look = p.getLookVec();
        Vec3d dir = new Vec3d(look.x, 0, look.z).normalize();
        boolean wall = false;
        for (double s = 0.25; s <= 5; s += 0.25) {
            AxisAlignedBB box = p.getEntityBoundingBox().offset(dir.x * s, 0.05, dir.z * s);
            if (!p.world.getCollisionBoxes(p, box).isEmpty()) wall = true;
            else if (wall) {
                Vec3d from = new Vec3d(p.posX, p.posY + 1, p.posZ);
                p.setPositionAndUpdate(p.posX + dir.x * s, p.posY + 0.05, p.posZ + dir.z * s);
                arc(p, from, new Vec3d(p.posX, p.posY + 1, p.posZ));
                return;
            }
        }
    }

    private static void special(EntityPlayer p, int kind, Vec3d chest) {
        DamageSource hit = DamageSource.causePlayerDamage(p);
        if (kind == 0 || kind == 2) {
            // 0: ring of lightning, 2: blade sweep in front
            double radius = kind == 0 ? 5 : 4;
            for (EntityLivingBase e : p.world.getEntitiesWithinAABB(EntityLivingBase.class, p.getEntityBoundingBox().grow(radius))) {
                if (e == p || kind == 2 && middle(e).subtract(chest).normalize().dotProduct(p.getLookVec()) < 0.4) continue;
                arc(p, chest, middle(e));
                e.attackEntityFrom(hit, kind == 0 ? 6F : 10F);
            }
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                if (kind == 0) arc(p, chest, chest.addVector(Math.cos(a) * 4, -0.8, Math.sin(a) * 4));
            }
        } else {
            EntityLivingBase t = aim(p, kind == 1 ? 4 : 20);
            if (t == null) {
                data(p).setLong("special", 0);
                return;
            }
            boolean charged = kind == 3 && p.isSneaking();
            arc(p, chest, middle(t));
            if (charged) arc(p, chest.addVector(0, 0.5, 0), middle(t));
            t.attackEntityFrom(hit, kind == 1 ? 14F : charged ? 14F : 8F);
        }
        thunder(p);
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        EntityPlayer p = e.player;
        IAttributeInstance speed = p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        if (p.world.isRemote) {
            if (speed.getModifier(SPEED_ID) != null) p.stepHeight = 1.25F;
            else if (p.stepHeight == 1.25F) p.stepHeight = 0.6F;
            SpeedMod.proxy.move(p);
            return;
        }
        int kind = suit(p);
        NBTTagCompound d = data(p);
        int level = Math.min(d.getInteger("level"), max(p));
        d.setInteger("level", level);
        if (p.ticksExisted % 2 == 0) {
            int left = (int) Math.max(0, (d.getLong("tempUntil") - now(p)) / 20);
            SpeedMod.NET.sendTo(new HudMessage(kind, level, type(p), left, rank(p), d.getInteger("xp"), max(p), d.getInteger("power"), skills(p), d.getBoolean("phasing") ? 1 : 0), (EntityPlayerMP) p);
        }
        if (d.getBoolean("phasing") && now(p) > d.getLong("phaseUntil")
                && p.world.getCollisionBoxes(p, p.getEntityBoundingBox()).isEmpty()) d.setBoolean("phasing", false);
        minerSuit(p, kind);
        if (level > 0 && p.ticksExisted % 3 == 0) {
            double mx = p.posX - d.getDouble("lastX"), mz = p.posZ - d.getDouble("lastZ");
            d.setDouble("lastX", p.posX);
            d.setDouble("lastZ", p.posZ);
            double moved = Math.sqrt(mx * mx + mz * mz);
            if (moved > 0.5 && moved < 30) {
                Vec3d back = new Vec3d(-mx / moved, 0, -mz / moved);
                for (double h : new double[]{0.3, 0.9, 1.5}) {
                    Vec3d at = new Vec3d(p.posX, p.posY + h, p.posZ).add(back.scale(0.5));
                    arc(p, at, at.add(back.scale(1.5 + level * 0.5)));
                }
                if (p.ticksExisted % 30 == 0) addXp(p, 3);
            } else if (p.ticksExisted % 12 == 0) {
                Random r = p.world.rand;
                arc(p, new Vec3d(p.posX + r.nextDouble() - 0.5, p.posY + 0.1, p.posZ + r.nextDouble() - 0.5),
                    new Vec3d(p.posX + r.nextDouble() - 0.5, p.posY + 1.6, p.posZ + r.nextDouble() - 0.5));
            }
        }
        double want = level * 0.35;
        AttributeModifier old = speed.getModifier(SPEED_ID);
        if (old != null && old.getAmount() == want) return;
        if (old != null) speed.removeModifier(SPEED_ID);
        if (want > 0) speed.applyModifier(new AttributeModifier(SPEED_ID, "speedmod", want, 2).setSaved(false));
    }

    private static final UUID HEALTH_ID = UUID.fromString("2b7e1c90-52aa-4d0b-9a1e-77c0d5b1a001");

    private static void minerSuit(EntityPlayer p, int kind) {
        NBTTagCompound d = data(p);
        IAttributeInstance hp = p.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH);
        boolean on = kind == 4;
        if (on) {
            p.addPotionEffect(new PotionEffect(MobEffects.NIGHT_VISION, 400, 0, false, false));
            if (hp.getModifier(HEALTH_ID) == null) hp.applyModifier(new AttributeModifier(HEALTH_ID, "miner", 40, 0).setSaved(false));
            if (!p.capabilities.allowFlying) {
                p.capabilities.allowFlying = true;
                d.setBoolean("fly", true);
                p.sendPlayerAbilities();
            }
            if (!d.getBoolean("pick")) {
                d.setBoolean("pick", true);
                ItemStack pick = new ItemStack(SpeedMod.NAMED_PICK);
                pick.addEnchantment(Enchantments.FORTUNE, 3);
                pick.getTagCompound().setBoolean("Unbreakable", true);
                if (!p.inventory.addItemStackToInventory(pick)) p.dropItem(pick, false);
            }
        } else {
            if (hp.getModifier(HEALTH_ID) != null) {
                hp.removeModifier(HEALTH_ID);
                if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
            }
            if (d.getBoolean("fly")) {
                d.setBoolean("fly", false);
                if (!p.capabilities.isCreativeMode && !p.isSpectator()) {
                    p.capabilities.allowFlying = false;
                    p.capabilities.isFlying = false;
                    p.sendPlayerAbilities();
                }
            }
        }
    }

    @SubscribeEvent
    public void living(LivingEvent.LivingUpdateEvent e) {
        EntityLivingBase en = e.getEntityLiving();
        if (en instanceof EntityPlayer) {
            EntityPlayer p = (EntityPlayer) en;
            if (p.world.isRemote ? SpeedMod.proxy.phasing(p) : data(p).getBoolean("phasing")) {
                p.noClip = true;
                p.onGround = false;
                p.fallDistance = 0;
                if (p.world.isRemote) SpeedMod.proxy.phaseMove(p);
            }
            return;
        }
        if (en.world.isRemote) return;
        for (EntityPlayer p : en.world.playerEntities) {
            if (p.getDistanceSq(en) > 1024) continue;
            if (data(p).getLong("stopUntil") > now(p) || data(p).getLong("slowUntil") > now(p) && en.ticksExisted % 5 != 0) {
                // ticksExisted keeps running, so a slowed mob still gets every fifth tick
                e.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public void wall(LivingAttackEvent e) {
        if (e.getSource() == DamageSource.IN_WALL && e.getEntityLiving() instanceof EntityPlayer
                && data((EntityPlayer) e.getEntityLiving()).getBoolean("phasing")) e.setCanceled(true);
    }

    @SubscribeEvent
    public void namedPick(PlayerEvent.BreakSpeed e) {
        if (e.getEntityPlayer().getHeldItemMainhand().getItem() == SpeedMod.NAMED_PICK && suit(e.getEntityPlayer()) != 4)
            e.setCanceled(true);
    }

    @SubscribeEvent
    public void bandit(LivingSpawnEvent.SpecialSpawn e) {
        EntityLivingBase z = e.getEntityLiving();
        if (e.getWorld().isRemote || !(z instanceof EntityZombie) || e.getWorld().rand.nextFloat() > 0.08F) return;
        z.getEntityData().setBoolean("bandit", true);
        ((EntityZombie) z).setCustomNameTag("\u0413\u0440\u0430\u0431\u0438\u0442\u0435\u043b\u044c");
        z.setItemStackToSlot(EntityEquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
    }

    @SubscribeEvent
    public void loot(LivingDropsEvent e) {
        EntityLivingBase z = e.getEntityLiving();
        if (z.world.isRemote || !z.getEntityData().getBoolean("bandit")) return;
        Item[] loot = {Items.COAL, Items.IRON_INGOT, Items.GOLD_INGOT, Items.EMERALD, SpeedMod.RUBY, Items.DIAMOND};
        for (int i = 0; i < loot.length; i++)
            if (z.world.rand.nextFloat() < 0.7F - i * 0.11F)
                e.getDrops().add(new EntityItem(z.world, z.posX, z.posY, z.posZ, new ItemStack(loot[i], 1 + z.world.rand.nextInt(2))));
    }

    @SubscribeEvent
    public void punch(LivingHurtEvent e) {
        Entity src = e.getSource().getImmediateSource();
        if (!(src instanceof EntityPlayer) || !"player".equals(e.getSource().getDamageType())) return;
        EntityPlayer p = (EntityPlayer) src;
        if (!p.world.isRemote && max(p) > 0 && (skills(p) & 32) != 0 && p.getHeldItemMainhand().isEmpty())
            e.setAmount(e.getAmount() + data(p).getInteger("level"));
    }

    @SubscribeEvent
    public void kill(LivingDeathEvent e) {
        Entity src = e.getSource().getTrueSource();
        if (src instanceof EntityPlayer && src != e.getEntity() && !src.world.isRemote && max((EntityPlayer) src) > 0)
            addXp((EntityPlayer) src, 20);
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.Clone e) {
        e.getEntityPlayer().getEntityData().setTag("speedmod", data(e.getOriginal()).copy());
    }

    @SubscribeEvent
    public void fall(LivingFallEvent e) {
        if (e.getEntityLiving() instanceof EntityPlayer && max((EntityPlayer) e.getEntityLiving()) > 0)
            e.setCanceled(true);
    }
}
