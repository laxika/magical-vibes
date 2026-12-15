package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;

import java.util.List;
import java.util.UUID;

/**
 * Sets up what already happened this turn: records departures of stand-in permanents in the turn history
 * ({@link GameData#turnHistory()}) without matching them against triggers, so "if a creature died this turn" and
 * "for each creature that died this turn" read them as they read real ones.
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
        gd.recordInTurnHistory(departure);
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
}
