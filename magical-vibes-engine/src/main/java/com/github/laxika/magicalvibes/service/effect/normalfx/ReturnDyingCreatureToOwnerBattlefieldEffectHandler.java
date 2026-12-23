package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnDyingCreatureToOwnerBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ReturnDyingCreatureToOwnerBattlefieldEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PermanentRemovalService permanentRemovalService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final GameLogService gameLogService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnDyingCreatureToOwnerBattlefieldEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var returnEffect = (ReturnDyingCreatureToOwnerBattlefieldEffect) effect;
        // Every card a melded or merged creature became (CR 713.8c, 731.3c).
        for (UUID dyingCardId : entry.triggeringCardIdsInGraveyardStay(gameData)) {
            returnCard(gameData, entry, returnEffect, dyingCardId);
        }
    }

    private void returnCard(GameData gameData, StackEntry entry,
                            ReturnDyingCreatureToOwnerBattlefieldEffect returnEffect, UUID dyingCardId) {
        Card cardToReturn = gameQueryService.findCardInGraveyardById(gameData, dyingCardId);
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, dyingCardId);
        if (cardToReturn == null || ownerId == null) {
            return;
        }
        if (gameQueryService.cantEnterFaceUp(cardToReturn)
                || gameQueryService.isCardBlockedFromEnteringFromZone(gameData, cardToReturn, Zone.GRAVEYARD)) {
            return;
        }

        Set<CardType> enterTappedTypes = battlefieldEntryService.snapshotEnterTappedTypes(gameData);
        UUID battlefieldControllerId = returnEffect.returnUnderController() ? entry.getControllerId() : ownerId;
        boolean aura = cardToReturn.isAura();
        if (!aura) {
            permanentRemovalService.removeCardFromGraveyardById(gameData, dyingCardId);
        }

        Permanent permanent = new Permanent(cardToReturn);
        graveyardReturnSupport.applyPermanentGrants(gameData, battlefieldControllerId, permanent, null,
                returnEffect.subtypeOverride().isEmpty() ? returnEffect.grantSubtype() : null);
        Set<Keyword> gainedKeywords = GainableAbilities.keywordsAsEntering(gameQueryService, gameData, permanent,
                battlefieldControllerId, returnEffect.grantKeywords());
        if (!gainedKeywords.isEmpty()) {
            gameData.addEffectOnPermanent(entry, new GrantKeywordEffect(gainedKeywords, Subjects.target()),
                    permanent.getId(), Duration.PERMANENT);
        }
        if (returnEffect.enterWithCounter() != null && returnEffect.enterWithCounterCount() > 0) {
            permanent.enterWithCounters(returnEffect.enterWithCounter(), returnEffect.enterWithCounterCount());
        }
        if (returnEffect.enterTapped()) {
            permanent.tap();
        }
        permanent.setEnteredFromGraveyardOwnerId(ownerId);
        permanent.setPutOntoBattlefieldBy(entry.getControllerId());
        if (aura) {
            // An Aura card (one that died animated) enters attached to what its controller chooses, or stays in the
            // graveyard with nothing to enchant (CR 303.4f, 303.4g).
            addSubtypeOverride(gameData, entry, returnEffect, cardToReturn, permanent);
            battlefieldEntryBatchSupport.begin(gameData, List.of(new BattlefieldEntryCard(battlefieldControllerId,
                    ownerId, cardToReturn, Zone.GRAVEYARD, null, null, permanent, List.of(), permanent.isTapped(),
                    PutCardsOntoBattlefieldEffect.EnteringAs.NOTHING_ELSE, null, null)
                    .putBy(entry.getControllerId())));
            return;
        }
        battlefieldEntryService.putPermanentOntoBattlefield(
                gameData, battlefieldControllerId, permanent, enterTappedTypes);

        addSubtypeOverride(gameData, entry, returnEffect, cardToReturn, permanent);

        if (!ownerId.equals(battlefieldControllerId)) {
            graveyardReturnSupport.trackStolenCreature(
                    gameData, permanent.getId(), battlefieldControllerId, ownerId);
        }

        String controlText = returnEffect.returnUnderController()
                ? " under " + gameData.playerIdToName.get(battlefieldControllerId) + "'s control."
                : " to the battlefield under its owner's control.";
        gameLogService.append(gameData, GameLog.textCardText(
                gameData.playerIdToName.get(battlefieldControllerId) + " returns ", cardToReturn, controlText));
        graveyardReturnSupport.handleCreatureEtbAndLegendRule(
                gameData, battlefieldControllerId, permanent, cardToReturn);
    }

    private void addSubtypeOverride(GameData gameData, StackEntry entry,
                                    ReturnDyingCreatureToOwnerBattlefieldEffect returnEffect, Card cardToReturn,
                                    Permanent permanent) {
        boolean overriding = true;
        for (var subtype : returnEffect.subtypeOverride()) {
            gameData.addFloatingEffect(new FloatingContinuousEffect(
                    UUID.randomUUID(), cardToReturn.getName(), null, entry.getControllerId(),
                    new GrantSubtypeEffect(subtype, Subjects.target(), overriding),
                    permanent.getId(), null, null, Duration.PERMANENT, 0));
            overriding = false;
        }
    }
}
