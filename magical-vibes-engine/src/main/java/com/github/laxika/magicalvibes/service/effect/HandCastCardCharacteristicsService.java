package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CastCreatureCardsAsNamedCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAdventureToCreatureCardsInHandEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.List;
import java.util.UUID;

/** Resolves static effects that change the characteristics used to cast a card from hand. */
public final class HandCastCardCharacteristicsService {

    private HandCastCardCharacteristicsService() {
    }

    public static Card effectiveCard(GameData gameData, UUID playerId, Card card,
                                     GameQueryService gameQueryService) {
        return effectiveCard(gameData, playerId, card, gameQueryService, false, true);
    }

    /** As {@link #effectiveCard}, declining to cast it as though it were the card a static effect names. */
    public static Card effectiveCardAsItself(GameData gameData, UUID playerId, Card card,
                                             GameQueryService gameQueryService) {
        return effectiveCard(gameData, playerId, card, gameQueryService, false, false);
    }

    /**
     * {@link #effectiveCard} when {@code playerId} may cast {@code card} from their hand as though it were a card with
     * another name (The Colossal Dreadmaw), {@code null} otherwise. That is optional, so its caster chooses between
     * those characteristics and the card's own, which are the spell's from the moment it is put on the stack
     * (CR 601.2a).
     */
    public static Card effectiveCardAsNamedCard(GameData gameData, UUID playerId, Card card,
                                                GameQueryService gameQueryService) {
        if (card == null || !gameQueryService.cardHasType(card, CardType.CREATURE, gameData)) {
            return null;
        }
        Card named = namedCopyFace(gameData, playerId, gameQueryService);
        return named == null || named.getName().equals(card.getName()) ? null
                : effectiveCard(gameData, playerId, card, gameQueryService);
    }

    /**
     * As {@link #effectiveCard}, cast as the Adventure a static effect grants it (Starting Town NPC) in place of any
     * printed one, or {@code null} when no Adventure is granted to it. A card with a printed Adventure that is also
     * granted one has two, and its caster announces which one they cast (CR 716.3, 601.2b).
     */
    public static Card effectiveCardWithGrantedAdventure(GameData gameData, UUID playerId, Card card,
                                                         GameQueryService gameQueryService) {
        if (card == null || !gameQueryService.cardHasType(card, CardType.CREATURE, gameData)
                || !grantsAdventure(gameData, playerId, gameQueryService)) {
            return null;
        }
        return effectiveCard(gameData, playerId, card, gameQueryService, true, true);
    }

    /**
     * {@link #effectiveCardWithGrantedAdventure} for a card whose {@link #effectiveCard} already has an Adventure of
     * its own, so the granted one is a second Adventure the caster may announce instead (CR 716.3); {@code null}
     * otherwise, a card whose only Adventure is the granted one included.
     */
    public static Card effectiveCardWithSecondGrantedAdventure(GameData gameData, UUID playerId, Card card,
                                                               GameQueryService gameQueryService) {
        Card granted = effectiveCardWithGrantedAdventure(gameData, playerId, card, gameQueryService);
        if (granted == null) {
            return null;
        }
        Card namedCopyFace = namedCopyFace(gameData, playerId, gameQueryService);
        Card castAs = namedCopyFace == null ? card : namedCopyFace;
        return castAs.hasInsetSpell() ? granted : null;
    }

    private static Card effectiveCard(GameData gameData, UUID playerId, Card card,
                                      GameQueryService gameQueryService, boolean preferGrantedAdventure,
                                      boolean asNamedCard) {
        if (card == null || !gameQueryService.cardHasType(card, CardType.CREATURE, gameData)) {
            return card;
        }

        Card namedCopyFace = asNamedCard ? namedCopyFace(gameData, playerId, gameQueryService) : null;
        boolean grantsAdventure = grantsAdventure(gameData, playerId, gameQueryService);

        Card effective = namedCopyFace == null ? card : card.createRuntimeCopyWithFace(namedCopyFace);
        if (grantsAdventure && (preferGrantedAdventure
                || !effective.hasInsetSpell())) {
            Card copy = effective.createRuntimeCopy();
            copy.setBackFaceCard(fetchHerbsFace());
            if (copy.getCastingOption(AdventureCast.class).isEmpty()) {
                copy.addCastingOption(new AdventureCast("{1}{G}"));
            }
            effective = copy;
        }
        if (effective != card) {
            effective.freeze();
        }
        return effective;
    }

    /** The card a {@link CastCreatureCardsAsNamedCardEffect} of {@code playerId}'s has creature cards cast as, if any. */
    private static Card namedCopyFace(GameData gameData, UUID playerId, GameQueryService gameQueryService) {
        for (Permanent source : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (!gameQueryService.hasActiveStaticEffect(gameData, source, CastCreatureCardsAsNamedCardEffect.class)) {
                continue;
            }
            for (var effect : source.getCard().getStaticEffects()) {
                if (effect instanceof CastCreatureCardsAsNamedCardEffect castAs) {
                    return castAs.card();
                }
            }
        }
        return null;
    }

    /** Whether a {@link GrantAdventureToCreatureCardsInHandEffect} of {@code playerId}'s is active. */
    private static boolean grantsAdventure(GameData gameData, UUID playerId, GameQueryService gameQueryService) {
        for (Permanent source : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            if (gameQueryService.hasActiveStaticEffect(gameData, source, GrantAdventureToCreatureCardsInHandEffect.class)
                    && source.getCard().getStaticEffects().stream()
                    .anyMatch(GrantAdventureToCreatureCardsInHandEffect.class::isInstance)) {
                return true;
            }
        }
        return false;
    }

    public static Card effectiveCardIfInHand(GameData gameData, UUID playerId, Card card,
                                             GameQueryService gameQueryService) {
        if (card == null || playerId == null
                || playerId.equals(gameData.commandCastPlayerId)
                || gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                .noneMatch(handCard -> handCard.getId().equals(card.getId()))) {
            return card;
        }
        return effectiveCard(gameData, playerId, card, gameQueryService);
    }

    private static Card fetchHerbsFace() {
        Card fetchHerbs = new Card();
        fetchHerbs.setName("Fetch Herbs");
        fetchHerbs.setType(CardType.SORCERY);
        fetchHerbs.setManaCost("{1}{G}");
        fetchHerbs.setColor(CardColor.GREEN);
        fetchHerbs.setColors(List.of(CardColor.GREEN));
        fetchHerbs.setColorIdentity(List.of(CardColor.GREEN));
        fetchHerbs.setCardText("You gain 2 life.");
        fetchHerbs.addSpellEffect(new GainLifeEffect(2));
        fetchHerbs.freeze();
        return fetchHerbs;
    }
}
