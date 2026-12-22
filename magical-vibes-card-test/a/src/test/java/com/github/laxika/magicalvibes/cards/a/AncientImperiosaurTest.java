package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.cards.f.FinalFlourish;
import com.github.laxika.magicalvibes.cards.p.PortentTracker;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AncientImperiosaur.class, PortentTracker.class, FinalFlourish.class, DoubleMajor.class})
class AncientImperiosaurTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with two +1/+1 counters for each creature that convoked it")
    void entersWithCountersForConvokeCreatures() {
        Permanent firstConvokeCreature = harness.addToBattlefieldAndReturn(player1, new PortentTracker());
        Permanent secondConvokeCreature = harness.addToBattlefieldAndReturn(player1, new PortentTracker());
        Permanent thirdConvokeCreature = harness.addToBattlefieldAndReturn(player1, new PortentTracker());
        harness.setHand(player1, List.of(new AncientImperiosaur()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(firstConvokeCreature.getId(), secondConvokeCreature.getId(),
                        thirdConvokeCreature.getId()))
                .build());
        harness.passBothPriorities();

        Permanent imperiosaur = findPermanent(player1, "Ancient Imperiosaur");
        assertThat(imperiosaur.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(firstConvokeCreature.isTapped()).isTrue();
        assertThat(secondConvokeCreature.isTapped()).isTrue();
        assertThat(thirdConvokeCreature.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters without counters when no creature convoked it")
    void entersWithoutCountersWhenNotConvoked() {
        harness.castFromHand(player1, new AncientImperiosaur(), "{5}{G}{G}");
        harness.passBothPriorities();

        Permanent imperiosaur = findPermanent(player1, "Ancient Imperiosaur");
        assertThat(imperiosaur.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Seven summoning-sick creatures can convoke its entire cost")
    void canConvokeEntireCostWithSummoningSickCreatures() {
        List<Permanent> creatures = IntStream.range(0, 7)
                .mapToObj(i -> harness.addToBattlefieldAndReturn(player1, new PortentTracker()))
                .toList();
        creatures.forEach(creature -> creature.setSummoningSick(true));
        harness.setHand(player1, List.of(new AncientImperiosaur()));

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(creatures.stream().map(Permanent::getId).toList()).build());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Ancient Imperiosaur")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(14);
        assertThat(creatures).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Counts a creature that convoked it even if that creature died before it resolved")
    void countsConvokeCreatureThatDiesBeforeResolution() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new PortentTracker());
        harness.setHand(player1, List.of(new AncientImperiosaur()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(List.of(creature.getId()))
                .build());

        harness.setHand(player2, List.of(new FinalFlourish()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castInstant(player2, 0, creature.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Portent Tracker");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Ancient Imperiosaur")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Ward counters an opponent's spell when they can't pay {2}")
    void wardCountersOpponentSpellWhenTheyCannotPay() {
        Permanent imperiosaur = harness.addToBattlefieldAndReturn(player1, new AncientImperiosaur());
        harness.setHand(player2, List.of(new FinalFlourish()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, imperiosaur.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Final Flourish");
        assertThat(gqs.getEffectiveToughness(gd, imperiosaur)).isEqualTo(6);
    }

    @Test
    @DisplayName("An opponent's spell resolves when they pay {2} for ward")
    void payingWardLetsOpponentSpellResolve() {
        Permanent imperiosaur = harness.addToBattlefieldAndReturn(player1, new AncientImperiosaur());
        harness.setHand(player2, List.of(new FinalFlourish()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);

        harness.castInstant(player2, 0, imperiosaur.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, imperiosaur)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, imperiosaur)).isEqualTo(4);
    }

    @Test
    @DisplayName("Ward doesn't trigger for its controller's own spell")
    void wardIgnoresControllersSpell() {
        Permanent imperiosaur = harness.addToBattlefieldAndReturn(player1, new AncientImperiosaur());
        harness.setHand(player1, List.of(new FinalFlourish()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, imperiosaur.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gqs.getEffectiveToughness(gd, imperiosaur)).isEqualTo(4);
    }

    @Test
    @DisplayName("A copy of the convoked spell also enters with counters for the creatures that convoked the original")
    void copyOfConvokedSpellEntersWithCounters() {
        Permanent firstCreature = harness.addToBattlefieldAndReturn(player1, new PortentTracker());
        Permanent secondCreature = harness.addToBattlefieldAndReturn(player1, new PortentTracker());
        AncientImperiosaur spell = new AncientImperiosaur();
        harness.setHand(player1, List.of(spell, new DoubleMajor()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(firstCreature.getId(), secondCreature.getId())).build());

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, spell.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> imperiosaurs = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Ancient Imperiosaur"))
                .toList();
        assertThat(imperiosaurs).hasSize(2);
        assertThat(imperiosaurs).filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
        assertThat(imperiosaurs)
                .allMatch(permanent -> permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) == 4);
    }

    @Test
    @DisplayName("A tapped creature can't convoke it")
    void cannotConvokeTappedCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new PortentTracker());
        creature.tap();
        harness.setHand(player1, List.of(new AncientImperiosaur()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(creature.getId())).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The same creature can't be tapped twice to convoke it")
    void cannotConvokeSameCreatureTwice() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new PortentTracker());
        harness.setHand(player1, List.of(new AncientImperiosaur()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(creature.getId(), creature.getId())).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can't be convoked by more creatures than its total cost needs")
    void cannotConvokeMoreCreaturesThanTotalManaCost() {
        List<UUID> creatures = IntStream.range(0, 8)
                .mapToObj(i -> harness.addToBattlefieldAndReturn(player1, new PortentTracker()).getId())
                .toList();
        harness.setHand(player1, List.of(new AncientImperiosaur()));

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).convokeCreatureIds(creatures)
                .build()))
                .isInstanceOf(IllegalStateException.class);
    }
}
