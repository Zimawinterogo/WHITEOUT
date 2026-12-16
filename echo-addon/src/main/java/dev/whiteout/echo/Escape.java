package dev.whiteout.echo;

import java.util.List;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public record Escape(List<Vec3d> path) implements CustomPayload {
    public static final Id<Escape> ID=new Id<>(Identifier.of("whiteout_echo","escape"));
    public static final PacketCodec<RegistryByteBuf,Escape> CODEC=PacketCodec.of(
        (packet,buffer)->buffer.writeCollection(packet.path,(out,pos)->out.writeVec3d(pos)),
        buffer->new Escape(buffer.readList(input->input.readVec3d())));
    public Id<Escape> getId(){return ID;}
}
