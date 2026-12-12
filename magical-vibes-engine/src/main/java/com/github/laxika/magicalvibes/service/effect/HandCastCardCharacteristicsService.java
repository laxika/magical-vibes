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
        return effectiveCard(gameData, playerId, card, gameQueryService, false);
    }

    /**
     * As {@link #effectiveCard}, but when a static effect grants the card an Adventure the granted one
     * replaces the card's printed Adventure. A card with a printed Adventure that is also granted one
     * has two; this selects the granted one for a caster who cannot or does not want to cast the
     * printed one.
     */
    public static Card effectiveCardWithGrantedAdventure(GameData gameData, UUID playerId, Card card,
                                                         GameQueryService gameQueryService) {
        return effectiveCard(gameData, playerId, card, gameQueryService, true);
    }

    private static Card effectiveCard(GameData gameData, UUID playerId, Card card,
                                      GameQueryService gameQueryService, boolean preferGrantedAdventure) {
        if (card == null || !card.hasType(CardType.CREATURE)) {
            return card;
        }

        Card namedCopyFace = null;
        boolean grantsAdventure = false;
        for (Permanent source : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
            boolean hasNamedCopyEffect = gameQueryService.hasActiveStaticEffect(
                    gameData, source, CastCreatureCardsAsNamedCardEffect.class);
            boolean hasAdventureEffect = gameQueryService.hasActiveStaticEffect(
                    gameData, source, GrantAdventureToCreatureCardsInHandEffect.class);
            for (var effect : source.getCard().getStaticEffects()) {
                if (hasNamedCopyEffect && effect instanceof CastCreatureCardsAsNamedCardEffect castAs
                        && namedCopyFace == null) {
                    namedCopyFace = castAs.card();
                }
                if (hasAdventureEffect && effect instanceof GrantAdventureToCreatureCardsInHandEffect) {
                    grantsAdventure = true;
                }
            }
        }

        Card effective = namedCopyFace == null ? card : card.createRuntimeCopyWithFace(namedCopyFace);
        if (grantsAdventure && (preferGrantedAdventure
                || effective.getCastingOption(AdventureCast.class).isEmpty())) {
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
