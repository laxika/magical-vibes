package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.cards.g.GarrukWildspeaker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Fury.class, GrizzlyBears.class, GarrukWildspeaker.class})
class FuryTest extends BaseCardTest {

    @Test
    @DisplayName("ETB divides 4 damage among target creatures and planeswalkers")
    void etbDealsDividedDamageAmongCreaturesAndPlaneswalkers() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new GarrukWildspeaker());
        planeswalker.setCounterCount(CounterType.LOYALTY, 5);
        harness.declareDivision(Map.of(creature.getId(), 1, planeswalker.getId(), 3));

        harness.setHand(player1, List.of(new Fury()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0, List.of(creature.getId(), planeswalker.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(creature.getMarkedDamage()).isEqualTo(1);
        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Fury");
    }

    @Test
    @DisplayName("Evoke exiles a red card, resolves the ETB, and sacrifices Fury")
    void evokeExilesRedCardAndSacrificesSelf() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card redCard = new Fury();
        harness.declareDivision(Map.of(target.getId(), 4));
        harness.setHand(player1, List.of(new Fury(), redCard));

        harness.castDeclaringEtbTargets(player1, 0, null, List.of(target.getId()), (targetId, targetIds) ->
                gs.playCard(gd, player1, CastRequest.forCard(0).targetId(targetId).targetIds(targetIds)
                        .forceAlternateCost(true)
                        .pay(CostPayment.handCard(CostKey.alternativeCost(0), 1)).build()));
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(4);
        harness.assertNotOnBattlefield(player1, "Fury");
        harness.assertInGraveyard(player1, "Fury");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).extracting(exiled -> exiled.card().getName()).containsExactly("Fury");
    }

    @Test
    @DisplayName("ETB cannot target a player")
    void cannotTargetPlayer() {
        harness.setHand(player1, List.of(new Fury()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, List.of(player2.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Damage division is chosen before opponents can respond to the ETB trigger")
    void divisionIsChosenWhenTriggerGoesOnStack() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new Fury());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new Fury());
        harness.setHand(player1, List.of(new Fury()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castCreature(player1, 0, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(first.getMarkedDamage()).isZero();
        assertThat(second.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Fury may enter with no damage targets")
    void mayChooseNoTargets() {
        harness.setHand(player1, List.of(new Fury()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castCreature(player1, 0, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Fury");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Evoke cannot exile a nonred card")
    void evokeRejectsNonredCard() {
        harness.setHand(player1, List.of(new Fury(), new GrizzlyBears()));

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .forceAlternateCost(true)
                        .pay(CostPayment.handCard(CostKey.alternativeCost(0), 1))
                .build()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertNotOnBattlefield(player1, "Fury");
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("Fury cannot exile itself to pay its evoke cost")
    void evokeRejectsExilingSpellItself() {
        harness.setHand(player1, List.of(new Fury()));

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .forceAlternateCost(true)
                        .pay(CostPayment.handCard(CostKey.alternativeCost(0), 0))
                .build()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertNotOnBattlefield(player1, "Fury");
        assertThat(gd.exiledCards).isEmpty();
    }
}
