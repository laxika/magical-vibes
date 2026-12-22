package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CollarTheCulprit;
import com.github.laxika.magicalvibes.cards.h.HealersHawk;
import com.github.laxika.magicalvibes.cards.i.IronshellBeetle;
import com.github.laxika.magicalvibes.cards.s.SureStrike;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArboretumElemental.class, IronshellBeetle.class, HealersHawk.class, CollarTheCulprit.class, SureStrike.class})
class ArboretumElementalTest extends BaseCardTest {

    @Test
    @DisplayName("Can be cast with mana alone, without convoking")
    void castsWithoutConvoking() {
        harness.setHand(player1, List.of(new ArboretumElemental()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Arboretum Elemental");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Summoning-sick green creatures can convoke the green part of the cost")
    void summoningSickGreenCreaturesPayColoredCost() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new IronshellBeetle());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new IronshellBeetle());
        harness.setHand(player1, List.of(new ArboretumElemental()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.castCreatureWithConvoke(player1, 0, List.of(first.getId(), second.getId()));

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Arboretum Elemental");
    }

    @Test
    @DisplayName("Nine green creatures can convoke the entire cost without any mana")
    void nineCreaturesPayEntireCostWithoutMana() {
        List<UUID> convokers = addBeetles(9);
        harness.setHand(player1, List.of(new ArboretumElemental()));

        harness.castCreatureWithConvoke(player1, 0, convokers);

        assertThat(findPermanents(player1, "Ironshell Beetle")).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Arboretum Elemental");
    }

    @Test
    @DisplayName("Nongreen creatures convoke the generic part while green creatures convoke the green part, in any order")
    void nongreenCreaturesPayGenericCost() {
        List<UUID> convokers = addHawks(7);
        convokers.addAll(addBeetles(2));
        harness.setHand(player1, List.of(new ArboretumElemental()));

        harness.castCreatureWithConvoke(player1, 0, convokers);

        assertThat(findPermanents(player1, "Healer's Hawk")).hasSize(7).allMatch(Permanent::isTapped);
        assertThat(findPermanents(player1, "Ironshell Beetle")).hasSize(2).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Arboretum Elemental");
    }

    @Test
    @DisplayName("Nongreen creatures cannot convoke the green part of the cost")
    void nongreenCreaturesCannotPayColoredCost() {
        List<UUID> convokers = addHawks(2);
        harness.setHand(player1, List.of(new ArboretumElemental()));
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        assertThatThrownBy(() -> harness.castCreatureWithConvoke(player1, 0, convokers))
                .isInstanceOf(IllegalStateException.class);

        assertThat(findPermanents(player1, "Healer's Hawk")).noneMatch(Permanent::isTapped);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(7);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Arboretum Elemental");
    }

    @Test
    @DisplayName("Cannot tap more creatures for convoke than the total cost")
    void cannotConvokeWithMoreCreaturesThanTheCost() {
        List<UUID> convokers = addBeetles(10);
        harness.setHand(player1, List.of(new ArboretumElemental()));

        assertThatThrownBy(() -> harness.castCreatureWithConvoke(player1, 0, convokers))
                .isInstanceOf(IllegalStateException.class);

        assertThat(findPermanents(player1, "Ironshell Beetle")).noneMatch(Permanent::isTapped);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Arboretum Elemental");
    }

    @Test
    @DisplayName("An already tapped creature cannot convoke")
    void cannotConvokeWithAnAlreadyTappedCreature() {
        Permanent beetle = harness.addToBattlefieldAndReturn(player1, new IronshellBeetle());
        beetle.tap();
        harness.setHand(player1, List.of(new ArboretumElemental()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        assertThatThrownBy(() -> harness.castCreatureWithConvoke(player1, 0, List.of(beetle.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Arboretum Elemental");
    }

    @Test
    @DisplayName("An opponent's creature cannot convoke")
    void cannotConvokeWithOpponentsCreature() {
        Permanent beetle = harness.addToBattlefieldAndReturn(player2, new IronshellBeetle());
        harness.setHand(player1, List.of(new ArboretumElemental()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        assertThatThrownBy(() -> harness.castCreatureWithConvoke(player1, 0, List.of(beetle.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(beetle.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Arboretum Elemental");
    }

    @Test
    @DisplayName("The same creature cannot be counted more than once for convoke")
    void cannotCountTheSameCreatureMoreThanOnceForConvoke() {
        Permanent beetle = harness.addToBattlefieldAndReturn(player1, new IronshellBeetle());
        harness.setHand(player1, List.of(new ArboretumElemental()));

        assertThatThrownBy(() -> harness.castCreatureWithConvoke(player1, 0, Collections.nCopies(9, beetle.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(beetle.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Arboretum Elemental");
    }

    @Test
    @DisplayName("Hexproof stops an opponent from targeting it with removal")
    void opponentCannotTargetWithRemoval() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new ArboretumElemental());
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new CollarTheCulprit()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, elemental.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");

        harness.assertOnBattlefield(player1, "Arboretum Elemental");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Its controller can target and destroy it despite hexproof")
    void controllerCanDestroyOwnElemental() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new ArboretumElemental());
        harness.setHand(player1, List.of(new CollarTheCulprit()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0, elemental.getId());

        harness.assertNotOnBattlefield(player1, "Arboretum Elemental");
        harness.assertInGraveyard(player1, "Arboretum Elemental");
    }

    @Test
    @DisplayName("Its controller can target it with a combat trick despite hexproof")
    void controllerCanTargetWithCombatTrick() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new ArboretumElemental());
        harness.setHand(player1, List.of(new SureStrike()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0, elemental.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, elemental)).isEqualTo(3);
        harness.assertOnBattlefield(player1, "Arboretum Elemental");
    }

    private List<UUID> addBeetles(int count) {
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(harness.addToBattlefieldAndReturn(player1, new IronshellBeetle()).getId());
        }
        return ids;
    }

    private List<UUID> addHawks(int count) {
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ids.add(harness.addToBattlefieldAndReturn(player1, new HealersHawk()).getId());
        }
        return ids;
    }
}
