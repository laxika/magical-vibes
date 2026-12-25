package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.AnyColorManaChoiceSupport;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves {@link AwardAnyColorManaEffect} on the stack (Manamorphose), mirroring the mana-ability
 * path in {@code ActivatedAbilityExecutionService}. The chosen-subtype restrictions read their type
 * off a source permanent, so they add nothing here.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AwardAnyColorManaEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ManaAbilityManaSupport manaAbilityManaSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AwardAnyColorManaEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (AwardAnyColorManaEffect) effect;
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }

        int amount = amountEvaluationService.evaluate(gameData, e.amount(),
                AmountContext.forStackEntry(entry, source));
        if (e.markSourceAsHavingAddedManaThisTurn() && amount > 0 && entry.getSourcePermanentId() != null) {
            gameData.turnRecords.permanentsThatAddedManaWithAbility.add(entry.getSourcePermanentId());
        }
        UUID colorChoicePlayerId = e.manaColorChosenByRecipient() && e.manaRecipientIsTargetPlayer()
                && entry.getTargetId() != null ? entry.getTargetId() : entry.getControllerId();
        boolean prompted = AnyColorManaChoiceSupport.beginColorChoice(interactionHandlerRegistry, gameQueryService, gameData,
                colorChoicePlayerId, e, amount, manaAbilityManaSupport.provenanceOf(gameData, source),
                source == null ? ScopedChoices.NONE : source.choicesFor(entry.getGainLink()),
                source == null ? null : source.getCard(), source == null ? null : source.getId(),
                e.manaRecipientIsTargetPlayer() ? entry.getTargetId() : null,
                source == null ? null : gameQueryService.getEffectiveColors(gameData, source));
        if (prompted) {
            String playerName = gameData.playerIdToName.get(colorChoicePlayerId);
            log.info("Game {} - Awaiting {} to choose a mana color ({})", gameData.id, playerName, e.restriction());
        }
    }
}
