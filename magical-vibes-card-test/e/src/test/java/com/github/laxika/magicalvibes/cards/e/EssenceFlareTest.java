package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.z.ZuranOrb;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({EssenceFlare.class, BalduvianBears.class, ZuranOrb.class, Disenchant.class})
class EssenceFlareTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +2/+0")
    void enchantedCreatureGetsBoost() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());

        Permanent aura = harness.addToBattlefieldAndReturn(player1, new EssenceFlare());
        aura.setAttachedTo(bears.getId());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("Creature returns to base stats when Essence Flare is removed")
    void boostStopsWhenRemoved() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());

        Permanent aura = harness.addToBattlefieldAndReturn(player1, new EssenceFlare());
        aura.setAttachedTo(bears.getId());

        gd.playerBattlefields.get(player1.getId()).remove(aura);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
    }

    @Test
    @DisplayName("At enchanted creature controller's upkeep, a -0/-1 counter is placed on it")
    void upkeepPutsMinusCounter() {
        Permanent creature = addCreatureReady(player2, new BalduvianBears());

        Permanent aura = harness.addToBattlefieldAndReturn(player1, new EssenceFlare());
        aura.setAttachedTo(creature.getId());

        int countersBefore = creature.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE);

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(countersBefore + 1);
        // 2/2 base + 2/0 aura - 0/-1 counter = 4/1
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);
    }

    @Test
    @DisplayName("Counter trigger does not fire during aura controller's upkeep")
    void doesNotTriggerDuringAuraControllerUpkeep() {
        Permanent creature = addCreatureReady(player2, new BalduvianBears());

        Permanent aura = harness.addToBattlefieldAndReturn(player1, new EssenceFlare());
        aura.setAttachedTo(creature.getId());

        int countersBefore = creature.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(countersBefore);
    }

    @Test
    @DisplayName("Counters accumulate and shrink toughness over multiple upkeeps")
    void countersAccumulateOverUpkeeps() {
        Permanent creature = addCreatureReady(player2, new BalduvianBears());

        Permanent aura = harness.addToBattlefieldAndReturn(player1, new EssenceFlare());
        aura.setAttachedTo(creature.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(1);
        // 2/2 base + 2/0 aura - 0/-1 = 4/1
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        // Zero toughness puts the creature into the graveyard; the unattached Aura follows.
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
    }

    @Test
    @DisplayName("Casting Essence Flare attaches it to an opponent's creature and grants the boost")
    void castingAttachesAndBoostsCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        harness.setHand(player1, List.of(new EssenceFlare()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(aura -> {
                    assertThat(aura.getCard()).isInstanceOf(EssenceFlare.class);
                    assertThat(aura.getAttachedTo()).isEqualTo(creature.getId());
                });
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Destroying the Aura in response does not stop its upkeep counter, which remains afterward")
    void pendingCounterSurvivesAuraRemoval() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new EssenceFlare());
        aura.setAttachedTo(creature.getId());
        harness.setHand(player1, List.of(new Disenchant()));

        advanceToUpkeep(player2);
        assertThat(creature.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isZero();
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());
        harness.assertInGraveyard(player1, "Essence Flare");
        assertThat(creature.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isZero();

        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
    }

    @Test
    @DisplayName("Cannot enchant a noncreature permanent")
    void cannotEnchantNonCreature() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new ZuranOrb());
        harness.setHand(player1, List.of(new EssenceFlare()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("The counter goes on the creature enchanted as the ability triggered, though the Aura moved since")
    void counterGoesOnCreatureEnchantedAtTrigger() {
        Permanent original = addCreatureReady(player2, new BalduvianBears());
        Permanent newHost = addCreatureReady(player2, new BalduvianBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new EssenceFlare());
        aura.setAttachedTo(original.getId());

        advanceToUpkeep(player2);
        assertThat(gd.stack).hasSize(1);
        aura.setAttachedTo(newHost.getId());
        harness.passBothPriorities();

        assertThat(original.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isEqualTo(1);
        assertThat(newHost.getCounterCount(CounterType.MINUS_ZERO_MINUS_ONE)).isZero();
    }
}
