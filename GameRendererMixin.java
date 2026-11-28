package pl.visualsy.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.visualsy.Zoom;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void visualsy$zoom(Camera camera, float tickDelta, boolean changingFov,
                               CallbackInfoReturnable<Double> cir) {
        if (!changingFov) return; // reka (changingFov=false) zostaje bez zmian
        double m = Zoom.factor();
        if (m != 1.0) cir.setReturnValue(Math.max(1.0, cir.getReturnValueD() * m));
    }
}
