package dev.whiteout.power.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.font.TrueTypeFontLoader;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Use the installed Windows face for dialogue only. No system fonts in the JAR. */
@Mixin(TrueTypeFontLoader.class)
abstract class DialogueFontMixin {
 @WrapOperation(method="load",at=@At(value="INVOKE",target="Lnet/minecraft/resource/ResourceManager;open(Lnet/minecraft/util/Identifier;)Ljava/io/InputStream;"))
 private InputStream whiteout$dialogueFont(ResourceManager resources,Identifier id,Operation<InputStream> original) throws IOException {
  if(!id.toString().equals("whiteout:font/dialogue.ttf"))return original.call(resources,id);
  if(resources.getResource(id).isPresent())return original.call(resources,id);
  String windows=System.getenv("WINDIR");
  if(windows!=null&&!windows.isBlank()){
   try{return Files.newInputStream(Path.of(windows,"Fonts","seguisb.ttf"));}
   catch(IOException|SecurityException ignored){ /* Fall back to the bundled Cyrillic face. */ }
  }
  return original.call(resources,Identifier.of("whiteout","font/field.ttf"));
 }
}