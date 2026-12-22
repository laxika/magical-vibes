package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.d.DressDown;
import com.github.laxika.magicalvibes.cards.e.Exclude;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SleightOfMind;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AllosaurusShepherd.class, Counterspell.class, GrizzlyBears.class,
        LlanowarElves.class, Shock.class, DressDown.class})
class AllosaurusShepherdTest extends BaseCardTest {

    @Test
    @DisplayName("The Shepherd spell cannot be countered")
    void spellCannotBeCountered() {
        AllosaurusShepherd shepherd = new AllosaurusShepherd();
        harness.setHand(player1, List.of(shepherd));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, shepherd.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Allosaurus Shepherd");
        harness.assertInGraveyard(player2, "Counterspell");
    }

    @Test
    @DisplayName("The Shepherd protects green spells but not other colors")
    void protectsGreenSpellsOnly() {
        harness.addToBattlefield(player1, new AllosaurusShepherd());
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, elves.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.assertInGraveyard(player2, "Counterspell");

        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, shock.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Shock");
        harness.assertOnBattlefield(player1, "Allosaurus Shepherd");
    }

    @Test
    @DisplayName("Ability sets only Elves you control to 5/5 Dinosaurs until end of turn")
    void transformsOwnElvesUntilEndOfTurn() {
        Permanent shepherd = addCreatureReady(player1, new AllosaurusShepherd());
        Permanent elves = addCreatureReady(player1, new LlanowarElves());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentElves = addCreatureReady(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, shepherd)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, shepherd)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, elves)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, elves)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        assertThat(gqs.effectiveCreatureSubtypes(gd, shepherd)).contains(CardSubtype.DINOSAUR);
        assertThat(gqs.effectiveCreatureSubtypes(gd, elves)).contains(CardSubtype.DINOSAUR);
        assertThat(gqs.effectiveCreatureSubtypes(gd, bears)).doesNotContain(CardSubtype.DINOSAUR);
        assertThat(gqs.getEffectivePower(gd, opponentElves)).isEqualTo(1);
        assertThat(gqs.effectiveCreatureSubtypes(gd, opponentElves)).doesNotContain(CardSubtype.DINOSAUR);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, shepherd)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, elves)).isEqualTo(1);
        assertThat(gqs.effectiveCreatureSubtypes(gd, elves)).doesNotContain(CardSubtype.DINOSAUR);
    }

    @Test
    @DisplayName("Losing its abilities removes the Shepherd's green-spell protection")
    void losingAbilitiesRemovesCounterProtection() {
        harness.addToBattlefield(player1, new AllosaurusShepherd());
        harness.addToBattlefield(player2, new DressDown());
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, elves.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Llanowar Elves");
        harness.assertNotOnBattlefield(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("The Shepherd does not protect an opponent's green spells")
    void doesNotProtectOpponentsGreenSpells() {
        harness.addToBattlefield(player2, new AllosaurusShepherd());
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, elves.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Llanowar Elves");
        harness.assertNotOnBattlefield(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("Elves entering after resolution are not transformed")
    void doesNotTransformLaterElves() {
        Permanent shepherd = harness.addToBattlefieldAndReturn(player1, new AllosaurusShepherd());
        harness.addMana(player1, ManaColor.GREEN, 6);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        harness.setHand(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent elves = findPermanent(player1, "Llanowar Elves");
        assertThat(gqs.getEffectivePower(gd, shepherd)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, elves)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, elves)).isEqualTo(1);
        assertThat(gqs.effectiveCreatureSubtypes(gd, elves))
                .contains(CardSubtype.ELF, CardSubtype.DRUID)
                .doesNotContain(CardSubtype.DINOSAUR);
    }

    @Test
    @DisplayName("The ability resolves after Shepherd dies and preserves the Elves' types")
    void abilityResolvesAfterSourceDies() {
        Permanent shepherd = harness.addToBattlefieldAndReturn(player1, new AllosaurusShepherd());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player1, ManaColor.GREEN, 6);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, shepherd.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Allosaurus Shepherd");
        assertThat(gqs.getEffectivePower(gd, elves)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, elves)).isEqualTo(5);
        assertThat(gqs.effectiveCreatureSubtypes(gd, elves))
                .contains(CardSubtype.ELF, CardSubtype.DRUID, CardSubtype.DINOSAUR);
    }

    @Test
    @CardUsed(Exclude.class)
    @DisplayName("A countering spell's other effects still happen when the green spell can't be countered")
    void counteringSpellStillDrawsCard() {
        harness.addToBattlefield(player1, new AllosaurusShepherd());
        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.setHand(player2, List.of(new Exclude()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, elves.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.assertInGraveyard(player2, "Exclude");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed(GiantGrowth.class)
    @DisplayName("A boost that began before the ability resolved still applies to the 5/5 base")
    void earlierBoostAppliesOnTopOfNewBase() {
        harness.addToBattlefield(player1, new AllosaurusShepherd());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castAndResolveInstant(player1, 0, elves.getId());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, elves)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, elves)).isEqualTo(8);
    }

    @Test
    @CardUsed(TurnToFrog.class)
    @DisplayName("A later effect that sets base power, toughness and creature type overwrites the ability")
    void laterSettingEffectOverwritesAbility() {
        harness.addToBattlefield(player1, new AllosaurusShepherd());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, elves.getId());

        assertThat(gqs.getEffectivePower(gd, elves)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, elves)).isEqualTo(1);
        assertThat(gqs.effectiveCreatureSubtypes(gd, elves)).containsExactly(CardSubtype.FROG);
    }

    @Test
    @CardUsed(SleightOfMind.class)
    @DisplayName("Changing green to red in the Shepherd's text makes it protect red spells instead of green ones")
    void changedColorWordChangesProtectedSpells() {
        Permanent shepherd = harness.addToBattlefieldAndReturn(player1, new AllosaurusShepherd());
        harness.setHand(player1, List.of(new SleightOfMind()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, shepherd.getId());
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "RED");

        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, shock.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 18);

        LlanowarElves elves = new LlanowarElves();
        harness.setHand(player1, List.of(elves));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, elves.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Llanowar Elves");
        harness.assertNotOnBattlefield(player1, "Llanowar Elves");
    }
}
