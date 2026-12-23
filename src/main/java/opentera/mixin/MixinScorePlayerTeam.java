package opentera.mixin;

import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Team;
import opentera.event.EventBus;
import opentera.event.player.FormatNameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ScorePlayerTeam.class)
public class MixinScorePlayerTeam {

    @Inject(method = "formatPlayerName", at = @At("RETURN"), cancellable = true)
    private static void onFormatName(Team team, String player, CallbackInfoReturnable<String> callback) {
        FormatNameEvent event = new FormatNameEvent(team, player, callback.getReturnValue());
        EventBus.CLIENT.post(event);
        if (event.getName() != callback.getReturnValue()) callback.setReturnValue(event.getName());
    }
}
