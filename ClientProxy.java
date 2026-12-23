package speedmod;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

public class ClientProxy extends CommonProxy {
    private final String[] names = {"up", "down", "bolt", "mask", "phase", "slow", "special", "remnant", "tree", "stop"};
    private final int[] codes = {Keyboard.KEY_R, Keyboard.KEY_Z, Keyboard.KEY_G, Keyboard.KEY_V,
        Keyboard.KEY_B, Keyboard.KEY_N, Keyboard.KEY_H, Keyboard.KEY_C, Keyboard.KEY_K, Keyboard.KEY_J};
    private final KeyBinding[] keys = new KeyBinding[10];
    private double shownSpeed;

    @Override
    public void init() {
        for (int i = 0; i < keys.length; i++) {
            keys[i] = new KeyBinding("key.speedmod." + names[i], codes[i], "Speed Mod");
            ClientRegistry.registerKeyBinding(keys[i]);
        }
        MinecraftForge.EVENT_BUS.register(this);
    }

    // water and wall running are client-side movement
    @Override
    public void move(EntityPlayer p) {
        if (p != Minecraft.getMinecraft().player || HudMessage.level == 0 || p.isSneaking()) return;
        if ((HudMessage.skills & 1) != 0 && p.motionY <= 0
                && p.world.getBlockState(new BlockPos(p.posX, p.posY - 0.1, p.posZ)).getMaterial() == Material.WATER) {
            p.motionY = 0;
            p.onGround = true;
        }
        if ((HudMessage.skills & 2) != 0 && p.collidedHorizontally && p.moveForward > 0) p.motionY = 0.4;
    }

    @Override
    public boolean phasing(EntityPlayer p) {
        return p == Minecraft.getMinecraft().player && HudMessage.phasing == 1;
    }

    @Override
    public void phaseMove(EntityPlayer p) {
        net.minecraft.client.settings.GameSettings s = Minecraft.getMinecraft().gameSettings;
        p.motionY = s.keyBindJump.isKeyDown() ? 0.2 : s.keyBindSneak.isKeyDown() ? -0.2 : 0;
    }

    // ability list in the top left corner
    private void abilities(Minecraft mc) {
        int[][] rows = {{2, 4}, {4, 2}, {5, 3}, {9, 7}, {7, 6}, {-1, 0}, {-1, 1}, {-1, 5}};
        int y = 4;
        for (int[] row : rows) {
            boolean on = (HudMessage.skills & 1 << row[1]) != 0;
            String key = row[0] < 0 ? "-" : keys[row[0]].getDisplayName();
            String text = "[" + key + "] " + I18n.format("speedmod.skill." + Skills.NAME[row[1]]);
            Gui.drawRect(2, y - 1, 6 + mc.fontRenderer.getStringWidth(text), y + 9, 0x70000000);
            mc.fontRenderer.drawStringWithShadow(text, 4, y, on ? 0xFFFFFFFF : 0xFF666666);
            y += 11;
        }
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent e) {
        EntityPlayer p = Minecraft.getMinecraft().player;
        if (e.phase != TickEvent.Phase.END || p == null) return;
        double dx = p.posX - p.prevPosX, dz = p.posZ - p.prevPosZ;
        shownSpeed += (Math.sqrt(dx * dx + dz * dz) * 72 - shownSpeed) * 0.25;
    }

    @SubscribeEvent
    public void key(InputEvent.KeyInputEvent e) {
        for (int i = 0; i < keys.length; i++)
            if (keys[i].isPressed()) {
                if (i == 8) Minecraft.getMinecraft().displayGuiScreen(new GuiSkills());
                else SpeedMod.NET.sendToServer(new KeyMessage(i));
            }
    }

    private static void dot(double x, double y, int color) {
        Gui.drawRect((int) x - 1, (int) y - 1, (int) x + 1, (int) y + 1, color);
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || HudMessage.max == 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        int w = e.getResolution().getScaledWidth(), h = e.getResolution().getScaledHeight();
        int t = HudMessage.type, color = 0xFF000000 | SpeedType.COLOR[t], max = Math.max(1, HudMessage.max);

        abilities(mc);
        // small horizontal speed bar above the speedometer
        int bx = w - 84, by = h - 76;
        Gui.drawRect(bx - 20, by - 3, w - 2, by + 8, 0x80000000);
        GuiSkills.icon(HudMessage.type == 2 ? 2 : 1, bx - 19, by - 5);
        for (int i = 0; i < max; i++)
            Gui.drawRect(bx + i * 80 / max, by, bx + (i + 1) * 80 / max - 1, by + 5, i < HudMessage.level ? color : 0xFF33363C);
        // speedometer
        int cx = w - 44, cy = h - 30;
        Gui.drawRect(cx - 40, cy - 36, cx + 40, cy + 24, 0x80000000);
        double part = Math.min(1, shownSpeed / 250);
        for (int i = 0; i <= 30; i++) {
            double a = Math.PI * (1 - i / 30.0);
            dot(cx + Math.cos(a) * 30, cy - Math.sin(a) * 30, i <= part * 30 ? color : 0xFF777777);
        }
        double a = Math.PI * (1 - part);
        for (int r = 0; r < 25; r += 2) dot(cx + Math.cos(a) * r, cy - Math.sin(a) * r, 0xFFFFFFFF);
        mc.fontRenderer.drawStringWithShadow((int) shownSpeed + " km/h", cx - 20, cy + 3, color);
        mc.fontRenderer.drawStringWithShadow(I18n.format("speedmod.rank", HudMessage.rank, HudMessage.xp), cx - 36, cy + 13, 0xFFFFFFFF);

        String name = I18n.format("speedmod.type." + t);
        if (HudMessage.seconds > 0) name += " " + HudMessage.seconds + "s";
        mc.fontRenderer.drawStringWithShadow(name, w - mc.fontRenderer.getStringWidth(name) - 4, by - 14, color);
    }

    @SubscribeEvent
    public void bolts(RenderWorldLastEvent e) {
        if (BoltMessage.ACTIVE.isEmpty()) return;
        Entity v = Minecraft.getMinecraft().getRenderViewEntity();
        float pt = e.getPartialTicks();
        long now = System.currentTimeMillis();
        GlStateManager.pushMatrix();
        GlStateManager.translate(-(v.lastTickPosX + (v.posX - v.lastTickPosX) * pt),
            -(v.lastTickPosY + (v.posY - v.lastTickPosY) * pt), -(v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * pt));
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GlStateManager.depthMask(false);
        for (BoltMessage.Bolt b : BoltMessage.ACTIVE) {
            float life = 1 - (now - b.born) / 300F;
            if (life <= 0) {
                BoltMessage.ACTIVE.remove(b);
                continue;
            }
            Random r = new Random(b.born * 31 + now / 60 + (long) (b.ay * 1000));
            List<Vec3d[]> lines = new ArrayList<>();
            build(lines, new Vec3d(b.ax, b.ay, b.az), new Vec3d(b.bx, b.by, b.bz), r, 2);
            float cr = (b.color >> 16 & 255) / 255F, cg = (b.color >> 8 & 255) / 255F, cb = (b.color & 255) / 255F;
            draw(lines, 10F, cr, cg, cb, 0.2F * life);
            draw(lines, 4F, cr, cg, cb, 0.8F * life);
            draw(lines, 1.5F, 1F, 1F, 1F, 0.9F * life);
        }
        GL11.glLineWidth(1F);
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.depthMask(true);
        GlStateManager.blendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GlStateManager.disableBlend();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    // jagged main line plus smaller forks
    private void build(List<Vec3d[]> out, Vec3d a, Vec3d b, Random r, int forks) {
        double len = a.distanceTo(b);
        int n = Math.max(4, Math.min(24, (int) (len * 4)));
        Vec3d[] line = new Vec3d[n + 1];
        for (int i = 0; i <= n; i++) {
            double j = i == 0 || i == n ? 0 : Math.min(0.45, len * 0.12);
            line[i] = a.add(b.subtract(a).scale((double) i / n))
                .addVector((r.nextDouble() - 0.5) * j, (r.nextDouble() - 0.5) * j, (r.nextDouble() - 0.5) * j);
        }
        out.add(line);
        for (int k = 0; k < forks; k++) {
            Vec3d from = line[1 + r.nextInt(n - 1)];
            double s = Math.min(1.2, len * 0.3);
            build(out, from, from.addVector((r.nextDouble() - 0.5) * s, (r.nextDouble() - 0.5) * s, (r.nextDouble() - 0.5) * s), r, 0);
        }
    }

    private void draw(List<Vec3d[]> lines, float width, float r, float g, float b, float a) {
        GL11.glLineWidth(width);
        GlStateManager.color(r, g, b, a);
        Tessellator tes = Tessellator.getInstance();
        for (Vec3d[] line : lines) {
            tes.getBuffer().begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION);
            for (Vec3d v : line) tes.getBuffer().pos(v.x, v.y, v.z).endVertex();
            tes.draw();
        }
    }

    @SubscribeEvent
    public void models(ModelRegistryEvent e) {
        for (Item item : SpeedMod.ITEMS)
            ModelLoader.setCustomModelResourceLocation(item, 0,
                new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
}
