package com.itz0cat.schempilot.mixin;

import com.itz0cat.schempilot.SchemPilotClient;
import com.itz0cat.schempilot.pathing.InputOverride;
import net.minecraft.client.input.Input;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.Vec2f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin extends Input {
    @Inject(method = "tick", at = @At("TAIL"))
    private void schempilot$applyMovement(CallbackInfo ci) {
        SchemPilotClient client = SchemPilotClient.getInstance();
        if (client == null) {
            return;
        }
        InputOverride input = client.getInputOverride();
        if (!input.isActive()) {
            return;
        }

        PlayerInput cur = this.playerInput;
        boolean fwd = cur.forward() || input.isForward();
        boolean back = cur.backward() || input.isBackward();
        boolean left = cur.left() || input.isLeft();
        boolean right = cur.right() || input.isRight();
        boolean jump = cur.jump() || input.isJump();
        boolean sneak = cur.sneak() || input.isSneak();
        boolean sprint = cur.sprint() || input.isSprint();

        this.playerInput = new PlayerInput(fwd, back, left, right, jump, sneak, sprint);
        float y = (fwd ? 1.0f : 0.0f) - (back ? 1.0f : 0.0f);
        float x = (left ? 1.0f : 0.0f) - (right ? 1.0f : 0.0f);
        this.movementVector = new Vec2f(x, y);
    }
}
