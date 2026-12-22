package speedmod;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class HudMessage implements IMessage {
    public static volatile int suit = -1, level, type, seconds, rank, xp, max;
    private final int[] v = new int[7];

    public HudMessage() {}
    public HudMessage(int... values) { System.arraycopy(values, 0, v, 0, 7); }
    public void fromBytes(ByteBuf b) { for (int i = 0; i < 7; i++) v[i] = b.readInt(); }
    public void toBytes(ByteBuf b) { for (int i : v) b.writeInt(i); }

    public static class Handler implements IMessageHandler<HudMessage, IMessage> {
        public IMessage onMessage(HudMessage m, MessageContext ctx) {
            suit = m.v[0]; level = m.v[1]; type = m.v[2]; seconds = m.v[3];
            rank = m.v[4]; xp = m.v[5]; max = m.v[6];
            return null;
        }
    }
}
