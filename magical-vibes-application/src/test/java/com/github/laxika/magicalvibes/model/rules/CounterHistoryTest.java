package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.CounterChangeEvent.Kind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CounterHistoryTest {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final Permanent creature = new Permanent(new Card());
    private final Permanent artifact = new Permanent(new Card());

    @Test
    @DisplayName("A placement is credited to the player who put the counters, on that permanent")
    void placementsByPlayer() {
        TurnHistory history = TurnHistory.EMPTY
                .append(CounterChangeEvent.put(creature, alice, bob, null, true), alice)
                .append(CounterChangeEvent.put(artifact, bob, bob, CounterType.CHARGE, false), alice);

        assertThat(CounterHistory.putCountersOnCreature(history, alice)).isTrue();
        assertThat(CounterHistory.putCountersOnCreature(history, bob)).isFalse();
        assertThat(CounterHistory.putCountersOn(history, alice, creature.getId())).isTrue();
        assertThat(CounterHistory.putCountersOn(history, alice, artifact.getId())).isFalse();
        assertThat(CounterHistory.putCountersOn(history, bob, artifact.getId())).isTrue();
        assertThat(CounterHistory.putCountersOnCreature(history, null)).isFalse();
    }

    @Test
    @DisplayName("Only +1/+1 counters put on a creature make its placer one who put +1/+1 counters on a creature")
    void plusOneOnCreature() {
        TurnHistory history = TurnHistory.EMPTY
                .append(CounterChangeEvent.put(creature, alice, alice, CounterType.MINUS_ONE_MINUS_ONE, true), alice)
                .append(CounterChangeEvent.put(artifact, bob, bob, CounterType.PLUS_ONE_PLUS_ONE, false), alice);

        assertThat(CounterHistory.putPlusOneCountersOnCreature(history, alice)).isFalse();
        assertThat(CounterHistory.putPlusOneCountersOnCreature(history, bob)).isFalse();
        assertThat(CounterHistory.putPlusOneCountersOn(history, bob, artifact.getId())).isTrue();

        TurnHistory later = history.append(
                CounterChangeEvent.put(creature, alice, alice, CounterType.PLUS_ONE_PLUS_ONE, true), alice);
        assertThat(CounterHistory.putPlusOneCountersOnCreature(later, alice)).isTrue();
        assertThat(CounterHistory.putPlusOneCountersOn(later, alice, creature.getId())).isTrue();
        assertThat(CounterHistory.putPlusOneCountersOn(later, bob, creature.getId())).isFalse();
    }

    @Test
    @DisplayName("+1/+1 counters put on a controlled permanent count for it, its controller and its placer")
    void plusOneOnControlledPermanent() {
        TurnHistory history = TurnHistory.EMPTY.append(CounterChangeEvent.of(Kind.PLUS_ONE_ON_CONTROLLED_PERMANENT,
                artifact, bob, CounterType.PLUS_ONE_PLUS_ONE, 2).withController(alice), alice);

        assertThat(CounterHistory.plusOneCountersPutOn(history, artifact.getId())).isTrue();
        assertThat(CounterHistory.plusOneCountersPutOn(history, creature.getId())).isFalse();
        assertThat(CounterHistory.plusOneCountersPutOnPermanentOf(history, alice)).isTrue();
        assertThat(CounterHistory.plusOneCountersPutOnPermanentOf(history, bob)).isFalse();
        assertThat(CounterHistory.putPlusOneCountersOn(history, bob, artifact.getId())).isTrue();
        assertThat(CounterHistory.putPlusOneCountersOn(history, alice, artifact.getId())).isFalse();
    }

    @Test
    @DisplayName("+1/+1 counters a player put on a creature they control are summed; another player's are not")
    void plusOneOnOwnCreatures() {
        TurnHistory history = TurnHistory.EMPTY
                .append(graveyardPlusOne(alice, alice, 2), alice)
                .append(graveyardPlusOne(bob, alice, 5), alice)
                .append(graveyardPlusOne(alice, alice, 1), alice);

        assertThat(CounterHistory.plusOneCountersPutOnOwnCreatures(history, alice)).isEqualTo(3);
        assertThat(CounterHistory.plusOneCountersPutOnOwnCreatures(history, bob)).isZero();
        assertThat(CounterHistory.plusOneCountersPutOnOwnCreatures(history, null)).isZero();
    }

    @Test
    @DisplayName("A permanent's own placements and a controlled creature's placements are told apart by kind")
    void firstPlacements() {
        TurnHistory history = TurnHistory.EMPTY
                .append(CounterChangeEvent.of(Kind.SELF_PLACED, artifact, null, CounterType.CHARGE, 1), alice)
                .append(CounterChangeEvent.of(Kind.ON_CONTROLLED_CREATURE, creature, alice, null, 1)
                        .withController(alice), alice);

        assertThat(CounterHistory.countersPutOn(history, artifact.getId())).isTrue();
        assertThat(CounterHistory.countersPutOn(history, creature.getId())).isFalse();
        assertThat(CounterHistory.countersPutOnControlledCreature(history, creature.getId())).isTrue();
        assertThat(CounterHistory.countersPutOnControlledCreature(history, artifact.getId())).isFalse();
    }

    @Test
    @DisplayName("Oil counters removed from a permanent count for the player who controlled it")
    void oilRemoved() {
        TurnHistory history = TurnHistory.EMPTY
                .append(CounterChangeEvent.removed(artifact, alice, Map.of(CounterType.CHARGE, 2)), alice)
                .append(CounterChangeEvent.removed(creature, bob, Map.of(CounterType.OIL, 1)), alice);

        assertThat(CounterHistory.oilCountersRemovedFromPermanentOf(history, bob)).isTrue();
        assertThat(CounterHistory.oilCountersRemovedFromPermanentOf(history, alice)).isFalse();
    }

    @Test
    @DisplayName("A placement made after a question was answered is seen by the next question")
    void foldSeesLaterPlacements() {
        TurnHistory history = TurnHistory.EMPTY
                .append(CounterChangeEvent.put(creature, alice, alice, CounterType.PLUS_ONE_PLUS_ONE, true), alice);
        assertThat(CounterHistory.putPlusOneCountersOn(history, alice, artifact.getId())).isFalse();

        TurnHistory later = history
                .append(CounterChangeEvent.put(artifact, alice, alice, CounterType.PLUS_ONE_PLUS_ONE, false), alice);

        assertThat(CounterHistory.putPlusOneCountersOn(later, alice, artifact.getId())).isTrue();
        assertThat(CounterHistory.putPlusOneCountersOn(history, alice, artifact.getId())).isFalse();
    }

    private CounterChangeEvent graveyardPlusOne(UUID placer, UUID controller, int amount) {
        return CounterChangeEvent.of(Kind.GRAVEYARD_PLUS_ONE_ON_CREATURE, creature, placer,
                CounterType.PLUS_ONE_PLUS_ONE, amount).withController(controller);
    }

    @Test
    @DisplayName("The energy a player paid or lost adds up, and energy they got doesn't count")
    void energyPaidOrLost() {
        TurnHistory history = TurnHistory.EMPTY
                .append(CounterChangeEvent.ofPlayer(Kind.ENERGY, alice, 5), alice)
                .append(CounterChangeEvent.ofPlayer(Kind.ENERGY_PAID_OR_LOST, alice, 2), alice)
                .append(CounterChangeEvent.ofPlayer(Kind.ENERGY_PAID_OR_LOST, bob, 1), alice)
                .append(CounterChangeEvent.ofPlayer(Kind.ENERGY_PAID_OR_LOST, alice, 3), alice);

        assertThat(CounterHistory.energyPaidOrLost(history, alice)).isEqualTo(5);
        assertThat(CounterHistory.energyPaidOrLost(history, bob)).isEqualTo(1);
        assertThat(CounterHistory.energyPaidOrLost(history, null)).isZero();
    }
}
