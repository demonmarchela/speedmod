package speedmod;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class BoltMessage implements IMessage {
    public static class Bolt {
        public double ax, ay, az, bx, by, bz;
        public int color;
        public long born;
    }
    public static final List<Bolt> ACTIVE = new CopyOnWriteArrayList<>();
    private Bolt bolt = new Bolt();

    public BoltMessage() {}
    public BoltMessage(Vec3d a, Vec3d b, int color) {
        bolt.ax = a.x; bolt.ay = a.y; bolt.az = a.z;
        bolt.bx = b.x; bolt.by = b.y; bolt.bz = b.z;
        bolt.color = color;
    }
    public void fromBytes(ByteBuf b) {
        bolt.ax = b.readDouble(); bolt.ay = b.readDouble(); bolt.az = b.readDouble();
        bolt.bx = b.readDouble(); bolt.by = b.readDouble(); bolt.bz = b.readDouble();
        bolt.color = b.readInt();
    }
    public void toBytes(ByteBuf b) {
        b.writeDouble(bolt.ax); b.writeDouble(bolt.ay); b.writeDouble(bolt.az);
        b.writeDouble(bolt.bx); b.writeDouble(bolt.by); b.writeDouble(bolt.bz);
        b.writeInt(bolt.color);
    }

    public static class Handler implements IMessageHandler<BoltMessage, IMessage> {
        public IMessage onMessage(BoltMessage m, MessageContext ctx) {
            m.bolt.born = System.currentTimeMillis();
            if (ACTIVE.size() < 150) ACTIVE.add(m.bolt);
            return null;
        }
    }
}
