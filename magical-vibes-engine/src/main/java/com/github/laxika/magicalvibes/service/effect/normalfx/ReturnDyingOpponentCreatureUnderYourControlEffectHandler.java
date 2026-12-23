package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnDyingOpponentCreatureUnderYourControlEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link ReturnDyingOpponentCreatureUnderYourControlEffect}: takes the dying creature
 * card from the graveyard it is in (including the controller's own graveyard when the card is
 * their own) and puts it onto the battlefield under the ability controller's control, optionally
 * granting a subtype, and tracks it as a stolen creature; an Aura card goes through the entry batch, which asks what
 * it enchants. Does nothing if it left that graveyard stay (CR 400.7) or
 * can't enter (CR 101.2, 400.4a).
 */
@Component
@RequiredArgsConstructor
public class ReturnDyingOpponentCreatureUnderYourControlEffectHandler implements NormalEffectHandlerBean {

    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final GraveyardReturnSupport graveyardReturnSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnDyingOpponentCreatureUnderYourControlEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ReturnDyingOpponentCreatureUnderYourControlEffect) effect;
        // Every card a melded or merged creature became (CR 713.8c, 731.3c), else the one card, which may have left.
        List<UUID> cardIds = entry.triggeringCardIdsInGraveyardStay(gameData);
        if (cardIds.isEmpty()) {
            doesNothing(gameData, entry);
        }
        cardIds.forEach(cardId -> returnCard(gameData, entry, e, cardId));
    }

    private void doesNothing(GameData gameData, StackEntry entry) {
        gameLogService.append(gameData, GameLog.text(entry.getDescription() + " does nothing (the card can't return)."));
    }

    private void returnCard(GameData gameData, StackEntry entry, ReturnDyingOpponentCreatureUnderYourControlEffect e,
                            UUID cardId) {
        UUID controllerId = entry.getControllerId();

        // "That card" is the entry's triggering card. Feed it to the shared steal-from-graveyard helper as the
        // entry's target as the effect resolves (as a target chosen with the trigger it would be validated against
        // on-battlefield permanents and fizzle).
        Card card = gameQueryService.findCardInGraveyardById(gameData, cardId);
        if (card == null || graveyardReturnSupport.isCardBlockedFromEnteringFromZone(gameData, card, Zone.GRAVEYARD)) {
            doesNothing(gameData, entry);
            return;
        }
        if (card.isAura()) {
            // An Aura card (one that died animated) enters attached to what its new controller chooses, or stays in
            // the graveyard with nothing to enchant (CR 303.4f, 303.4g).
            battlefieldEntryBatchSupport.begin(gameData, List.of(new BattlefieldEntryCard(controllerId,
                    gameQueryService.findGraveyardOwnerById(gameData, card.getId()), card, Zone.GRAVEYARD,
                    null, null, null, List.of(), false, PutCardsOntoBattlefieldEffect.EnteringAs.NOTHING_ELSE,
                    null, null)));
            return;
        }
        entry.setTargetId(card.getId());
        GraveyardReturnSupport.StolenCreatureResult result =
                graveyardReturnSupport.stealFromGraveyard(gameData, entry, controllerId, false);
        if (result == null) return;

        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, result.permanent(), enterTappedTypes);

        if (e.grantSubtype() != null && gameQueryService.isCreature(gameData, result.permanent())) {
            graveyardReturnSupport.applyPermanentGrants(gameData, controllerId, result.permanent(), null, e.grantSubtype());
        }

        graveyardReturnSupport.trackStolenCreature(gameData, result.permanent().getId(), controllerId, result.originalOwnerId());

        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.textCardText(playerName + " returns ", result.card(), " to the battlefield under their control."));

        graveyardReturnSupport.handleCreatureEtbAndLegendRule(gameData, controllerId, result.permanent(), result.card());
    }
}
