package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AdaptiveGemguard;
import com.github.laxika.magicalvibes.cards.e.EleshNornMotherOfMachines;
import com.github.laxika.magicalvibes.cards.f.FlickerOfFate;
import com.github.laxika.magicalvibes.cards.h.HiddenCourtyard;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BatColony.class, Plains.class, AdaptiveGemguard.class, HiddenCourtyard.class,
        EleshNornMotherOfMachines.class, FlickerOfFate.class})
class BatColonyTest extends BaseCardTest {

    @Test
    @DisplayName("Creates one Bat for each mana from a Cave spent to cast it, ignoring other mana")
    void createsOneBatForEachCaveManaSpentToCastIt() {
        castWithTwoCaveMana();
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Bat")).isEqualTo(2);
    }

    @Test
    @DisplayName("Creates no Bats when no mana from a Cave was spent")
    void createsNoBatsWhenNoCaveManaWasSpent() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setHand(player1, List.of(new BatColony()));

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Bat")).isZero();
    }

    @Test
    @DisplayName("Puts a +1/+1 counter on the target creature when a Cave you control enters")
    void putsACounterOnTargetCreatureWhenACaveEnters() {
        harness.addToBattlefield(player1, new BatColony());
        Permanent bears = addCreatureReady(player1, new AdaptiveGemguard());
        harness.setHand(player1, List.of(new HiddenCourtyard()));

        harness.playLand(player1, 0);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A land that isn't a Cave doesn't trigger the counter ability")
    void doesNotTriggerForANonCaveLand() {
        harness.addToBattlefield(player1, new BatColony());
        Permanent bears = addCreatureReady(player1, new AdaptiveGemguard());
        harness.setHand(player1, List.of(new Plains()));

        harness.playLand(player1, 0);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A Cave an opponent controls doesn't trigger the counter ability")
    void doesNotTriggerForAnOpponentsCave() {
        harness.addToBattlefield(player1, new BatColony());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new AdaptiveGemguard());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new HiddenCourtyard()));

        harness.playLand(player2, 0);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The counter ability is removed from the stack when only an opponent controls a creature")
    void caveEntryWithOnlyAnOpposingCreatureDoesNotRequireATarget() {
        harness.addToBattlefield(player1, new BatColony());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AdaptiveGemguard());
        harness.setHand(player1, List.of(new HiddenCourtyard()));

        harness.playLand(player1, 0);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Creates three 1/1 Bats with flying when all three mana came from Caves")
    void createsThreeBatsWhenAllThreeManaComeFromRealCaves() {
        harness.addToBattlefield(player1, new HiddenCourtyard());
        harness.addToBattlefield(player1, new HiddenCourtyard());
        harness.addToBattlefield(player1, new HiddenCourtyard());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.activateAbility(player1, 2, 0, null, null);
        harness.setHand(player1, List.of(new BatColony()));

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Bat")).hasSize(3).allSatisfy(bat -> {
            assertThat(gqs.getEffectivePower(gd, bat)).isEqualTo(1);
            assertThat(gqs.getEffectiveToughness(gd, bat)).isEqualTo(1);
            assertThat(gqs.hasKeyword(gd, bat, Keyword.FLYING)).isTrue();
        });
        assertThat(countPermanents(player2, "Bat")).isZero();
    }

    @Test
    @DisplayName("When its enters ability triggers an additional time, each instance creates a Bat for each Cave mana")
    void additionalEntersTriggerAlsoCountsCaveMana() {
        harness.addToBattlefield(player1, new EleshNornMotherOfMachines());
        castWithTwoCaveMana();
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Bat")).isEqualTo(2);

        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Bat")).isEqualTo(4);
    }

    @Test
    @DisplayName("Flickered in response to its enters ability, only the original ability counts the Cave mana")
    void flickeredColonyDoesNotCountManaSpentOnTheOriginal() {
        castWithTwoCaveMana();
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player1, List.of(new FlickerOfFate()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Bat Colony"));
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Bat")).isZero();

        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Bat")).isEqualTo(2);
    }

    private void castWithTwoCaveMana() {
        int firstCave = gd.playerBattlefields.get(player1.getId()).size();
        harness.addToBattlefield(player1, new HiddenCourtyard());
        harness.addToBattlefield(player1, new HiddenCourtyard());
        harness.activateAbility(player1, firstCave, 0, null, null);
        harness.activateAbility(player1, firstCave + 1, 0, null, null);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.setHand(player1, List.of(new BatColony()));

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
    }
}
