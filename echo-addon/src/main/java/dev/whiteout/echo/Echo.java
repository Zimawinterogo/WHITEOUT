package dev.whiteout.echo;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.Items;

public final class Echo implements ModInitializer {
    private static final String MARK = "whiteout_signal_echo";
    public void onInitialize() { net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(Vision.ID,Vision.CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(DragMarks.ID,DragMarks.CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(Escape.ID,Escape.CODEC);
        Encounter.register();
        ServerEntityEvents.ENTITY_LOAD.register((entity,world)->{
            if (!(entity instanceof ArmorStandEntity actor) || !actor.getCommandTags().contains(MARK)) return;
            var head = actor.getEquippedStack(EquipmentSlot.HEAD).copy();
            if (!head.isOf(Items.WITHER_SKELETON_SKULL) || marked(actor)) return;
            NbtComponent.set(DataComponentTypes.CUSTOM_DATA, head, data -> data.putBoolean(MARK,true));
            actor.equipStack(EquipmentSlot.HEAD,head);
        });
    }
    public static boolean marked(ArmorStandEntity actor) {
        var head = actor.getEquippedStack(EquipmentSlot.HEAD);
        return head.isOf(Items.WITHER_SKELETON_SKULL) &&
            head.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).contains(MARK);
    }
}
