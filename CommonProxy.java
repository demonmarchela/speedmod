package speedmod;

import net.minecraft.entity.player.EntityPlayer;

public class CommonProxy {
    public void init() {}
    public void move(EntityPlayer p) {}
    public boolean phasing(EntityPlayer p) { return false; }
    public void phaseMove(EntityPlayer p) {}
}
