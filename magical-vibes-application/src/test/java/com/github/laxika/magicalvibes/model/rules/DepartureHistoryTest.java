package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DepartureHistoryTest {

    private final UUID owner = UUID.randomUUID();
    private final UUID controller = UUID.randomUUID();

    @Test
    @DisplayName("Only a departure to a graveyard is a death, credited to the permanent's controller as it left")
    void deathsAreDeparturesToAGraveyard() {
        TurnHistory history = TurnHistory.EMPTY
                .append(departure(creature(), Zone.GRAVEYARD), controller)
                .append(departure(creature(), Zone.EXILE), controller)
                .append(departure(creature(), Zone.HAND), controller);

        assertThat(DepartureHistory.departuresUnder(history, controller)).hasSize(3);
        assertThat(DepartureHistory.creatureDeathsUnder(history, controller)).hasSize(1);
        assertThat(DepartureHistory.creatureDeathsUnder(history, owner)).isEmpty();
        assertThat(DepartureHistory.creatureDeathsUnder(history, null)).isEmpty();
        assertThat(DepartureHistory.countCreaturesExiledUnder(history, controller)).isEqualTo(1);
    }

    @Test
    @DisplayName("A token that died counts as a death but not as a nontoken one")
    void aTokenDies() {
        Card token = creature();
        token.setToken(true);
        TurnHistory history = TurnHistory.EMPTY
                .append(departure(token, Zone.GRAVEYARD), controller)
                .append(departure(creature(), Zone.GRAVEYARD), controller);

        assertThat(DepartureHistory.countCreatureDeathsUnder(history, controller, card -> true)).isEqualTo(2);
        assertThat(DepartureHistory.countNontokenCreatureDeathsUnder(history, controller)).isEqualTo(1);
    }

    @Test
    @DisplayName("A departed permanent is read as it last existed: its types, subtypes and power")
    void readsTheLastKnownPermanent() {
        Card printed = new Card();
        printed.setType(CardType.LAND);
        printed.setPower(0);
        Card lastKnown = printed.createRuntimeCopy();
        lastKnown.setType(CardType.CREATURE);
        lastKnown.setSubtypes(List.of(CardSubtype.ELEMENTAL));
        Permanent snapshot = new Permanent(printed);
        snapshot.setCard(lastKnown);
        snapshot.setLastKnownPower(5);
        TurnHistory history = TurnHistory.EMPTY.append(new ZoneChangeEvent(printed, owner, Zone.BATTLEFIELD,
                Zone.GRAVEYARD, ZoneChangeCause.DESTROY, snapshot, controller), controller);

        ZoneChangeEvent death = DepartureHistory.creatureDeaths(history).findFirst().orElseThrow();
        assertThat(DepartureHistory.lastKnownPower(death)).isEqualTo(5);
        assertThat(DepartureHistory.countCreatureDeathsUnder(history, controller,
                card -> card.getSubtypes().contains(CardSubtype.ELEMENTAL))).isEqualTo(1);
        assertThat(DepartureHistory.nonlandPermanentLeft(history)).isTrue();
    }

    @Test
    @DisplayName("A permanent was modified if it had a counter, was equipped or had its controller's Aura")
    void modifiedPermanents() {
        Card countered = creature();
        Permanent withCounter = new Permanent(countered);
        withCounter.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        ZoneChangeEvent counterDeath = new ZoneChangeEvent(countered, owner, Zone.BATTLEFIELD, Zone.GRAVEYARD,
                ZoneChangeCause.OTHER, withCounter, controller);
        UUID aura = UUID.randomUUID();
        ZoneChangeEvent ownAura = attached(new DepartedAttachments(List.of(aura), List.of(), Map.of(aura, controller)));
        ZoneChangeEvent opponentsAura = attached(
                new DepartedAttachments(List.of(aura), List.of(), Map.of(aura, owner)));
        ZoneChangeEvent equipped = attached(new DepartedAttachments(List.of(), List.of(UUID.randomUUID())));

        assertThat(DepartureHistory.wasModified(counterDeath)).isTrue();
        assertThat(DepartureHistory.wasModified(ownAura)).isTrue();
        assertThat(DepartureHistory.wasModified(equipped)).isTrue();
        assertThat(DepartureHistory.wasModified(opponentsAura)).isFalse();
        assertThat(DepartureHistory.wasModified(departure(creature(), Zone.GRAVEYARD))).isFalse();
    }

    @Test
    @DisplayName("A card stays one put into a graveyard from the battlefield only until its next zone change")
    void cardPutIntoGraveyardFromBattlefieldFollowsItsLatestZoneChange() {
        Card stays = creature();
        Card exiledLater = creature();
        Card artifact = new Card();
        artifact.setType(CardType.ARTIFACT);
        Card token = creature();
        token.setToken(true);
        TurnHistory history = TurnHistory.EMPTY
                .append(departure(stays, Zone.GRAVEYARD), controller)
                .append(departure(exiledLater, Zone.GRAVEYARD), controller)
                .append(departure(artifact, Zone.GRAVEYARD), controller)
                .append(departure(token, Zone.GRAVEYARD), controller)
                .append(new ZoneChangeEvent(exiledLater, owner, Zone.GRAVEYARD, Zone.EXILE, ZoneChangeCause.OTHER,
                        null, null), controller);

        assertThat(DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(history))
                .containsExactlyInAnyOrder(stays.getId(), artifact.getId());
        assertThat(DepartureHistory.creatureCardIdsPutIntoGraveyardFromBattlefield(history))
                .containsExactly(stays.getId());
    }

    @Test
    @DisplayName("A card put into a graveyard from elsewhere was not put there from the battlefield")
    void cardFromAnotherZoneDoesNotCount() {
        Card milled = creature();
        TurnHistory history = TurnHistory.EMPTY.append(new ZoneChangeEvent(milled, owner, Zone.LIBRARY,
                Zone.GRAVEYARD, ZoneChangeCause.MILL, null, null), controller);

        assertThat(DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(history)).isEmpty();
        assertThat(DepartureHistory.deaths(history)).isEmpty();
    }

    private ZoneChangeEvent attached(DepartedAttachments attachments) {
        Card card = creature();
        return new ZoneChangeEvent(card, owner, Zone.BATTLEFIELD, Zone.GRAVEYARD, ZoneChangeCause.OTHER,
                new Permanent(card), controller, List.of(), false, null, attachments, List.of());
    }

    private Card creature() {
        Card card = new Card();
        card.setType(CardType.CREATURE);
        return card;
    }

    private ZoneChangeEvent departure(Card card, Zone to) {
        return new ZoneChangeEvent(card, owner, Zone.BATTLEFIELD, to, ZoneChangeCause.OTHER, new Permanent(card),
                controller);
    }
}
