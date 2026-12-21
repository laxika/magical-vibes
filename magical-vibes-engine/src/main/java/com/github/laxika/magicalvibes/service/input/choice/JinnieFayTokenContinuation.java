package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.JinnieFayTokenReplacementEffect;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.TokenCreationReplacementSupport;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Jinnie Fay's choice as her replacement applies to a token creation event: Cats, Dogs or the original tokens. The
 * event goes on through the replacement order with the chosen tokens (CR 616.1); once every replacement is ordered it
 * happens and ends as {@link ReplacementEffectOrderContinuation#finishEvent} says, while another replacement still to
 * order asks for it ({@link Epilogue#PUBLISH_STATE}).
 */
@Component
@RequiredArgsConstructor
public class JinnieFayTokenContinuation implements ListChoiceContinuation<ChoiceContext.JinnieFayTokenChoice> {

    private final GameLogService gameLogService;
    private final ReplacementOrderService replacementOrderService;
    private final ReplacementEffectOrderContinuation replacementEffectOrderContinuation;

    @Override
    public Set<Class<? extends ChoiceContext.JinnieFayTokenChoice>> contextTypes() {
        return Set.of(ChoiceContext.JinnieFayTokenChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.JinnieFayTokenChoice ctx,
                          ListAnswer answer) {
        String choice = answer.key();
        gameLogService.append(gameData, GameLog.textCardText(
                player.getUsername() + " chooses " + choice + " for ", ctx.sourceCard(), "."));
        // One choice covers the whole creation event as it stands, so the Cats or Dogs also replace the event's
        // simultaneous tokens (Bestial Menace) and the tokens additions put in it before Jinnie Fay applied.
        TokenCreationEvent event = JinnieFayTokenReplacementEffect.ORIGINAL_OPTION.equals(choice)
                ? ctx.event()
                : TokenCreationReplacementSupport.jinnieFayEvent(ctx.event(),
                        JinnieFayTokenReplacementEffect.CAT_OPTION.equals(choice));
        if (replacementOrderService.run(gameData, event)
                instanceof ReplacementOrderService.Outcome.Completed<TokenCreationEvent> completed) {
            return replacementEffectOrderContinuation.finishEvent(gameData, player, completed.event());
        }
        return Epilogue.PUBLISH_STATE;
    }
}
