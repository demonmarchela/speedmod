package speedmod;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class KeyMessage implements IMessage {
    private int action;
    public KeyMessage() {}
    public KeyMessage(int action) { this.action = action; }
    public void fromBytes(ByteBuf b) { action = b.readByte(); }
    public void toBytes(ByteBuf b) { b.writeByte(action); }

    public static class Handler implements IMessageHandler<KeyMessage, IMessage> {
        public IMessage onMessage(final KeyMessage m, MessageContext ctx) {
            final EntityPlayerMP p = ctx.getServerHandler().player;
            p.getServerWorld().addScheduledTask(() -> Powers.use(p, m.action));
            return null;
        }
    }
}
