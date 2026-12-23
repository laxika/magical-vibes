package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.AddRestrictedManaWhenLandTappedForManaEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Applies the land's controller's answer to Snowfall's "may add an additional {U}" (asked by
 * {@code AddRestrictedManaWhenLandTappedForManaEffectHandler} as the triggered mana ability resolved, CR 605.4a):
 * accepted, the question's choosing player adds its event value of mana of the effect's color under the effect's
 * restriction; declined, nothing is added. The input-completion epilogue then returns to a prompt the question was
 * asked ahead of (the cost payment the land was tapped for) before anything else continues.
 */
@Component
@RequiredArgsConstructor
public class AddRestrictedManaWhenLandTappedForManaMayHandler implements MayEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;
    private final GameQueryService gameQueryService;
    private final ManaAbilityManaSupport manaAbilityManaSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AddRestrictedManaWhenLandTappedForManaEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        var mana = (AddRestrictedManaWhenLandTappedForManaEffect) ability.effects().getFirst();
        ManaPool pool = gameData.playerManaPools.get(ability.choicePlayerId());
        int amount = ability.eventValue();
        if (!accepted || pool == null) {
            gameLogService.append(gameData, GameLog.playerDeclinesAbility(player.getUsername(), ability.sourceCard()));
        } else {
            // The mana's source is the triggered ability's source (CR 106.3), not the land tapped.
            Permanent source = ability.sourcePermanentId() != null
                    ? gameQueryService.findPermanentById(gameData, ability.sourcePermanentId()) : null;
            ManaColor color = ManaProductionSupport.effectiveColor(gameData, ability.controllerId(), mana.color());
            mana.restriction().applyTo(pool, color, amount, manaAbilityManaSupport.provenanceOf(gameData,
                    source != null ? source : ability.sourcePermanentSnapshot()));
            gameLogService.append(gameData, GameLog.cardThen(ability.sourceCard(),
                    " — " + gameData.playerIdToName.get(ability.choicePlayerId())
                            + " adds " + amount + " additional " + color.name().toLowerCase()
                            + " mana (" + mana.restriction().description() + ")."));
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
