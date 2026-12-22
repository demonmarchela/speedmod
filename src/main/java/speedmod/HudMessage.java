package speedmod;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class HudMessage implements IMessage {
    public static volatile boolean suit;
    public static volatile int level, type, seconds;
    private boolean s;
    private int l, t, sec;

    public HudMessage() {}
    public HudMessage(boolean s, int l, int t, int sec) { this.s = s; this.l = l; this.t = t; this.sec = sec; }
    public void fromBytes(ByteBuf b) { s = b.readBoolean(); l = b.readByte(); t = b.readByte(); sec = b.readInt(); }
    public void toBytes(ByteBuf b) { b.writeBoolean(s); b.writeByte(l); b.writeByte(t); b.writeInt(sec); }

    public static class Handler implements IMessageHandler<HudMessage, IMessage> {
        public IMessage onMessage(HudMessage m, MessageContext ctx) {
            suit = m.s; level = m.l; type = m.t; seconds = m.sec;
            return null;
        }
    }
}
