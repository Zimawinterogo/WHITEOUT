package dev.whiteout.power.mixin;

import net.minecraft.client.gui.screen.ingame.BookScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BookScreen.class)
public interface BookPageAccess {
 @Accessor("contents") BookScreen.Contents whiteout$contents();
 @Accessor("pageIndex") int whiteout$page();
}
