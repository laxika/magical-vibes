package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.n.Naturalize;
import com.github.laxika.magicalvibes.cards.n.NowhereToRun;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.cards.s.ShayCormac;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArmguardFamiliar.class, ArnoDorian.class, GrizzlyBears.class, HolyStrength.class, Naturalize.class,
        NowhereToRun.class,
        ProdigalPyromancer.class, ShayCormac.class, Shock.class})
class ArmguardFamiliarTest extends BaseCardTest {

    @Test
    void equippedCreatureGetsBoostAndWard() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    void reconfigureAttachesAndUnattachesTheArmguard() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(armguard.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.isCreature(gd, armguard)).isFalse();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);

        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(armguard.getAttachedTo()).isNull();
        assertThat(gqs.isCreature(gd, armguard)).isTrue();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
    }

    @Test
    void wardCountersAnUnpaidOpponentSpell() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());

        castShockAtCreature(creature, 1);

        harness.assertInGraveyard(player2, "Shock");
        assertThat(creature.getMarkedDamage()).isZero();
    }

    @Test
    void payingWardLetsOpponentSpellResolve() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());

        castShockAtCreature(creature, 3);
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Shock");
        assertThat(creature.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @CardUsed(ArnoDorian.class)
    void equippedDisguisedCreatureHasTwoSeparateWardTriggers() {
        harness.setHand(player1, List.of(new ArnoDorian()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
        Permanent disguised = findPermanent(player1, "Arno Dorian");
        Permanent armguard = addReadyArmguard(player1);
        armguard.setAttachedTo(disguised.getId());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.castInstant(player2, 0, disguised.getId());

        assertThat(gd.stack).hasSize(3);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.withAutoStop(gd.currentStep, () -> {
            harness.clearPriorityPassed();
            harness.handleMayAbilityChosen(player2, true);
        });
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
        harness.withAutoStop(gd.currentStep, () -> {
            harness.clearPriorityPassed();
            harness.handleMayAbilityChosen(player2, false);
        });
        harness.withAutoStop(gd.currentStep, harness::passBothPriorities);

        assertThat(disguised.isFaceDown()).isTrue();
        assertThat(disguised.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Arno Dorian");
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    void reconfigureCannotTargetAnOpponentsCreature() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent opponentCreature = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(armguard.getAttachedTo()).isNull();
    }

    @Test
    void familiarItselfCountersAnUnpaidOpponentSpell() {
        Permanent armguard = addReadyArmguard(player1);

        castShockAtCreature(armguard, 1);

        harness.assertOnBattlefield(player1, "Armguard Familiar");
        harness.assertInGraveyard(player2, "Shock");
        assertThat(armguard.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed(Naturalize.class)
    void attachedFamiliarRetainsItsOwnWard() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Naturalize()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, armguard.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Armguard Familiar");
        harness.assertInGraveyard(player2, "Naturalize");
        assertThat(armguard.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    void familiarItselfCountersAnUnpaidOpponentAbility() {
        Permanent armguard = addReadyArmguard(player1);
        addCreatureReady(player2, new ProdigalPyromancer());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player2, 0, null, armguard.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Armguard Familiar");
        assertThat(armguard.getMarkedDamage()).isZero();
    }

    @Test
    void equippedCreatureCountersAnUnpaidOpponentAbility() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());
        addCreatureReady(player2, new ProdigalPyromancer());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player2, 0, null, creature.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(creature.getMarkedDamage()).isZero();
    }

    @Test
    void reconfigureMovesDirectlyToAnotherCreature() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(first.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 0, null, second.getId());
        harness.passBothPriorities();

        assertThat(armguard.getAttachedTo()).isEqualTo(second.getId());
        assertThat(gqs.isCreature(gd, armguard)).isFalse();
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(3);
    }

    @Test
    void reconfigureCanBeActivatedWhileSummoningSick() {
        harness.addToBattlefield(player1, new ArmguardFamiliar());
        Permanent armguard = findPermanent(player1, "Armguard Familiar");
        armguard.setSummoningSick(true);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(armguard.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    void bothReconfigureModesRequireSorceryTiming() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        armguard.setAttachedTo(creature.getId());
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(armguard.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("The equipped creature's ward doesn't trigger after an effect made it lose ward")
    @CardUsed(ShayCormac.class)
    void equippedCreatureCanLoseItsGrantedWard() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());
        addCreatureReady(player2, new ShayCormac());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, 0, null, null);
        resolveAllTriggers();

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castInstant(player2, 0, creature.getId());
        resolveAllTriggers();

        assertThat(creature.getMarkedDamage()).isEqualTo(2);
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("Ward doesn't trigger for a spell its controller casts at the equipped creature")
    void controllersOwnSpellDoesNotTriggerWard() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, creature.getId());

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(creature.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Reconfigure can't target Armguard Familiar itself")
    void reconfigureCannotTargetItself() {
        Permanent armguard = addReadyArmguard(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, armguard.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(armguard.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("The unattach ability can't be activated while Armguard Familiar is unattached")
    void unattachRequiresTheFamiliarToBeAttached() {
        addReadyArmguard(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Attaching Armguard Familiar puts an Aura with enchant creature on it into the graveyard")
    @CardUsed(HolyStrength.class)
    void attachingRemovesCreatureAurasFromTheFamiliar() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(armguard.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(armguard.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.hasEffectiveSubtype(gd, armguard, CardSubtype.BEAST)).isFalse();
        assertThat(gqs.hasEffectiveSubtype(gd, armguard, CardSubtype.EQUIPMENT)).isTrue();
        harness.assertInGraveyard(player1, "Holy Strength");
    }

    @Test
    @DisplayName("Armguard Familiar becomes a creature again when the equipped creature dies")
    void familiarBecomesACreatureWhenTheEquippedCreatureDies() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());
        creature.setMarkedDamage(3);

        harness.runStateBasedActions();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Armguard Familiar");
        assertThat(armguard.getAttachedTo()).isNull();
        assertThat(gqs.isCreature(gd, armguard)).isTrue();
    }

    @Test
    @DisplayName("Attached Armguard Familiar isn't a creature, so Nowhere to Run doesn't stop its ward")
    void nowhereToRunDoesNotStopTheWardOfAttachedArmguard() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());
        harness.addToBattlefield(player2, new NowhereToRun());

        castNaturalizeAtArmguard(armguard);

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Nowhere to Run stops the ward of an Armguard Familiar that is a creature")
    void nowhereToRunStopsTheWardOfACreatureArmguard() {
        Permanent armguard = addReadyArmguard(player1);
        harness.addToBattlefield(player2, new NowhereToRun());

        castNaturalizeAtArmguard(armguard);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Ward an attached Armguard Familiar gained doesn't trigger when the equipped creature becomes a target")
    void gainedWardOfAttachedArmguardIsAboutTheArmguardOnly() {
        Permanent armguard = addReadyArmguard(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        armguard.setAttachedTo(creature.getId());
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null, null,
                new GrantTriggeredAbilityEffect(new TriggeredAbility(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                        UnlessPaysEffect.counterUnlessPays(3)), Subjects.source()),
                armguard.getId(), Duration.UNTIL_END_OF_TURN));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, creature.getId());

        assertThat(gd.stack).hasSize(2);
    }

    private void castNaturalizeAtArmguard(Permanent armguard) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Naturalize()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castInstant(player2, 0, armguard.getId());
    }

    private void castShockAtCreature(Permanent creature, int mana) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, mana - 1);

        harness.castInstant(player2, 0, creature.getId());
        harness.passBothPriorities();
    }

    private Permanent addReadyArmguard(Player player) {
        return addCreatureReady(player, new ArmguardFamiliar());
    }
}
