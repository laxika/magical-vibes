package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SacrificeHistoryTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID controller = UUID.randomUUID();

    @Test
    @DisplayName("Only departures caused by a sacrifice are sacrifices, credited to the controller as it left")
    void countsSacrificesByTheirController() {
        TurnHistory history = TurnHistory.EMPTY
                .append(departure(creature(), ZoneChangeCause.SACRIFICE, Zone.GRAVEYARD), controller)
                .append(departure(creature(), ZoneChangeCause.DESTROY, Zone.GRAVEYARD), controller);

        assertThat(SacrificeHistory.sacrificesBy(history, controller)).hasSize(1);
        assertThat(SacrificeHistory.sacrificesBy(history, controller).findAny().isPresent()).isTrue();
        assertThat(SacrificeHistory.sacrificesBy(history, owner).findAny().isPresent()).isFalse();
        assertThat(SacrificeHistory.sacrificesBy(history, null).findAny().isPresent()).isFalse();
    }

    @Test
    @DisplayName("A sacrificed permanent a replacement sent to exile is still a sacrifice")
    void aRedirectedSacrificeCounts() {
        TurnHistory history = TurnHistory.EMPTY
                .append(departure(creature(), ZoneChangeCause.SACRIFICE, Zone.EXILE), controller);

        assertThat(SacrificeHistory.sacrificesBy(history, controller).findAny().isPresent()).isTrue();
    }

    @Test
    @DisplayName("A sacrificed permanent is read as the card it left as, not its printed card")
    void readsTheLastKnownCard() {
        Card printed = creature();
        Card lastKnown = printed.createRuntimeCopy();
        lastKnown.setAdditionalTypes(Set.of(CardType.ARTIFACT, CardType.CREATURE));
        lastKnown.setSubtypes(List.of(CardSubtype.GOLEM));
        Permanent snapshot = new Permanent(printed);
        snapshot.setCard(lastKnown);
        ZoneChangeEvent departure = new ZoneChangeEvent(printed, owner, Zone.BATTLEFIELD, Zone.GRAVEYARD,
                ZoneChangeCause.SACRIFICE, snapshot, controller);

        TurnHistory history = TurnHistory.EMPTY.append(departure, controller);

        assertThat(SacrificeHistory.cardsSacrificedBy(history, controller).anyMatch(card -> card.hasType(CardType.ARTIFACT)))
                .isTrue();
        assertThat(SacrificeHistory.cardsSacrificedBy(history, controller).anyMatch(card -> card.getSubtypes().contains(CardSubtype.GOLEM))).isTrue();
        assertThat(printed.hasType(CardType.ARTIFACT)).isFalse();
    }

    private Card creature() {
        Card card = new Card();
        card.setType(CardType.CREATURE);
        return card;
    }

    private ZoneChangeEvent departure(Card card, ZoneChangeCause cause, Zone to) {
        return new ZoneChangeEvent(card, owner, Zone.BATTLEFIELD, to, cause, new Permanent(card), controller);
    }
}
