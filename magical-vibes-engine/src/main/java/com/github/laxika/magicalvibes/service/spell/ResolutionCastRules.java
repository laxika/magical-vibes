package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.AnyManaSpending;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardBeingCast;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A cast an effect makes while it resolves (CR 608.2g) of a card in a library, a hand or a graveyard, of one revealed
 * from a library and held outside every zone, or of a commander: the effect is its permission, it has no timing, and it
 * is made for the price the effect sets or for the card's own costs. The card leaves its zone as the cast begins.
 */
@Component
@RequiredArgsConstructor
class ResolutionCastRules implements CastSourceRules<CastSource, SourceCastUse> {

    private final GameQueryService gameQueryService;
    private final ManaSpendRules manaSpendRules;

    /**
     * How such a cast uses the effect: {@code card}, which leaves {@code ownerId}'s {@code zone} as the cast completes;
     * {@code priceManaCost} the mana it is cast for instead of its mana cost ({@link
     * CastSource.ResolutionCast#replacementManaCost}), {@code null} when it pays its mana cost.
     */
    private record Use(Card card, UUID ownerId, String priceManaCost) implements SourceCastUse {
        @Override
        public boolean freePlay() {
            return priceManaCost != null;
        }

        @Override
        public String replacementManaCost() {
            return priceManaCost;
        }
    }

    @Override
    public Card card(GameData gameData, UUID casterId, CastSource source) {
        CardBeingCast taken = gameData.cardBeingCast;
        return switch (source) {
            case CastSource.Revealed revealed -> revealed.card();
            case CastSource.Library library when taken != null && taken.is(Zone.LIBRARY, library.cardId()) ->
                    taken.card();
            case CastSource.Hand hand when taken != null && taken.is(Zone.HAND, hand.cardId()) -> taken.card();
            case CastSource.GraveyardResolution graveyard when taken != null
                    && taken.is(Zone.GRAVEYARD, graveyard.cardId()) -> taken.card();
            case CastSource.Library library -> cardIn(gameData.playerDecks, library.ownerId(), library.cardId());
            case CastSource.Hand hand -> cardIn(gameData.playerHands, hand.ownerId(), hand.cardId());
            case CastSource.GraveyardResolution graveyard ->
                    cardIn(gameData.playerGraveyards, graveyard.ownerId(), graveyard.cardId());
            default -> throw new IllegalArgumentException("Not a cast an effect makes from there: " + source);
        };
    }

    /** The card {@code cardId} among {@code playerId}'s {@code cards}, or {@code null} when it isn't there. */
    static Card cardIn(Map<UUID, List<Card>> cards, UUID playerId, UUID cardId) {
        return cards.getOrDefault(playerId, List.of()).stream()
                .filter(card -> card.getId().equals(cardId)).findFirst().orElse(null);
    }

    @Override
    public List<Card> takeOut(GameData gameData, UUID casterId, CastSource source) {
        Card card = card(gameData, casterId, source);
        if (card != null && !(source instanceof CastSource.Revealed)) {
            gameData.takeOutCardBeingCast(source.zone(), ownerId(source), card);
        }
        return CastSources.slotOf(card);
    }

    private static UUID ownerId(CastSource source) {
        return switch (source) {
            case CastSource.Library library -> library.ownerId();
            case CastSource.Hand hand -> hand.ownerId();
            case CastSource.GraveyardResolution graveyard -> graveyard.ownerId();
            case CastSource.Revealed revealed -> revealed.ownerId();
            default -> throw new IllegalArgumentException("Not a cast an effect makes from there: " + source);
        };
    }

    @Override
    public SourceCastUse check(SourceCastCheck cast, CastSource source) {
        return check(cast, source, card(cast.gameData(), cast.playerId(), source), ownerId(source));
    }

    /**
     * Checks that {@code cast} of {@code card}, {@code ownerId}'s, may be made while the effect that lets its caster
     * resolves: no restriction on its zone stops it, and one made for a price or for life has X 0 unless the price
     * includes X (CR 107.3b).
     */
    SourceCastUse check(SourceCastCheck cast, CastSource source, Card card, UUID ownerId) {
        GameData gameData = cast.gameData();
        Zone zone = source.zone();
        if (card == null) {
            throw new IllegalStateException("Card not found in the " + zone.name().toLowerCase());
        }
        SourceCastCheck half = cast.ofChosenHalf();
        if (!gameQueryService.canCastSpellFromZone(gameData, half.face(), zone, cast.playerId(), ownerId)) {
            throw new IllegalStateException("Card is not playable");
        }
        CastSource.ResolutionCast resolution = source.resolution();
        if (resolution.replacementManaCost() != null || resolution.paysLifeEqualToManaValue()) {
            half.requireNoX(resolution.replacementManaCost());
        }
        if (resolution.anyManaType()) {
            // "You may spend mana as though it were mana of any type to cast that spell" (CR 609.4b).
            manaSpendRules.allowForCast(gameData, cast.playerId(),
                    ManaSpendPermissions.of(AnyManaSpending.AS_THOUGH_ANY_COLOR));
        }
        cast.castLegality().run();
        return new Use(card, ownerId, resolution.replacementManaCost());
    }

    @Override
    public List<HandAlternativeCost> alternativeCosts(GameData gameData, UUID casterId, CastSource source, Card card,
                                                      int xValue) {
        List<HandAlternativeCost> costs = new ArrayList<>(
                gameQueryService.castGrants().handAlternativeCosts(gameData, casterId, card, xValue, source.zone()));
        if (card != null && source.resolution().paysLifeEqualToManaValue()) {
            costs.add(CastSources.lifePermission(gameData, card));
        }
        return costs;
    }

    @Override
    public void stamp(GameData gameData, UUID casterId, StackEntry spell, Card card, CastSource source,
                      SourceCastUse use) {
        Use cast = (Use) use;
        gameData.forgetCardBeingCast();
        if (spell.getPhysicalCard() == null) {
            spell.setPhysicalCard(cast.card());
        }
        spell.setSourceZone(source.zone());
        if (!casterId.equals(cast.ownerId())) {
            // A card of another player's stays theirs (CR 108.3).
            spell.setOwnerIdOverride(cast.ownerId());
        }
    }
}
