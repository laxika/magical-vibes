package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CylianElf;
import com.github.laxika.magicalvibes.cards.d.DeftDuelist;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelicBenediction.class, CylianElf.class, DeftDuelist.class})
class AngelicBenedictionTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking alone: exalted boosts the attacker and lets you tap target creature")
    void attacksAloneBoostsAndTaps() {
        harness.addToBattlefield(player1, new AngelicBenediction());
        Permanent attacker = addCreatureReady(player1, new CylianElf());
        Permanent enemy = addCreatureReady(player2, new CylianElf());

        declareAttackers(player1, List.of(1)); // Cylian Elf attacks alone (index 1; enchantment is 0)

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, enemy.getId());
        resolveUntilMayPrompt();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(enemy.isTapped()).isTrue();
        // Exalted +1/+1 on the lone attacker (still applied through the rest of the turn).
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(3);
    }

    @Test
    @DisplayName("Declining the tap leaves the target untapped")
    void decliningLeavesTargetUntapped() {
        harness.addToBattlefield(player1, new AngelicBenediction());
        addCreatureReady(player1, new CylianElf());
        Permanent enemy = addCreatureReady(player2, new CylianElf());

        declareAttackers(player1, List.of(1));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, enemy.getId());
        resolveUntilMayPrompt();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(enemy.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Attacking with more than one creature: no exalted boost and no tap trigger")
    void noTriggerWhenNotAlone() {
        harness.addToBattlefield(player1, new AngelicBenediction());
        Permanent one = addCreatureReady(player1, new CylianElf());
        addCreatureReady(player1, new CylianElf());
        Permanent enemy = addCreatureReady(player2, new CylianElf());

        declareAttackers(player1, List.of(1, 2)); // two attackers — not alone

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice).isFalse();
        assertThat(enemy.isTapped()).isFalse();
        assertThat(gqs.getEffectivePower(gd, one)).isEqualTo(2);
    }

    @Test
    @DisplayName("The tap trigger may target another creature you control")
    void canTapOwnCreature() {
        harness.addToBattlefield(player1, new AngelicBenediction());
        Permanent attacker = addCreatureReady(player1, new CylianElf());
        Permanent ally = addCreatureReady(player1, new CylianElf());

        declareAttackers(player1, List.of(1));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, ally.getId());
        resolveUntilMayPrompt();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(ally.isTapped()).isTrue();
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, ally)).isEqualTo(2);
    }

    @Test
    @DisplayName("An opponent's lone attacker triggers neither ability")
    void opponentsAttackDoesNotTrigger() {
        harness.addToBattlefield(player1, new AngelicBenediction());
        Permanent attacker = addCreatureReady(player2, new CylianElf());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.PermanentChoice).isFalse();
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("The tap trigger can target any creature without shroud, but not Angelic Benediction")
    @CardUsed({AngelicBenediction.class, CylianElf.class, DeftDuelist.class})
    void offersOnlyTargetableCreatures() {
        harness.addToBattlefield(player1, new AngelicBenediction());
        Permanent attacker = addCreatureReady(player1, new CylianElf());
        Permanent enemy = addCreatureReady(player2, new CylianElf());
        addCreatureReady(player2, new DeftDuelist());

        declareAttackers(player1, List.of(1));

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPermanentIds()).containsExactlyInAnyOrder(attacker.getId(), enemy.getId());
        assertThat(choice.validPlayerIds()).isNullOrEmpty();
    }

    @Test
    @DisplayName("With no creature that can be targeted, exalted still boosts the lone attacker with shroud")
    @CardUsed({AngelicBenediction.class, DeftDuelist.class})
    void exaltedWorksWithoutALegalTapTarget() {
        harness.addToBattlefield(player1, new AngelicBenediction());
        Permanent duelist = addCreatureReady(player1, new DeftDuelist());

        declareAttackers(player1, List.of(1));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gqs.getEffectivePower(gd, duelist)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, duelist)).isEqualTo(2);
    }

    @Test
    @DisplayName("Both abilities still resolve after Angelic Benediction leaves the battlefield")
    void abilitiesResolveAfterSourceLeaves() {
        Permanent benediction = harness.addToBattlefieldAndReturn(player1, new AngelicBenediction());
        Permanent attacker = addCreatureReady(player1, new CylianElf());
        Permanent enemy = addCreatureReady(player2, new CylianElf());

        declareAttackers(player1, List.of(1));
        harness.handlePermanentChosen(player1, enemy.getId());
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, benediction));
        resolveUntilMayPrompt();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Angelic Benediction");
        assertThat(enemy.isTapped()).isTrue();
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(3);
    }

    @Test
    @DisplayName("If the tap target leaves the battlefield, only exalted resolves and no choice is offered")
    void missingTapTargetDoesNotStopExalted() {
        harness.addToBattlefield(player1, new AngelicBenediction());
        Permanent attacker = addCreatureReady(player1, new CylianElf());
        Permanent enemy = addCreatureReady(player2, new CylianElf());

        declareAttackers(player1, List.of(1));
        harness.handlePermanentChosen(player1, enemy.getId());
        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, enemy));
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice).isFalse();
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(3);
    }

    private void resolveUntilMayPrompt() {
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }
}
