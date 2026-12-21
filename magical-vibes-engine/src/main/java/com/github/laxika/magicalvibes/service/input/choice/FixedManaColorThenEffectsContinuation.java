package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingManaActivation;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TapTriggers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A triggered mana ability's player picks the type of mana it adds from its fixed colours; the mana is added, the
 * parked mana activation completes, and the ability's steps after the mana resolve at once (CR 605.4a).
 */
@Component
@RequiredArgsConstructor
public class FixedManaColorThenEffectsContinuation
        implements ListChoiceContinuation<ChoiceContext.FixedManaColorThenEffectsChoice> {

    private final TapTriggers tapTriggers;

    @Override
    public Set<Class<? extends ChoiceContext.FixedManaColorThenEffectsChoice>> contextTypes() {
        return Set.of(ChoiceContext.FixedManaColorThenEffectsChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.FixedManaColorThenEffectsChoice ctx,
                         ListAnswer answer) {
        if (!ctx.colors().contains(ManaColor.valueOf(answer.key()))) {
            throw new IllegalArgumentException("Invalid mana color choice: " + answer.key());
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.FixedManaColorThenEffectsChoice ctx,
                          ListAnswer answer) {
        ManaColor chosen = ManaColor.valueOf(answer.key());
        ManaColor effective = ManaProductionSupport.effectiveColor(gameData, ctx.recipientPlayerId(), chosen);
        gameData.playerManaPools.get(ctx.recipientPlayerId()).add(effective, ctx.amount());
        PendingManaActivation parkedActivation = gameData.pendingRevertableManaActivation;
        gameData.pendingRevertableManaActivation = null;
        if (parkedActivation != null
                && parkedActivation.playerId().equals(ctx.recipientPlayerId())) {
            AbilityActivationService.completeParkedManaActivation(gameData, parkedActivation);
        }
        // The steps after the mana's type are the rest of a triggered mana ability, resolved at once (CR 605.4a).
        tapTriggers.resolveAtOnce(gameData, ctx.followUp());
        return Epilogue.MAY_THEN_AUTO_PASS;
    }
}
