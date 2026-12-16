package dev.whiteout.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** Server-owned editor state. Writes still go through the validated Brigadier command. */
public record FieldMenuPacket(int cycle, long start, long thermos, String message) implements CustomPayload {
 public static final Id<FieldMenuPacket> ID=new Id<>(PowerDevices.id("field_menu"));
 private static final PacketCodec<RegistryByteBuf,FieldMenuPacket> CODEC=PacketCodec.ofStatic(
  (b,p)->{b.writeVarInt(p.cycle);b.writeLong(p.start);b.writeLong(p.thermos);b.writeString(p.message,512);},
  b->new FieldMenuPacket(b.readVarInt(),b.readLong(),b.readLong(),b.readString(512)));
 public Id<? extends CustomPayload> getId(){return ID;}
 static void register(){PayloadTypeRegistry.playS2C().register(ID,CODEC);}
}
