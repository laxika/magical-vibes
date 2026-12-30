package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A cast of a card outside the game (CR 400.11a), through a permission to play it this turn or an effect that has it
 * cast while it resolves. The card stays there until the cast is complete: one outside a subgame may come from an
 * ancestor game, and taking it out has no inverse.
 */
@Component
@RequiredArgsConstructor
class OutsideGameCastRules implements CastSourceRules<CastSource.OutsideGame, OutsideGameCastRules.Use> {

    private final GameQueryService gameQueryService;
    private final PlayPermissionUse playPermissionUse;

    /**
     * How such a cast uses what lets it be made: {@code card}, in {@code ownerId}'s sideboard, for
     * {@code priceManaCost} when the effect sets a price, else {@code null}.
     */
    record Use(Card card, String priceManaCost, UUID ownerId) implements SourceCastUse {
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
    public Card card(GameData gameData, UUID casterId, CastSource.OutsideGame source) {
        return outsideGameCard(gameData, source.sideboardOwner(casterId), source.cardId());
    }

    /** The card {@code cardId} outside the game that {@code playerId} owns (CR 400.11a), or {@code null}. */
    static Card outsideGameCard(GameData gameData, UUID playerId, UUID cardId) {
        return com.github.laxika.magicalvibes.service.OutsideGameCards.view(gameData, playerId).stream()
                .filter(card -> card.getId().equals(cardId)).findFirst().orElse(null);
    }

    @Override
    public List<Card> takeOut(GameData gameData, UUID casterId, CastSource.OutsideGame source) {
        return CastSources.slotOf(card(gameData, casterId, source));
    }

    @Override
    public Use check(SourceCastCheck cast, CastSource.OutsideGame source) {
        GameData gameData = cast.gameData();
        Card card = card(gameData, cast.playerId(), source);
        if (card == null) {
            throw new IllegalStateException("Card not found outside the game");
        }
        CastSource.ResolutionCast resolution = source.resolution();
        // A cast an effect makes while it resolves has that effect as its permission (CR 608.2g).
        if (resolution == null && !gameData.mayPlayFromOutsideGame(source.cardId())) {
            throw new IllegalStateException("No permission to play this card from outside the game");
        }
        cast.castLegality().run();
        String price = resolution == null ? null : resolution.replacementManaCost();
        if (price != null || resolution != null && resolution.paysLifeEqualToManaValue()) {
            cast.ofChosenHalf().requireNoX(price);
        }
        return new Use(card, price, source.sideboardOwner(cast.playerId()));
    }

    @Override
    public List<HandAlternativeCost> alternativeCosts(GameData gameData, UUID casterId, CastSource.OutsideGame source,
                                                      Card card, int xValue) {
        List<HandAlternativeCost> costs = new ArrayList<>(
                gameQueryService.castGrants().handAlternativeCosts(gameData, casterId, card, xValue, Zone.OUTSIDE_GAME));
        if (card != null && source.resolution() != null && source.resolution().paysLifeEqualToManaValue()) {
            costs.add(CastSources.lifePermission(gameData, card));
        }
        return costs;
    }

    @Override
    public void stamp(GameData gameData, UUID casterId, StackEntry spell, Card card, CastSource.OutsideGame source,
                      Use use) {
        // The card leaves its sideboard and the permission that let it is used up. Its caster brought it into the
        // game, so a card from another player's sideboard is the caster's from now on (CR 108.3).
        playPermissionUse.leaveOutsideGame(gameData, use.ownerId(), use.card().getId());
        if (spell.getPhysicalCard() == null) {
            spell.setPhysicalCard(use.card());
        }
        spell.setSourceZone(Zone.OUTSIDE_GAME);
        gameData.bringIntoGame(use.card(), casterId);
        if (!casterId.equals(use.ownerId())) {
            spell.setOwnerIdOverride(casterId);
        }
    }
}
