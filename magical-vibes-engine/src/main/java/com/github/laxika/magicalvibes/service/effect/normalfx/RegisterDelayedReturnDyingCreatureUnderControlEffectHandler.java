package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedReturnDyingCreatureUnderControlEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterSourceControlLossSacrificeTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnDelayedGraveyardCardUnderControlEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;

/**
 * Resolves the "put that card onto the battlefield under your control at the beginning of the next
 * end step" death triggers (Seraph, Grave Betrayal, Lifeline): schedules the dying creature's card to return
 * under the ability controller, carrying the effect's counter and color/subtype grant riders.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterDelayedReturnDyingCreatureUnderControlEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RegisterDelayedReturnDyingCreatureUnderControlEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (RegisterDelayedReturnDyingCreatureUnderControlEffect) effect;
        var dyingCardId = entry.getTriggeringCardId();
        if (dyingCardId == null && e.targetOpponent()) {
            dyingCardId = entry.getCard().getId();
        }
        UUID returnControllerId = e.targetOpponent() ? entry.getTargetId() : entry.getControllerId();
        // An emblem has no source permanent unless the delayed action must watch its control loss.
        if (dyingCardId == null
                || returnControllerId == null
                || (e.targetOpponent() && !gameData.playerIds.contains(returnControllerId))
                || (e.sacrificeOnSourceControlLoss() && entry.getSourcePermanentId() == null)) {
            return;
        }
        UUID sourcePermanentId = entry.getSourcePermanentId();
        // The card must still be the graveyard object the trigger event happened to (CR 400.7).
        long graveyardEntryVersion = entry.getTriggeringCardGraveyardEntryVersion() >= 0
                ? entry.getTriggeringCardGraveyardEntryVersion()
                : gameData.graveyardEntryVersion(dyingCardId);
        if (e.returnUnderOwnersControl()) {
            var returnEffect = com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect.builder()
                    .destination(com.github.laxika.magicalvibes.model.GraveyardChoiceDestination.BATTLEFIELD)
                    .source(com.github.laxika.magicalvibes.model.GraveyardSearchScope.ALL_GRAVEYARDS)
                    .filter(new com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate(
                            java.util.Set.of(dyingCardId), java.util.Map.of(dyingCardId, graveyardEntryVersion)))
                    .returnAll(true).underOwnersControl(true)
                    .enterWithCounter(e.counterType()).enterWithCounterCount(e.counterAmount())
                    .grantColor(e.grantColor()).grantSubtype(e.grantSubtype()).build();
            gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(Triggers.endStep(
                    ActivePlayer.ANY), entry.getControllerId(), entry.getCard(), entry.getSourcePermanentId(), null,
                    returnEffect));
            return;
        }
        var returnEffect = new ReturnDelayedGraveyardCardUnderControlEffect(returnControllerId,
                e.counterType(), e.counterAmount(), e.grantColor(), e.grantSubtype());
        Card dyingCard = gameQueryService.findCardInGraveyardById(gameData, dyingCardId);
        CardEffect delayedEffect = e.optionalReturn()
                ? new MayEffect(returnEffect, "Return " + (dyingCard != null ? dyingCard.getName() : "that card")
                        + " to the battlefield?")
                : returnEffect;
        TriggerOptions options = e.requireSourceOnBattlefield()
                ? TriggerOptions.DEFAULT.withInterveningIf(new SourceIsOnBattlefield()) : TriggerOptions.DEFAULT;
        // Seraph's "Sacrifice the creature when you lose control of this creature" links what the return placed, after
        // any host choice its Aura card needs.
        CardEffect[] delayedEffects = e.sacrificeOnSourceControlLoss()
                ? new CardEffect[]{delayedEffect,
                        new RegisterSourceControlLossSacrificeTriggerEffect(Subjects.returnedThisResolution())}
                : new CardEffect[]{delayedEffect};
        gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(
                entry.getControllerId(), entry.getCard(),
                new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY), options, delayedEffects),
                sourcePermanentId, null, null, DelayedReferents.graveyardCard(dyingCardId, graveyardEntryVersion)));
        log.info("Game {} - {} schedules a dying creature to return under control at the next end step",
                gameData.id, entry.getCard().getName());
    }
}
