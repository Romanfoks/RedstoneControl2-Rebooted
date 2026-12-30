package cd4017be.rs_ctr2.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import cd4017be.api.grid.IGridItem;
import cd4017be.rs_ctr2.integration.SableProbeCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.ClientHooks;

/**
 * When working on grid microblocks with an RC2 item in hand, left click must
 * always run vanilla microblock removal instead of Sable's sub-level punch.
 * Priority 2000 ensures this runs before Sable's attack mixin.
 */
@Mixin(value = Minecraft.class, priority = 2000)
public abstract class MinecraftMixin {

	@Shadow private int missTime;
	@Shadow public MultiPlayerGameMode gameMode;
	@Shadow public net.minecraft.client.player.LocalPlayer player;
	@Shadow public net.minecraft.client.multiplayer.ClientLevel level;
	@Shadow public HitResult hitResult;

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void rs_ctr2$breakMicroblockOnSublevel(CallbackInfoReturnable<Boolean> cir) {
		Minecraft mc = (Minecraft)(Object)this;
		if (this.missTime > 0 || this.hitResult == null || this.player == null || this.player.isHandsBusy()) return;
		ItemStack stack = this.player.getItemInHand(InteractionHand.MAIN_HAND);
		if (!(stack.getItem() instanceof IGridItem)) return;
		var inputEvent = ClientHooks.onClickInput(0, mc.options.keyAttack, InteractionHand.MAIN_HAND);
		if (inputEvent.isCanceled() || this.hitResult.getType() != HitResult.Type.BLOCK) return;
		BlockHitResult hit = (BlockHitResult)this.hitResult;
		BlockPos pos = hit.getBlockPos();
		BlockPos hostPos = SableProbeCompat.resolveHost(this.level, pos);
		if (hostPos == null) return;
		this.gameMode.startDestroyBlock(hostPos, hit.getDirection());
		if (inputEvent.shouldSwingHand()) this.player.swing(InteractionHand.MAIN_HAND);
		cir.setReturnValue(false);
	}
}
