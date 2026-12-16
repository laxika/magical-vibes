package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The battlefield departures a {@link TurnHistory} records: every permanent that left the battlefield, with the zone it
 * went to (a replacement that sent it elsewhere rewrote it, CR 614.6), and the deaths among them, those put into a
 * graveyard from the battlefield (CR 700.4). A token that left keeps the zone it was put in, though it then ceases to
 * exist (CR 111.7), so a token dies too.
 *
 * <p>A departed permanent's characteristics, power, counters and attachments are read from its last-known snapshot, as
 * it last existed on the battlefield (CR 603.10a), not from the printed card; who controlled it is its controller as it
 * left. The cards a departure put into a graveyard are read as cards ({@link #cardIdsPutIntoGraveyardFromBattlefield}):
 * the card is a new object there (CR 400.7), and it stays one put there from the battlefield only while that arrival is
 * its latest zone change.
 */
public final class DepartureHistory {

    private DepartureHistory() {
    }

    /** The departures of permanents that left the battlefield, oldest first. */
    public static Stream<ZoneChangeEvent> departures(TurnHistory history) {
        return history.events(ZoneChangeEvent.class).filter(ZoneChangeEvent::leftBattlefield);
    }

    /** The departures of the permanents {@code controllerId} controlled as they left, oldest first. */
    public static Stream<ZoneChangeEvent> departuresUnder(TurnHistory history, UUID controllerId) {
        if (controllerId == null) {
            return Stream.empty();
        }
        return departures(history).filter(move -> controllerId.equals(move.controllerId()));
    }

    /** The deaths: departures that put a permanent into a graveyard, oldest first. */
    public static Stream<ZoneChangeEvent> deaths(TurnHistory history) {
        return departures(history).filter(ZoneChangeEvent::died);
    }

    /** The deaths of the permanents {@code controllerId} controlled as they died, oldest first. */
    public static Stream<ZoneChangeEvent> deathsUnder(TurnHistory history, UUID controllerId) {
        return departuresUnder(history, controllerId).filter(ZoneChangeEvent::died);
    }

    /** The deaths of creatures, oldest first. */
    public static Stream<ZoneChangeEvent> creatureDeaths(TurnHistory history) {
        return deaths(history).filter(DepartureHistory::wasCreature);
    }

    /** The deaths of the creatures {@code controllerId} controlled as they died, oldest first. */
    public static Stream<ZoneChangeEvent> creatureDeathsUnder(TurnHistory history, UUID controllerId) {
        return deathsUnder(history, controllerId).filter(DepartureHistory::wasCreature);
    }

    /** How many creatures {@code controllerId} controlled as they died whose last-known card matches {@code filter}. */
    public static int countCreatureDeathsUnder(TurnHistory history, UUID controllerId, Predicate<Card> filter) {
        return (int) creatureDeathsUnder(history, controllerId).map(DepartureHistory::lastKnownCard)
                .filter(filter).count();
    }

    /** How many creatures died whose last-known card matches {@code filter}, whoever controlled them. */
    public static int countCreatureDeaths(TurnHistory history, Predicate<Card> filter) {
        return (int) creatureDeaths(history).map(DepartureHistory::lastKnownCard).filter(filter).count();
    }

    /** How many nontoken creatures {@code controllerId} controlled as they died. */
    public static int countNontokenCreatureDeathsUnder(TurnHistory history, UUID controllerId) {
        return (int) creatureDeathsUnder(history, controllerId).filter(death -> !wasToken(death)).count();
    }

    /** How many creatures {@code controllerId} controlled as they were exiled from the battlefield. */
    public static int countCreaturesExiledUnder(TurnHistory history, UUID controllerId) {
        return (int) departuresUnder(history, controllerId)
                .filter(departure -> departure.to() == Zone.EXILE && wasCreature(departure)).count();
    }

    /** Whether a nonland permanent left the battlefield. */
    public static boolean nonlandPermanentLeft(TurnHistory history) {
        return departures(history).anyMatch(departure -> !lastKnownCard(departure).hasType(CardType.LAND));
    }

    /** The card a departed permanent left as: its last-known effective card, or its physical card without one. */
    public static Card lastKnownCard(ZoneChangeEvent departure) {
        return departure.permanent() != null ? departure.permanent().getCard() : departure.card();
    }

    /** Whether the departed permanent was a creature as it left. */
    public static boolean wasCreature(ZoneChangeEvent departure) {
        return lastKnownCard(departure).hasType(CardType.CREATURE);
    }

    /**
     * Whether the departed permanent was a token as it left: its card is a token's, or a continuous effect made it one
     * (its departure snapshot says so).
     */
    public static boolean wasToken(ZoneChangeEvent departure) {
        return departure.card().isToken()
                || departure.permanent() != null && departure.permanent().isLastKnownToken();
    }

    /** The departed permanent's power as it left: its last-known power, or its card's power when none was recorded. */
    public static int lastKnownPower(ZoneChangeEvent departure) {
        Permanent permanent = departure.permanent();
        if (permanent != null && permanent.getLastKnownPower() != null) {
            return permanent.getLastKnownPower();
        }
        Integer printed = lastKnownCard(departure).getPower();
        return printed == null ? 0 : printed;
    }

    /**
     * Whether the departed permanent was modified as it left (CR 700.9): it had a counter on it, it was equipped, or it
     * was enchanted by an Aura its controller controlled.
     */
    public static boolean wasModified(ZoneChangeEvent departure) {
        Permanent permanent = departure.permanent();
        if (permanent != null && permanent.getTotalCounterCount() > 0) {
            return true;
        }
        DepartedAttachments attachments = departure.attachments();
        return !attachments.equipmentPermanentIds().isEmpty()
                || attachments.auraCountControlledBy(departure.controllerId()) > 0;
    }

    /**
     * The ids of the nontoken cards put into a graveyard from the battlefield this turn whose card matches
     * {@code cardFilter} (the card as it is in the graveyard, not the permanent it was), each only while that arrival
     * is its latest zone change (CR 400.7): a card that has left the graveyard since is a new object, and one that died
     * again counts by its latest death. A merged or melded permanent puts each of its cards there.
     */
    public static Set<UUID> cardIdsPutIntoGraveyardFromBattlefield(TurnHistory history, Predicate<Card> cardFilter) {
        Map<UUID, Card> arrivedFromBattlefield = new HashMap<>();
        history.events(ZoneChangeEvent.class).forEach(move -> {
            List<Card> cards = cardsMoved(move);
            boolean diedAsCards = move.died() && !wasToken(move);
            for (Card card : cards) {
                if (diedAsCards) {
                    arrivedFromBattlefield.put(card.getId(), card);
                } else {
                    arrivedFromBattlefield.remove(card.getId());
                }
            }
        });
        Set<UUID> cardIds = new HashSet<>();
        arrivedFromBattlefield.forEach((cardId, card) -> {
            if (cardFilter.test(card)) {
                cardIds.add(cardId);
            }
        });
        return cardIds;
    }

    /** {@link #cardIdsPutIntoGraveyardFromBattlefield} of every nontoken card. */
    public static Set<UUID> cardIdsPutIntoGraveyardFromBattlefield(TurnHistory history) {
        return cardIdsPutIntoGraveyardFromBattlefield(history, card -> true);
    }

    /** {@link #cardIdsPutIntoGraveyardFromBattlefield} of the creature cards. */
    public static Set<UUID> creatureCardIdsPutIntoGraveyardFromBattlefield(TurnHistory history) {
        return cardIdsPutIntoGraveyardFromBattlefield(history, card -> card.hasType(CardType.CREATURE));
    }

    /** The physical cards a zone change moved: every card a departing merged or melded permanent was made of. */
    static List<Card> cardsMoved(ZoneChangeEvent move) {
        if (move.leftBattlefield() && move.permanent() != null) {
            List<Card> leaving = move.permanent().cardsLeavingBattlefield();
            if (!leaving.isEmpty()) {
                return leaving;
            }
        }
        return List.of(move.card());
    }
}
