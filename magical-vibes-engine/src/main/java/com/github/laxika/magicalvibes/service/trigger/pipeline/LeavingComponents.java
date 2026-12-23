package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The cards a permanent of several cards left the battlefield as, each in the graveyard or exile stay it is in as the
 * event is recorded: an effect that can find the object a melded permanent became finds both of its cards (CR 713.8c),
 * and one of a merged permanent finds every component (CR 731.3c). A permanent of one card has none: its entry records
 * that card itself.
 */
public record LeavingComponents(List<Card> cards, Map<UUID, Long> graveyardStays, Map<UUID, Long> exileStays) {

    private static final LeavingComponents NONE = new LeavingComponents(List.of(), Map.of(), Map.of());

    /** The cards {@code event}'s permanent left the battlefield for a graveyard or exile as, when it was several. */
    static LeavingComponents of(GameData gameData, ZoneChangeEvent event) {
        return event.leftBattlefield() ? of(gameData, event.permanent(), event.to()) : NONE;
    }

    /** The cards {@code permanent}, as it last existed, left the battlefield for {@code to} as, when it was several. */
    public static LeavingComponents of(GameData gameData, Permanent permanent, Zone to) {
        if (permanent == null || permanent.getOriginalCard() == null) {
            return NONE;
        }
        List<Card> cards = permanent.cardsLeavingBattlefield();
        if (cards.size() < 2) {
            return NONE;
        }
        Map<UUID, Long> graveyardStays = new HashMap<>();
        Map<UUID, Long> exileStays = new HashMap<>();
        for (Card card : cards) {
            if (to == Zone.GRAVEYARD) {
                graveyardStays.put(card.getId(), gameData.graveyardEntryVersion(card.getId()));
            } else if (gameData.findExiledCard(card.getId()) != null) {
                exileStays.put(card.getId(), gameData.exileEntryVersions.getOrDefault(card.getId(), 0L));
            }
        }
        return graveyardStays.isEmpty() && exileStays.isEmpty() ? NONE
                : new LeavingComponents(cards, graveyardStays, exileStays);
    }

    public boolean isEmpty() {
        return cards.isEmpty();
    }

    /** Records them on {@code entry} as "that card" of its ability, when there are any. */
    public void stamp(StackEntry entry) {
        if (!isEmpty()) {
            entry.setTriggeringComponents(cards, graveyardStays, exileStays);
        }
    }
}
