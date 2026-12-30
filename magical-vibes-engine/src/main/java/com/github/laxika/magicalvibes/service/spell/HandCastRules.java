package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * A player's own cast from a hand, theirs or the one another player lets them play from (Sen Triplets). The card stays
 * in the hand until the cast is complete.
 */
@Component
@RequiredArgsConstructor
class HandCastRules implements CastSourceRules<CastSource, SourceCastUse> {

    private final GameQueryService gameQueryService;

    @Override
    public boolean needsPermission(CastSource source) {
        return false;
    }

    @Override
    public Card card(GameData gameData, UUID casterId, CastSource source) {
        throw new IllegalArgumentException("Its caster names the card by its index: " + source);
    }

    @Override
    public List<Card> takeOut(GameData gameData, UUID casterId, CastSource source) {
        return null;
    }

    @Override
    public SourceCastUse check(SourceCastCheck cast, CastSource source) {
        cast.castLegality().run();
        return SourceCastUse.NO_PERMISSION;
    }

    @Override
    public List<HandAlternativeCost> alternativeCosts(GameData gameData, UUID casterId, CastSource source, Card card,
                                                      int xValue) {
        return gameQueryService.castGrants().handAlternativeCosts(gameData, casterId, card, xValue, source.zone());
    }

    @Override
    public void stamp(GameData gameData, UUID casterId, StackEntry spell, Card card, CastSource source,
                      SourceCastUse use) {
        if (source instanceof CastSource.AnotherPlayersHand hand) {
            // The card stays its owner's (CR 108.3): known as the cast triggers are matched, so a "from your hand"
            // filter doesn't see it as cast from its caster's hand.
            spell.setOwnerIdOverride(hand.ownerId());
        }
    }
}
