package speedmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public class GuiSkills extends GuiScreen {
    private static final Item[] ICONS = {Items.WATER_BUCKET, Item.getItemFromBlock(Blocks.LADDER), Items.ENDER_PEARL,
        Items.CLOCK, Items.BLAZE_ROD, Items.IRON_SWORD, Items.ARMOR_STAND, Items.ENDER_EYE};

    static void icon(int power, int x, int y) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(
            new ResourceLocation(SpeedMod.ID, "textures/gui/power" + power + ".png"));
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableBlend();
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 16, 16, 16, 16);
    }

    private int nodeAt(int mx, int my) {
        for (int i = 0; i < Skills.NAME.length; i++) {
            int x = width / 2 + Skills.POS[i][0], y = height / 2 + Skills.POS[i][1];
            if (mx >= x - 12 && mx <= x + 12 && my >= y - 12 && my <= y + 12) return i;
        }
        return -1;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        int cx = width / 2, cy = height / 2, mask = HudMessage.skills;
        drawCenteredString(fontRenderer, I18n.format("speedmod.tree", HudMessage.rank, HudMessage.rank - 1 - Skills.spent(mask)), cx, cy - 95, 0xFFFFFF);
        if (HudMessage.power == 0) {
            drawCenteredString(fontRenderer, I18n.format("speedmod.nopower"), cx, cy - 80, 0xFF8080);
        } else {
            icon(HudMessage.power, cx - 8, cy - 80);
        }
        for (int i = 0; i < Skills.NAME.length; i++) {
            int p = Skills.PARENT[i];
            if (p < 0) continue;
            int color = (mask & 1 << i) != 0 ? 0xFFFFD21F : 0xFF666666;
            int x = cx + Skills.POS[i][0], y = cy + Skills.POS[i][1], px = cx + Skills.POS[p][0], py = cy + Skills.POS[p][1];
            drawRect(Math.min(x, px), py - 1, Math.max(x, px) + 1, py + 1, color);
            drawRect(x - 1, py, x + 1, y, color);
        }
        for (int i = 0; i < Skills.NAME.length; i++) {
            int x = cx + Skills.POS[i][0], y = cy + Skills.POS[i][1];
            drawRect(x - 13, y - 13, x + 13, y + 13, (mask & 1 << i) != 0 ? 0xFFFFD21F : 0xFF666666);
            drawRect(x - 11, y - 11, x + 11, y + 11, 0xFF15171C);
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(new ItemStack(ICONS[i]), x - 8, y - 8);
            RenderHelper.disableStandardItemLighting();
        }
        int over = nodeAt(mx, my);
        if (over >= 0) drawHoveringText(I18n.format("speedmod.skill." + Skills.NAME[over]) + " (" + Skills.COST[over] + ")", mx, my);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) {
        int i = nodeAt(mx, my);
        if (i >= 0 && button == 0) SpeedMod.NET.sendToServer(new KeyMessage(100 + i));
    }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
