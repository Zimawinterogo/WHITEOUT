package dev.whiteout.power;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/** One small server->client channel; clients never advance the story themselves. */
public final class LakeStoryPackets {
 private LakeStoryPackets() {}
 public static final int OBJECTIVE=0, DIALOGUE=1, CLEAR=2, RESET=3, PAUSE=16;
 public record Story(int kind, String text) implements CustomPayload {
  public static final Id<Story> ID=new Id<>(PowerDevices.id("lake_story_event"));
  public static final PacketCodec<RegistryByteBuf,Story> CODEC=PacketCodec.ofStatic(
   (buf,message)->{buf.writeVarInt(message.kind());buf.writeString(message.text(),4096);},
   buf->new Story(buf.readVarInt(),buf.readString(4096)));
  @Override public Id<? extends CustomPayload> getId(){return ID;}
 }
 public record HistoryPage(int index,int total,int cycle,String kind,String speaker,String text) implements CustomPayload {
  public static final Id<HistoryPage> ID=new Id<>(PowerDevices.id("solo_history_page"));
  public static final PacketCodec<RegistryByteBuf,HistoryPage> CODEC=PacketCodec.ofStatic(
   (buf,m)->{buf.writeVarInt(m.index());buf.writeVarInt(m.total());buf.writeVarInt(m.cycle());buf.writeString(m.kind(),16);buf.writeString(m.speaker(),128);buf.writeString(m.text(),512);},
   buf->new HistoryPage(buf.readVarInt(),buf.readVarInt(),buf.readVarInt(),buf.readString(16),buf.readString(128),buf.readString(512)));
  @Override public Id<? extends CustomPayload> getId(){return ID;}
 }
 public static void register(){PayloadTypeRegistry.playS2C().register(Story.ID,Story.CODEC);PayloadTypeRegistry.playS2C().register(HistoryPage.ID,HistoryPage.CODEC);}
}
