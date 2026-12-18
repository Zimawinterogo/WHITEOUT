package dev.whiteout.power;

import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.*;
import net.minecraft.registry.tag.BlockTags;
import dev.whiteout.power.lobby.Party;

public final class ForestEffort {
 private ForestEffort(){}
 public static boolean inside(PlayerEntity p){
  if(p==null||p.isCreative()||p.isSpectator()||!p.getWorld().getRegistryKey().equals(World.OVERWORLD))return false;
  int x=p.getBlockX()-8192,z=p.getBlockZ()-8192;
  return x>=0&&z>=0&&x<1024&&z<1792&&x%384<256&&z%384<256;
 }
 // Sample the roof, not the sky light level: dense spruce crowns are not shelters.
 public static boolean covered(PlayerEntity p){
  var w=p.getWorld();
  int roofs=0;
  var cursor=new BlockPos.Mutable();
  for(int side=0;side<5;side++){
   int x=p.getBlockX()+(side==1?1:side==2?-1:0);
   int z=p.getBlockZ()+(side==3?1:side==4?-1:0);
   for(int dy=2;dy<=9;dy++){
    cursor.set(x,p.getBlockY()+dy,z);
    var b=w.getBlockState(cursor);
    if(b.isAir()||b.isIn(BlockTags.LEAVES)||b.isIn(BlockTags.LOGS)||b.isOf(Blocks.SNOW)||b.isOf(Blocks.SNOW_BLOCK))continue;
    if(b.isSolidBlock(w,cursor)||b.getBlock() instanceof SlabBlock||b.getBlock() instanceof StairsBlock){roofs++;break;}
   }
  }
  return roofs>=4;
 }
 public record Exposure(int percent) implements CustomPayload{
  public static final Id<Exposure> ID=new Id<>(PowerDevices.id("forest_exposure"));
  static final PacketCodec<RegistryByteBuf,Exposure> CODEC=PacketCodec.ofStatic((b,p)->b.writeByte(p.percent),b->new Exposure(b.readUnsignedByte()));
  public Id<? extends CustomPayload> getId(){return ID;}
 }
 private static final class Sample{
  int percent,last=-100,frozen;
  double x,z;
  boolean moving,hinted;
  final ShelterRest rest=new ShelterRest();
  double y;
 }
 private static final WeakHashMap<ServerPlayerEntity,Sample> samples=new WeakHashMap<>();
 public record Warmth(int samples) implements CustomPayload{
  public static final Id<Warmth> ID=new Id<>(PowerDevices.id("shelter_warmth"));
  static final PacketCodec<RegistryByteBuf,Warmth> CODEC=PacketCodec.ofStatic((b,p)->b.writeByte(p.samples),b->new Warmth(b.readUnsignedByte()));
  public Id<? extends CustomPayload> getId(){return ID;}
 }
 private static void rest(ServerPlayerEntity p,Sample s,boolean roof,double distance){
  if(!ServerPlayNetworking.canSend(p,Warmth.ID))return;
  var hunger=p.getHungerManager();
  boolean crouch=p.isSneaking()&&p.getMainHandStack().isEmpty()&&!p.isUsingItem()&&!p.hasVehicle()&&p.isOnGround();
  int before=s.rest.remaining();
  boolean paid=s.rest.sample(roof,crouch,s.moving&&distance<.035&&Math.abs(s.y-p.getY())<.035,hunger.getFoodLevel());
  s.y=p.getY();
  int left=s.rest.remaining();
  String message=null;
  if(paid){
   if(hunger.getSaturationLevel()>=1)hunger.setSaturationLevel(hunger.getSaturationLevel()-1);
   else hunger.setFoodLevel(hunger.getFoodLevel()-1);
   message="Согрелся. На улице холод растёт вдвое медленнее · 60 с";
  }else if(s.rest.progress()>0){
   message="Отдых · "+((14-s.rest.progress())/2)+" с · −1 насыщения или сытости · встань для отмены";
  }else if(roof&&left==0&&crouch&&hunger.getFoodLevel()<8){
   message="Сначала поешь. Для отдыха нужно 4 значка еды";
  }else if(roof&&!s.hinted&&s.percent>=20&&left==0){
   message="Чтобы запастись теплом, присядь с пустой рукой на 6 секунд";
   s.hinted=true;
  }else if(left!=before&&left%30==0)message=left==0?"Запас тепла иссяк":"Запас тепла · "+left/2+" с";
  if(message!=null)p.sendMessage(net.minecraft.text.Text.literal(message),true);
  if(left>0||before>0)ServerPlayNetworking.send(p,new Warmth(left));
 }
 static void resetForReplay(ServerPlayerEntity p){
  samples.remove(p);
  p.setHealth(p.getMaxHealth());
  var food=new net.minecraft.nbt.NbtCompound();
  food.putInt("foodLevel",20);
  food.putFloat("foodSaturationLevel",2f); // Session 01 starting world
  food.putFloat("foodExhaustionLevel",0f);
  food.putInt("foodTickTimer",0);
  p.getHungerManager().readNbt(food);
 }
 public static void register(){
  PayloadTypeRegistry.playS2C().register(Warmth.ID,Warmth.CODEC);
  PayloadTypeRegistry.playC2S().register(Exposure.ID,Exposure.CODEC);
  ServerPlayNetworking.registerGlobalReceiver(Exposure.ID,(v,c)->{
   var p=c.player();
   if(!inside(p)||v.percent>100)return;
   var s=samples.computeIfAbsent(p,k->new Sample());
   s.last=p.age;s.percent=v.percent;
  });
  ServerTickEvents.END_SERVER_TICK.register(server->{
   if(server.getTicks()%10!=0)return;
   for(var p:server.getPlayerManager().getPlayerList()){
    if(!inside(p)||!p.isAlive()||!Party.active(p)||SignalStory.finished(p)){samples.remove(p);continue;}
    var s=samples.computeIfAbsent(p,k->new Sample());
    boolean roof=covered(p);
    double distance=Math.hypot(p.getX()-s.x,p.getZ()-s.z);
    if(s.moving&&distance<=4&&distance>.05&&!p.hasVehicle()&&!p.getAbilities().flying){
     // One food point per 125 m outdoors, once initial saturation runs out.
     p.getHungerManager().addExhaustion((float)distance*(roof?.007f:s.percent>=70?.041f:.032f));
    }
    rest(p,s,roof,distance);
    s.moving=true;s.x=p.getX();s.z=p.getZ();
    if(roof||s.percent<99||p.age-s.last>60){s.frozen=0;continue;}
    if(++s.frozen>=24){
     s.frozen=0;
     p.damage(p.getDamageSources().freeze(),1f);
    }
   }
  });
 }
}
