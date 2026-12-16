package dev.whiteout.echo.mixin; import dev.whiteout.echo.*;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class EchoMixin {
    @Inject(method="render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",at=@At("HEAD"),cancellable=true)
    private void drawEcho(LivingEntity entity,float yaw,float delta,MatrixStack matrices,VertexConsumerProvider buffers,int light,CallbackInfo callback) {
        if (entity instanceof ArmorStandEntity actor && Echo.marked(actor)) {
            if(!actor.isInvisible())EchoModel.draw(actor,delta,matrices,buffers,light);
            callback.cancel();
        }
    }
}
