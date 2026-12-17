package dev.whiteout.echo;

import java.lang.reflect.Field;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.sound.*;
import net.minecraft.particle.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class Encounter {
    private static final Map<MinecraftServer,Encounter> running=new HashMap<>();
    private final Object story;
    private final Field state,cycle,actorId,failures,step,events;
    private ArmorStandEntity actor;
    private ServerWorld world;
    private Vec3d origin,shelter,previous,goal,hide,seen;
    private List<ServerPlayerEntity> group;
    private Runnable save;
    private int lease,age,idle,stops,vanish,search,cooldown,mode;
    private double stride,budget,speed,afterCover;
    private boolean moving;
    private UUID observer;
    private Deque<Vec3d> path=new ArrayDeque<>();
    private final Map<UUID,Vec3d> checkpoints=new HashMap<>();

    public static void register(){
        ServerTickEvents.END_SERVER_TICK.register(server->{
            var scene=running.get(server);
            if(scene!=null&&scene.lease-->0&&scene.currentActor())scene.tick();
            else running.remove(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(running::remove);
    }
    private static Field field(Class<?> type,String name){
        try{
            var result=type.getDeclaredField(name);
            result.setAccessible(true);
            return result;
        }catch(ReflectiveOperationException error){throw new IllegalStateException(error);}
    }
    public Encounter(Object story){
        this.story=story;
        state=field(story.getClass(),"state");
        cycle=field(state.getType(),"cycle");
        step=field(state.getType(),"step");
        events=field(state.getType(),"events");
        actorId=field(state.getType(),"actor");
        failures=field(state.getType(),"failures");
    }
    private Object read(Field field){
        try{return field.get(state.get(story));}
        catch(IllegalAccessException error){throw new IllegalStateException(error);}
    }
    private void write(Field field,Object value){
        try{field.set(state.get(story),value);save.run();}
        catch(IllegalAccessException error){throw new IllegalStateException(error);}
    }
    public int activeCycle(){return read(actorId)!=null&&(int)read(step)==1?(int)read(cycle):0;}

    private boolean currentActor(){
        return actor!=null&&actor.isAlive()&&activeCycle()==mode&&actor.getUuid().equals(read(actorId));
    }

    public void update(List<ServerPlayerEntity> players,BlockPos start,BlockPos entry,Runnable persist){
        if(players.isEmpty())return;
        world=players.getFirst().getServerWorld();
        if(!(world.getEntity((UUID)read(actorId)) instanceof ArmorStandEntity stand)
            ||!stand.getCommandTags().contains("whiteout_signal_echo"))return;
        group=players;
        save=persist;
        origin=Vec3d.ofBottomCenter(start);
        shelter=Vec3d.ofBottomCenter(entry);
        if(actor!=stand){
            actor=stand;
            actor.setInvisible(false);
            mode=activeCycle();
            age=idle=stops=vanish=search=cooldown=0;
            speed=stride=budget=afterCover=0;
            moving=false;
            previous=goal=hide=seen=null;
            observer=null;
            checkpoints.clear();
            path.clear();
            var trail=new Trail(world);
            var spawn=trail.safe(actor.getPos(),5);
            // SignalStory currently spawns at track + 18; older maps used + 9.
            // Keep a visible distant spawn, and only search if the crest hides it.
            if(mode==5&&(actor.getPos().distanceTo(origin.add(0,0,18))<1
                        ||actor.getPos().distanceTo(origin.add(0,0,9))<1)){
                var viewer=players.getFirst();
                if(spawn==null||spawn.distanceTo(viewer.getPos())<10
                        ||!trail.visible(viewer,spawn.add(0,1.65,0))){
                    searchSpawn:
                    for(int dz=18;dz>=10;dz--){
                        for(int dx:new int[]{0,1,-1,2,-2}){
                            var candidate=trail.floor(origin.add(dx,0,dz));
                            if(candidate!=null&&candidate.distanceTo(viewer.getPos())>=10
                                &&trail.visible(viewer,candidate.add(0,1.65,0))){
                                spawn=candidate;
                                break searchSpawn;
                            }
                        }
                    }
                }
            }
            if(spawn!=null)actor.setPosition(spawn);
        }
        lease=5;
        running.put(world.getServer(),this);
    }

    private void sound(Vec3d pos,SoundEvent sound,float volume,float pitch){
        world.playSound(null,pos.x,pos.y,pos.z,sound,SoundCategory.HOSTILE,volume,pitch);
    }
    private void foot(Vec3d pos){
        sound(pos,SoundEvents.BLOCK_SNOW_STEP,1.05f,.64f+world.random.nextFloat()*.15f);
        sound(pos,SoundEvents.BLOCK_WOOL_STEP,.55f,.56f);
        world.spawnParticles(ParticleTypes.SNOWFLAKE,pos.x,pos.y+.12,pos.z,5,.18,.09,.18,.025);
    }
    private boolean safeInside(ServerPlayerEntity player){
        if(mode!=8)return player.getPos().distanceTo(shelter)<=8;
        // Match SignalStory's threshold at the north entrance, including in DUO.
        double z=player.getZ()-shelter.z+.5;
        double y=player.getY()-shelter.y;
        return z>=1.3&&z<8&&Math.abs(player.getX()-shelter.x)<5&&y>=0&&y<3;
    }

    @SuppressWarnings("unchecked")
    public void roadside(List<ServerPlayerEntity> players,BlockPos target,Runnable persist){
        int c=(int)read(cycle);
        int stage=(int)read(step);
        if(c==4&&stage!=0||c==6&&stage!=1||c==7&&stage!=0)return;
        Set<String> history=(Set<String>)read(events);
        String key="echo.approach."+c;
        if(history.contains(key))return;
        for(var player:players){
            var at=player.getPos();
            double distance=at.distanceTo(target.toCenterPos());
            if(distance<(c==6?6:16)||distance>(c==6?13:30))continue;
            var level=player.getServerWorld();
            var forward=target.toCenterPos().subtract(at).multiply(1,0,1).normalize();
            var across=new Vec3d(-forward.z,0,forward.x);
            var trail=new Trail(level);
            if(c==6){
                // Knock from the actual cabin, audible only on the approach.
                level.playSound(null,target,SoundEvents.BLOCK_WOOD_HIT,SoundCategory.BLOCKS,1f,.61f);
                level.spawnParticles(ParticleTypes.SNOWFLAKE,target.getX()+.5,target.getY()+1.8,target.getZ()+.5,18,.45,.18,.33,.014);
            }else{
                var spot=trail.safe(at.add(forward.multiply(5)).add(across.multiply(c==4?3:-1)),2);
                if(spot==null)continue;
                if(c==4){
                    level.playSound(null,spot.x,spot.y,spot.z,SoundEvents.BLOCK_WOOD_BREAK,SoundCategory.BLOCKS,.58f,.68f);
                    level.spawnParticles(ParticleTypes.SNOWFLAKE,spot.x,spot.y+2.5,spot.z,48,.48,.36,.48,.025);
                }else{
                    level.playSound(null,spot.x,spot.y,spot.z,SoundEvents.BLOCK_SNOW_STEP,SoundCategory.HOSTILE,1,.58f);
                    float yaw=(float)Math.toDegrees(Math.atan2(across.x,-across.z));
                    for(var viewer:players)if(viewer.getPos().distanceTo(spot)<24&&ServerPlayNetworking.canSend(viewer,DragMarks.ID))
                        ServerPlayNetworking.send(viewer,new DragMarks(spot,yaw));
                }
            }
            history.add(key);persist.run();break;
        }
    }
    public int chapter(){return (int)read(cycle);}

    private boolean present(ServerPlayerEntity player){
        return player.isAlive()&&!player.isSpectator()&&player.getWorld()==world
            &&world.getServer().getPlayerManager().getPlayer(player.getUuid())==player;
    }

    private void tick(){
        var player=group.stream().filter(this::present)
            .filter(p->!safeInside(p)||mode==5&&vanish>0)
            .min(Comparator.comparingDouble(actor::squaredDistanceTo)).orElse(null);
        if(player==null||player.getPos().distanceTo(origin)>120){observer=null;return;}
        age++;
        if(!player.getUuid().equals(observer)){
            observer=player.getUuid();
            previous=player.getPos();
            seen=null;search=0;
        }
        var trail=new Trail(world);
        if(mode==5)watch(player,trail);
        else chase(player,trail);
        previous=player.getPos();
    }

    private void watch(ServerPlayerEntity player,Trail trail){
        if(vanish>0){
            double walked=player.getPos().subtract(previous).horizontalLength();
            if(walked<1.5)afterCover+=walked;
            ++vanish;
            if(vanish>=13&&(afterCover>=3.2||vanish>=120)){
                for(var member:group){
                    if(!present(member))continue;
                    Vec3d back=member.getRotationVec(1).multiply(-1,0,-1).normalize();
                    Vec3d behind=member.getPos().add(back.multiply(2.2));
                    foot(behind);
                    if(ServerPlayNetworking.canSend(member,DragMarks.ID))
                        ServerPlayNetworking.send(member,new DragMarks(behind,member.getYaw()));
                }
                actor.discard();
                write(actorId,null);
            }
            return;
        }
        double distance=player.getPos().subtract(previous).horizontalLength();
        if(distance>.025&&distance<1.5){
            idle=0;moving=true;
            budget=Math.min(1.8,budget+distance*.87);
        }else{
            idle++;
            if(moving&&idle==4){
                moving=false;stops++;budget=.82;stride=.6;
            }
        }
        var ahead=shelter.subtract(origin).multiply(1,0,1).normalize();
        if(hide==null&&(stops>=2||player.getPos().distanceTo(origin)>19)&&age%10==0&&(!moving&&idle>12||stops<2))
            hide=trail.cover(player,actor.getPos());
        if(hide!=null){
            if(actor.getPos().distanceTo(hide)<3.5&&!trail.visible(player,actor.getPos().add(0,1.6,0))&&!trail.visible(player,actor.getPos().add(0,2.8,0))){
                vanish=1;
                actor.setInvisible(true);
                return;
            }
            if(age%40==0&&trail.visible(player,hide.add(0,1.6,0)))hide=null;
            if(hide!=null){
                if(actor.getPos().distanceTo(hide)<.65 && trail.fits(hide))actor.setPosition(hide);
                else if(walk(trail,hide,.145)<.001 && age%20==0)hide=null;
            }
        }else if(budget>0){
            budget=Math.max(0,budget-walk(trail,actor.getPos().add(ahead.multiply(4)),Math.min(.16,budget)));
            if(budget<.005)budget=0;
        }else if(idle>100&&idle%120<26&&actor.distanceTo(player)>6){
            walk(trail,player.getPos(),.085);
        }
    }

    private void chase(ServerPlayerEntity player,Trail trail){
        if(age==1)sound(actor.getPos(),SoundEvents.BLOCK_POWDER_SNOW_BREAK,.7f,.65f);
        if(age<40)return;
        if(age==40)seen=origin;
        int count=(int)read(failures);
        if(cooldown>0){cooldown--;return;}
        for(var member:group){
            if(!present(member)||safeInside(member)||member.getPos().distanceTo(shelter)<8)continue;
            var last=checkpoints.get(member.getUuid());
            if(last!=null&&last.distanceTo(shelter)-member.getPos().distanceTo(shelter)<9)continue;
            var spot=trail.safe(member.getPos(),2);
            if(spot!=null&&spot.distanceTo(member.getPos())<2.5)checkpoints.put(member.getUuid(),spot);
        }
        double distance=actor.distanceTo(player);
        boolean visible=distance<30&&trail.visible(player,actor.getPos().add(0,1.75,0));
        if(visible){
            if(seen==null){
                sound(actor.getPos(),SoundEvents.BLOCK_SNOW_BREAK,.91f,.52f);
                actor.setYaw((float)Math.toDegrees(Math.atan2(actor.getX()-player.getX(),player.getZ()-actor.getZ())));
            }
            seen=player.getPos();search=0;
        }else if(++search>80){
            if(seen!=null)sound(actor.getPos(),SoundEvents.BLOCK_SNOW_STEP,.7f,.55f);
            seen=null;speed=0;path.clear();return;
        }else if(seen!=null&&search==28){
            // Losing line of sight buys time. Investigate the last visible position.
            sound(actor.getPos(),SoundEvents.BLOCK_WOOD_HIT,.65f,.48f);
            speed=0;path.clear();
        }
        if(!visible&&search>=28&&search<45)return;
        if(visible&&distance<2.4&&Math.abs(actor.getY()-player.getY())<1.8&&count<2){
            var checkpoint=checkpoints.get(player.getUuid());
            if(checkpoint!=null&&trail.fits(checkpoint)&&checkpoint.equals(trail.floor(checkpoint))){
                var away=origin.subtract(shelter).multiply(1,0,1).normalize();
                var reset=trail.safe(checkpoint.add(away.multiply(count==0?12:15)),4);
                if(reset==null)reset=trail.safe(origin.add(0,0,9),4);
                if(reset!=null&&reset.distanceTo(checkpoint)>7){
                    player.teleport(world,checkpoint.x,checkpoint.y,checkpoint.z,player.getYaw(),player.getPitch());
                    actor.setPosition(reset);
                    if(ServerPlayNetworking.canSend(player,Escape.ID)){
                        var track=trail.route(checkpoint,checkpoint.add(away.multiply(-11)));
                        var run=track.stream().skip(1).limit(8).toList();
                        if(run.size()>1)ServerPlayNetworking.send(player,new Escape(run));
                    }
                    cooldown=55;speed=0;seen=null;path.clear();
                    write(failures,count+1);
                    return;
                }
            }
        }
        if(seen==null)return;
        if(count>=2&&distance<3.5)return;
        double limit=count==0?.246:count==1?.205:.131;
        if(!visible)limit=Math.min(limit,.135);
        if(visible&&distance<7&&count<2&&age%28==0){
            sound(actor.getPos(),SoundEvents.ENTITY_PLAYER_BREATH,.8f,.56f);
        }
        speed=Math.min(limit,speed+.006);
        walk(trail,seen,speed);
    }

    private double walk(Trail trail,Vec3d target,double amount){
        Vec3d from=actor.getPos();
        if(path.isEmpty()&&age%5!=0&&goal!=null)return 0;
        if(path.isEmpty()||goal==null||goal.distanceTo(target)>2.5||age%20==0){
            goal=target;
            var anchor=trail.floor(from);
            if(anchor==null)anchor=from;
            path=trail.route(anchor,target);
            if(anchor.distanceTo(from)>.025 && !path.isEmpty() && path.peek().distanceTo(from)>anchor.distanceTo(path.peek()))
                path.addFirst(anchor);
        }
        if(path.isEmpty())return 0;
        var next=path.peek();
        double length=next.subtract(from).horizontalLength();
        Vec3d dest=length<=amount?next:from.lerp(next,amount/length);
        if(next.y>from.y||length>amount)dest=new Vec3d(dest.x,Math.max(from.y,next.y),dest.z);
        if(!trail.fits(dest)){
            dest=new Vec3d(dest.x,from.y,dest.z);
            if(!trail.fits(dest)){path.clear();return 0;}
        }
        if(dest.distanceTo(next)<.015)path.remove();
        if(dest.subtract(from).horizontalLength()>.001)
            actor.setYaw((float)Math.toDegrees(Math.atan2(from.x-dest.x,dest.z-from.z)));
        actor.setPosition(dest);
        double moved=dest.subtract(from).horizontalLength();
        stride+=moved;
        if(stride>1.22){stride-=1.22;foot(dest);}
        return moved;
    }
}




