package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * A cast of the instant or sorcery card of a face-down spellmorph permanent from the battlefield, for its mana cost.
 * The permanent stays there until the cast is complete, as its leaving is a departure.
 */
@Component
@RequiredArgsConstructor
class BattlefieldCastRules implements CastSourceRules<CastSource.Battlefield, BattlefieldCastRules.Use> {

    private final GameQueryService gameQueryService;
    private final PermanentRemovalService permanentRemovalService;

    /** Such a cast of {@code permanent}'s card. */
    record Use(Permanent permanent) implements SourceCastUse {
        @Override
        public boolean freePlay() {
            return false;
        }
    }

    @Override
    public Card card(GameData gameData, UUID casterId, CastSource.Battlefield source) {
        Permanent permanent = gameQueryService.findPermanentById(gameData, source.permanentId());
        return permanent == null ? null : permanent.getCard();
    }

    @Override
    public List<Card> takeOut(GameData gameData, UUID casterId, CastSource.Battlefield source) {
        return CastSources.slotOf(card(gameData, casterId, source));
    }

    /**
     * Checks that the caster of {@code cast} may cast the instant or sorcery card of the face-down spellmorph permanent
     * {@code source} names, which they control, from the battlefield now: the permanent still has its spellmorph
     * ability, and the spell-casting restrictions and the spell's timing allow it.
     */
    @Override
    public Use check(SourceCastCheck cast, CastSource.Battlefield source) {
        GameData gameData = cast.gameData();
        UUID playerId = cast.playerId();
        Permanent permanent = gameQueryService.findPermanentById(gameData, source.permanentId());
        if (permanent == null || !permanent.isFaceDown()
                || !gameData.playerBattlefields.getOrDefault(playerId, List.of()).contains(permanent)) {
            throw new IllegalStateException("Permanent is not a face-down permanent you control");
        }
        Card card = permanent.getCard();
        if (!card.isSpellmorph() || (!card.hasType(CardType.INSTANT) && !card.hasType(CardType.SORCERY))) {
            throw new IllegalStateException("Card does not have spellmorph");
        }
        if (gameQueryService.hasLostAllAbilities(gameData, permanent)) {
            throw new IllegalStateException("Permanent has lost its spellmorph ability");
        }
        if (!permanentRemovalService.moveOutcomes(gameData, permanent, Destination.stack()).getFirst().destination()
                .equals(Destination.stack())) {
            // A replacement effect keeps the card off the stack, so it can't be cast (CR 601.2a).
            throw new IllegalStateException("Permanent can't be put on the stack");
        }
        cast.castLegality().run();
        return new Use(permanent);
    }

    @Override
    public List<HandAlternativeCost> alternativeCosts(GameData gameData, UUID casterId, CastSource.Battlefield source,
                                                      Card card, int xValue) {
        return gameQueryService.castGrants().handAlternativeCosts(gameData, casterId, card, xValue, Zone.BATTLEFIELD);
    }

    @Override
    public void stamp(GameData gameData, UUID casterId, StackEntry spell, Card card, CastSource.Battlefield source,
                      Use use) {
        spell.setSourceZone(Zone.BATTLEFIELD);
        if (!permanentRemovalService.removePermanentTo(gameData, use.permanent(), Destination.stack())) {
            throw new IllegalStateException("Spellmorph permanent is no longer on the battlefield");
        }
    }
}
