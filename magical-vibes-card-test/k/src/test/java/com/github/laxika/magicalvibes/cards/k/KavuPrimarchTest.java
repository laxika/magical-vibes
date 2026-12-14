package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.n.NessianCourser;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KavuPrimarch.class, NessianCourser.class})
class KavuPrimarchTest extends BaseCardTest {

    @Test
    void entersWithoutCountersWhenNotKicked() {
        harness.setHand(player1, List.of(new KavuPrimarch()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent kavu = findPermanent(player1, "Kavu Primarch");
        assertThat(kavu.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void entersWithFourCountersWhenKicked() {
        harness.setHand(player1, List.of(new KavuPrimarch()));
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();

        Permanent kavu = findPermanent(player1, "Kavu Primarch");
        assertThat(kavu.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    void convokeCanPayGenericMana() {
        Permanent convokeCreature = harness.addToBattlefieldAndReturn(player1, new NessianCourser());
        harness.setHand(player1, List.of(new KavuPrimarch()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castInstantWithConvoke(player1, 0, List.of(), List.of(convokeCreature.getId()));
        assertThat(convokeCreature.isTapped()).isTrue();

        harness.passBothPriorities();

        Permanent kavu = findPermanent(player1, "Kavu Primarch");
        assertThat(kavu.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void convokeCanPayColoredMana() {
        Permanent convokeCreature = harness.addToBattlefieldAndReturn(player1, new NessianCourser());
        harness.setHand(player1, List.of(new KavuPrimarch()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castInstantWithConvoke(player1, 0, List.of(), List.of(convokeCreature.getId()));
        assertThat(convokeCreature.isTapped()).isTrue();

        harness.passBothPriorities();

        Permanent kavu = findPermanent(player1, "Kavu Primarch");
        assertThat(kavu.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void summoningSickCreaturesCanConvokeTheEntireUnkickedCost() {
        List<UUID> creatureIds = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Permanent creature = harness.addToBattlefieldAndReturn(player1, new NessianCourser());
            creature.setSummoningSick(true);
            creatureIds.add(creature.getId());
        }
        harness.setHand(player1, List.of(new KavuPrimarch()));

        harness.castInstantWithConvoke(player1, 0, List.of(), creatureIds);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Kavu Primarch")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(findPermanents(player1, "Nessian Courser")).allMatch(Permanent::isTapped);
    }

    @Test
    void convokeCanPayTheEntireCostIncludingKicker() {
        List<UUID> creatureIds = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Permanent creature = harness.addToBattlefieldAndReturn(player1, new NessianCourser());
            creatureIds.add(creature.getId());
        }
        harness.setHand(player1, List.of(new KavuPrimarch()));

        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(creatureIds).kicked(true).build());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Kavu Primarch")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(findPermanents(player1, "Nessian Courser")).allMatch(Permanent::isTapped);
    }
}
