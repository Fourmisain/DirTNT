package fourmisain.dirtnt.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import fourmisain.dirtnt.DirTnt;
import fourmisain.dirtnt.Dirtable;
import net.minecraft.core.dispenser.IgniteDispenseBehavior;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Modifies the FLINT_AND_STEEL dispenser behavior to light Dirt TNT
 *
 * This mixin may be replaced with an additional level.getBlockState(pos).getBlock() check inside overridePrimeTnt(),
 * since the FLINT_AND_STEEL DispenserBehavior removes the block *after* priming the TNT.
 * This is a tad more efficient though.
 */
@Mixin(IgniteDispenseBehavior.class)
public abstract class IgniteDispenseBehaviorMixin {
	@Inject(
		method = "tryIgnite",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/TntBlock;prime(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z"
		)
	)
	private static void enableDispensedTntDirtOverride(CallbackInfoReturnable<Boolean> cir, @Local(name = "target") BlockState targetPos) {
		DirTnt.dirtyOverride = ((Dirtable) targetPos.getBlock()).getDirtType();
	}

	@Inject(
		method = "tryIgnite",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/TntBlock;prime(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)Z",
			shift = At.Shift.AFTER
		)
	)
	private static void disableDispensedTntDirtOverride(CallbackInfoReturnable<Boolean> cir) {
		DirTnt.dirtyOverride = null;
	}
}
