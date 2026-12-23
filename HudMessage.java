package speedmod;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class HudMessage implements IMessage {
    public static volatile int suit = -1, level, type, seconds, rank = 1, xp, max, power, skills, phasing;
    private final int[] v = new int[10];

    public HudMessage() {}
    public HudMessage(int... values) { System.arraycopy(values, 0, v, 0, 10); }
    public void fromBytes(ByteBuf b) { for (int i = 0; i < 10; i++) v[i] = b.readInt(); }
    public void toBytes(ByteBuf b) { for (int i : v) b.writeInt(i); }

    public static class Handler implements IMessageHandler<HudMessage, IMessage> {
        public IMessage onMessage(HudMessage m, MessageContext ctx) {
            suit = m.v[0]; level = m.v[1]; type = m.v[2]; seconds = m.v[3];
            rank = m.v[4]; xp = m.v[5]; max = m.v[6]; power = m.v[7]; skills = m.v[8]; phasing = m.v[9];
            return null;
        }
    }
}
