package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnEnchantedCreatureAndReattachAuraOnDeathEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnEnchantedCreatureAndReattachAuraOnDeathEffectHandler implements NormalEffectHandlerBean {

    private final PermanentRemovalService permanentRemovalService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GraveyardReturnSupport graveyardReturnSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnEnchantedCreatureAndReattachAuraOnDeathEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // "That card": the cards the enchanted permanent put into the graveyard (every card of a melded or merged
        // permanent, CR 713.8c, 731.3c). A card that left the graveyard and came back is a new object (CR 400.7); an
        // instant or sorcery card that was a face-down creature remains there (CR 400.4a).
        List<Card> creatureCards = entry.getTriggeringCards().isEmpty() ? List.of()
                : entry.triggeringCardIdsInGraveyardStay(gameData).stream()
                .map(cardId -> gameQueryService.findCardInGraveyardById(gameData, cardId))
                .filter(card -> card != null && !gameQueryService.cantEnterFaceUp(card)).toList();
        if (creatureCards.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.cardThen(entry.getCard(), "'s ability fizzles (creature not in graveyard)."));
            return;
        }

        // The Aura returns attached to the first of them that returned.
        Permanent returnedCreature = null;
        for (Card creatureCard : creatureCards) {
            UUID creatureOwnerId = gameQueryService.findGraveyardOwnerById(gameData, creatureCard.getId());
            permanentRemovalService.removeCardFromGraveyardById(gameData, creatureCard.getId());
            Permanent returned = graveyardReturnSupport.putCardOntoBattlefield(
                    gameData, creatureOwnerId, creatureCard, null, null, false, false, null);
            if (returnedCreature == null) {
                returnedCreature = returned;
            }
        }
        if (returnedCreature == null) {
            return;
        }

        UUID auraCardId = entry.getSourceObjectCardId();
        long auraStay = entry.sourceCardGraveyardEntryVersion();
        if (gameQueryService.findCardInGraveyardById(gameData, auraCardId) != null
                && (auraStay < 0 || auraStay == gameData.graveyardEntryVersion(auraCardId))) {
            gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(
                    entry.getControllerId(), entry.getCard(),
                    new TriggeredAbility(Triggers.endStep(ActivePlayer.ANY),
                            new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards())
                                    .underControlOf(Subjects.you())
                                    .attachedTo(Subjects.named(returnedCreature.getId()))),
                    entry.getSourcePermanentId(), null, null,
                    DelayedReferents.graveyardCard(auraCardId, gameData.graveyardEntryVersion(auraCardId))));
        }
    }
}
