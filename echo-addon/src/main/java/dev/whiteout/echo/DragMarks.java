package dev.whiteout.echo;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public record DragMarks(Vec3d start,float yaw) implements CustomPayload {
    public static final Id<DragMarks> ID=new Id<>(Identifier.of("whiteout_echo","drag"));
    public static final PacketCodec<RegistryByteBuf,DragMarks> CODEC=PacketCodec.of(
        (packet,buffer)->{buffer.writeVec3d(packet.start);buffer.writeFloat(packet.yaw);},
        buffer->new DragMarks(buffer.readVec3d(),buffer.readFloat()));
    public Id<DragMarks> getId(){return ID;}
}
