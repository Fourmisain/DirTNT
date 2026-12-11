package fourmisain.dirtnt.mixin;

import com.mojang.serialization.MapCodec;
import fourmisain.dirtnt.DirTnt;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DispenseBehaviorTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static fourmisain.dirtnt.DirTnt.DIRT_TNT_DISPENSE_BEHAVIOR_TYPE_ID;

@Mixin(DispenseBehaviorTypes.class)
public interface DispenseBehaviorTypesMixin {
	@Inject(method = "bootstrap", at = @At("TAIL"))
	private static void add(WritableRegistry<MapCodec<? extends DispenseBehavior>> registry, CallbackInfo ci) {
		Registry.register(registry, DIRT_TNT_DISPENSE_BEHAVIOR_TYPE_ID, DirTnt.SpawnDirTntDispenseBehavior.MAP_CODEC);
	}
}
