package dev.whiteout.echo;
import java.util.UUID;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record Vision(UUID skin) implements CustomPayload {
    public static final Id<Vision> ID=new Id<>(Identifier.of("whiteout_echo","vision"));
    public static final PacketCodec<RegistryByteBuf,Vision> CODEC=PacketCodec.of(
        (packet,buffer)->buffer.writeUuid(packet.skin), buffer->new Vision(buffer.readUuid()));
    public Id<Vision> getId(){return ID;}
}
