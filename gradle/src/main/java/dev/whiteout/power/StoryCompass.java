package dev.whiteout.power;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;

public final class StoryCompass {
 private StoryCompass(){}
 public static boolean is(ItemStack s){
  var tag=s.get(DataComponentTypes.CUSTOM_DATA);
  return s.isOf(Items.COMPASS)&&tag!=null&&tag.copyNbt().getBoolean("whiteout_story_compass");
 }
 static ItemStack create(){
  var s=new ItemStack(Items.COMPASS);
  var tag=new NbtCompound();tag.putBoolean("whiteout_story_compass",true);
  s.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(tag));
  s.set(DataComponentTypes.CUSTOM_NAME,Text.literal("Компас Ильи"));
  s.set(DataComponentTypes.MAX_STACK_SIZE,1);
  return s;
 }
 static boolean reconcile(ServerPlayerEntity p){
  var inv=p.getInventory();var cursor=p.currentScreenHandler.getCursorStack();
  boolean found=is(cursor);
  if(found&&cursor.getCount()>1)cursor.setCount(1);
  for(int i=0;i<inv.size();i++){
   var s=inv.getStack(i);if(!is(s))continue;
   if(found)inv.removeStack(i);
   else {found=true;if(s.getCount()>1)s.setCount(1);}
  }
  return found;
 }
}
