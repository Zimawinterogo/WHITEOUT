package dev.whiteout.power.mixin;
import dev.whiteout.power.StoryCompass;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenHandler.class)
abstract class CompassClickMixin {
 @Inject(method="onSlotClick",at=@At("HEAD"),cancellable=true)
 private void whiteout$click(int index,int button,SlotActionType type,PlayerEntity p,CallbackInfo ci){
  var h=(ScreenHandler)(Object)this;var inv=p.getInventory();
  var slot=index>=0&&index<h.slots.size()?h.slots.get(index):null;
  boolean own=slot!=null&&slot.inventory==inv;
  boolean cursor=StoryCompass.is(h.getCursorStack());
  boolean target=slot!=null&&StoryCompass.is(slot.getStack());
  boolean swap=type==SlotActionType.SWAP&&button>=0&&button<inv.size()&&StoryCompass.is(inv.getStack(button));
  if(!cursor&&!target&&!swap)return;
  if(type==SlotActionType.PICKUP&&(own||target&&!cursor&&h.getCursorStack().isEmpty()))return;
  if(type==SlotActionType.SWAP&&own)return;
  if(type==SlotActionType.QUICK_MOVE&&target&&(!own||h==p.playerScreenHandler))return;
  ci.cancel();if(!p.getWorld().isClient)h.syncState();
 }
}
