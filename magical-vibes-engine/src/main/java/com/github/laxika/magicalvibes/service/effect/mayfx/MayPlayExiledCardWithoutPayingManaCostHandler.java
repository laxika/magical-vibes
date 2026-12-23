package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CastOfferRounds;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Play an exiled card without paying its mana cost — Guile's counter replacement, Spell Queller's
 * leaves-the-battlefield trigger. Declining leaves the card exiled. The sole offer of a cast-from-among effect
 * ({@link MayPlayExiledCardWithoutPayingManaCostEffect#soleOffer}, rebound) is cast through the free-cast queue, as
 * choosing that card from among the offered ones would cast it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MayPlayExiledCardWithoutPayingManaCostHandler implements MayEffectHandlerBean {

    private final ExileFreeCastSupport exileFreeCastSupport;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;
    private final GameQueryService gameQueryService;
    private final PermanentRemovalService permanentRemovalService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayPlayExiledCardWithoutPayingManaCostEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        MayPlayExiledCardWithoutPayingManaCostEffect soleOffer = soleOffer(ability);
        if (soleOffer != null) {
            castSoleOffer(gameData, player, accepted, ability, soleOffer);
            return;
        }
        if (accepted && ability.targetCardId() != null) {
            if (grantsHaste(ability)) {
                var exiled = gameData.findExiledCard(ability.targetCardId());
                if (exiled != null
                        && gameQueryService.cardHasType(exiled.card(), com.github.laxika.magicalvibes.model.CardType.CREATURE, gameData)) {
                    gameData.spellsGrantedHasteOnEntry.add(ability.targetCardId());
                }
            }
            proposeRound(gameData, ability);
            boolean grantHaste = ability.effects().stream()
                    .filter(MayPlayExiledCardWithoutPayingManaCostEffect.class::isInstance)
                    .map(MayPlayExiledCardWithoutPayingManaCostEffect.class::cast)
                    .anyMatch(MayPlayExiledCardWithoutPayingManaCostEffect::grantHaste);
            Integer maxManaValue = ability.effects().stream()
                    .filter(MayPlayExiledCardWithoutPayingManaCostEffect.class::isInstance)
                    .map(MayPlayExiledCardWithoutPayingManaCostEffect.class::cast)
                    .map(MayPlayExiledCardWithoutPayingManaCostEffect::maxManaValue)
                    .filter(java.util.Objects::nonNull)
                    .findFirst().orElse(null);
            int baseGenericCost = ability.effects().stream()
                    .filter(MayPlayExiledCardWithoutPayingManaCostEffect.class::isInstance)
                    .map(MayPlayExiledCardWithoutPayingManaCostEffect.class::cast)
                    .mapToInt(MayPlayExiledCardWithoutPayingManaCostEffect::baseGenericCost)
                    .max().orElse(0);
            com.github.laxika.magicalvibes.model.filter.CardPredicate spellFilter = ability.effects().stream()
                    .filter(MayPlayExiledCardWithoutPayingManaCostEffect.class::isInstance)
                    .map(MayPlayExiledCardWithoutPayingManaCostEffect.class::cast)
                    .map(MayPlayExiledCardWithoutPayingManaCostEffect::spellFilter)
                    .filter(java.util.Objects::nonNull)
                    .findFirst().orElse(null);
            if (spellFilter != null) {
                // "Cast an artifact spell": only a face the filter admits is cast (CR 601.3e).
                exileFreeCastSupport.castAsAdmittedSpell(gameData, player, ability.targetCardId(), maxManaValue,
                        spellFilter, grantHaste, baseGenericCost);
            } else if (maxManaValue != null || baseGenericCost > 0) {
                // "By paying {N} rather than paying its mana cost" (CR 118.9): a card that isn't cast stays exiled.
                exileFreeCastSupport.castWithManaValueLimit(
                        gameData, player, ability.targetCardId(), maxManaValue, false, baseGenericCost);
            } else {
                exileFreeCastSupport.castFromExileWithoutPaying(
                        gameData, player, ability.targetCardId(), grantHaste);
            }
            if (returnsSourceToHand(ability) && gameData.findExiledCard(ability.targetCardId()) == null) {
                returnSourceToHand(gameData, ability);
            }
        } else {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " declines to play " , ability.sourceCard(), "."));
            log.info("Game {} - {} declines to play exiled {}", gameData.id,
                    player.getUsername(), ability.sourceCard().getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }

    private static MayPlayExiledCardWithoutPayingManaCostEffect soleOffer(PendingMayAbility ability) {
        return ability.effects().stream()
                .filter(effect -> effect instanceof MayPlayExiledCardWithoutPayingManaCostEffect e && e.soleOffer())
                .map(MayPlayExiledCardWithoutPayingManaCostEffect.class::cast)
                .findFirst().orElse(null);
    }

    /**
     * The one card a cast-from-among effect allowing one spell offered: accepted, it is cast during the resolution if
     * it may be (CR 608.2g, 601.3), each face within the offer's mana value limit; declined, no spell is cast and the
     * card stays where it is.
     */
    private void castSoleOffer(GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
                               MayPlayExiledCardWithoutPayingManaCostEffect offer) {
        gameData.pendingFreeCastSpellManaValueCap = offer.maxManaValue();
        exileFreeCastQueueSupport.castChosenSpellsWithoutPaying(gameData, player,
                accepted && ability.targetCardId() != null ? List.of(ability.targetCardId()) : List.of());
    }

    /**
     * An offer of a cast-from-among-them round split between exile and a graveyard or hand: once this spell is cast,
     * the round's other offers, the graveyard and hand ones included, are withdrawn and the next round is made part of
     * the resolution (CR 608.2g); a cast that turns out illegal leaves the round as it was (CR 601.2).
     */
    private void proposeRound(GameData gameData, PendingMayAbility ability) {
        MayPlayExiledCardWithoutPayingManaCostEffect offer = ability.effects().stream()
                .filter(MayPlayExiledCardWithoutPayingManaCostEffect.class::isInstance)
                .map(MayPlayExiledCardWithoutPayingManaCostEffect.class::cast)
                .filter(effect -> effect.choiceGroupId() != null)
                .findFirst().orElse(null);
        // "Cast a spell from among those cards" — one offer per exiled card was queued, so the siblings are withdrawn
        // once this spell is cast; only a single spell may be cast (Shell of the Last Kappa).
        CastOfferRounds.propose(gameData, ability.targetCardId(),
                offer == null ? null : offer.choiceGroupId(), offer == null ? null : offer.nextOffers(),
                isExclusive(ability) ? pending -> pending != ability && isExclusive(pending) : null);
    }

    /** "If you do, return this permanent to its owner's hand" — the spell has left exile to be cast. */
    private void returnSourceToHand(GameData gameData, PendingMayAbility ability) {
        Permanent source = ability.sourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, ability.sourcePermanentId());
        if (source != null && permanentRemovalService.removePermanentToHand(gameData, source)) {
            gameLogService.append(gameData, GameLog.cardThen(source.getCard(), " is returned to its owner's hand."));
        }
    }

    private boolean returnsSourceToHand(PendingMayAbility ability) {
        return ability.effects().stream()
                .anyMatch(effect -> effect instanceof MayPlayExiledCardWithoutPayingManaCostEffect e
                        && e.returnSourceToHand());
    }

    private boolean isExclusive(PendingMayAbility ability) {
        return ability.effects().stream()
                .anyMatch(effect -> effect instanceof MayPlayExiledCardWithoutPayingManaCostEffect e && e.exclusive());
    }

    private boolean grantsHaste(PendingMayAbility ability) {
        return ability.effects().stream()
                .anyMatch(effect -> effect instanceof MayPlayExiledCardWithoutPayingManaCostEffect e && e.grantHaste());
    }
}
