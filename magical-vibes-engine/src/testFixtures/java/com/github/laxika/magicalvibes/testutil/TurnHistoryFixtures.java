package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;

import java.util.List;
import java.util.UUID;

/**
 * Sets up what already happened this turn in a test game, without performing it or triggering anything: records
 * casts, entries and departures of stand-in objects in the turn history ({@link GameData#turnHistory()}), so "this
 * turn" conditions and counts read them as they read real ones.
 */
public final class TurnHistoryFixtures {

    private TurnHistoryFixtures() {
    }

    /** Records that {@code count} nontoken creatures {@code controllerId} owned and controlled died this turn. */
    public static void creaturesDied(GameData gd, UUID controllerId, int count) {
        for (int i = 0; i < count; i++) {
            creatureDied(gd, controllerId);
        }
    }

    /**
     * Records that a nontoken creature {@code controllerId} owned and controlled, with {@code subtypes}, died this turn.
     */
    public static ZoneChangeEvent creatureDied(GameData gd, UUID controllerId, CardSubtype... subtypes) {
        return departed(gd, creature(subtypes), controllerId, Zone.GRAVEYARD);
    }

    /** Records that a nontoken creature {@code controllerId} owned and controlled was exiled from the battlefield. */
    public static ZoneChangeEvent creatureExiled(GameData gd, UUID controllerId) {
        return departed(gd, creature(), controllerId, Zone.EXILE);
    }

    /**
     * Records that a permanent with {@code card} as its card, owned and controlled by {@code controllerId}, left the
     * battlefield for {@code to} this turn.
     */
    public static ZoneChangeEvent departed(GameData gd, Card card, UUID controllerId, Zone to) {
        ZoneChangeEvent departure = new ZoneChangeEvent(card, controllerId, Zone.BATTLEFIELD, to, ZoneChangeCause.OTHER,
                new Permanent(card), controllerId);
        // What already happened (a card added to a graveyard by the test) comes first: drained, it precedes this.
        gd.drainRulesEvents();
        gd.recordEarlierThisTurn(departure);
        return departure;
    }

    private static Card creature(CardSubtype... subtypes) {
        Card card = new Card();
        card.setName("Departed Creature");
        card.setType(CardType.CREATURE);
        card.setSubtypes(List.of(subtypes));
        card.setPower(1);
        card.setToughness(1);
        return card;
    }

    /**
     * Records that {@code playerId} cast {@code spell} earlier this turn, from no particular zone: the turn's casts count
     * it, while the casts from a zone ("from your hand", "from anywhere other than your hand") don't.
     */
    public static void castEarlierThisTurn(GameData gameData, UUID playerId, Card spell) {
        gameData.recordSpellCast(playerId, spell);
        gameData.recordEarlierThisTurn(new SpellEvent.Cast(spell, playerId, null, null));
    }

    /** Records that {@code playerId} cast {@code spell} from their {@code zone} earlier this turn. */
    public static void castEarlierThisTurn(GameData gameData, UUID playerId, Card spell,
                                           Zone zone) {
        gameData.recordSpellCast(playerId, spell);
        gameData.recordEarlierThisTurn(new SpellEvent.Cast(spell, playerId, zone, null));
    }

    /**
     * Records that {@code card} entered the battlefield under {@code controllerId}'s control earlier this turn, as
     * itself: created if it is a token, from no particular zone otherwise.
     */
    public static void enteredEarlierThisTurn(GameData gameData, UUID controllerId, Card card) {
        enteredEarlierThisTurn(gameData, controllerId, new Permanent(card));
    }

    /** Records that {@code permanent} entered the battlefield under {@code controllerId}'s control earlier this turn. */
    public static void enteredEarlierThisTurn(GameData gameData, UUID controllerId, Permanent permanent) {
        Card card = permanent.getOriginalCard();
        ZoneChangeCause cause = card.isToken() ? ZoneChangeCause.CREATE : ZoneChangeCause.OTHER;
        UUID ownerId = card.isToken() ? controllerId : gameData.ownerOf(card);
        gameData.recordEarlierThisTurn(new ZoneChangeEvent(card, ownerId == null ? controllerId : ownerId, null,
                Zone.BATTLEFIELD, cause, new Permanent(permanent), controllerId).withEnteredAs(permanent.getCard()));
    }

    /** Records that each of {@code cards} entered the battlefield under {@code controllerId}'s control earlier this turn. */
    public static void enteredEarlierThisTurn(GameData gameData, UUID controllerId, Iterable<? extends Card> cards) {
        for (Card card : cards) {
            enteredEarlierThisTurn(gameData, controllerId, card);
        }
    }
}
