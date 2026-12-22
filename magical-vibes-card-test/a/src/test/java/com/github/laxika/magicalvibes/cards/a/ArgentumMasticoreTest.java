package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.CopperLonglegs;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SerumCoreChimera;
import com.github.laxika.magicalvibes.cards.t.ThrunBreakerOfSilence;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArgentumMasticore.class, GrizzlyBears.class, SerumCoreChimera.class,
        CopperLonglegs.class, Plains.class, ThrunBreakerOfSilence.class})
class ArgentumMasticoreTest extends BaseCardTest {

    @Test
    @DisplayName("Discarding a card destroys an opponent's nonland permanent within its mana value")
    void discardingACardDestroysAnOpponentNonlandPermanentWithinItsManaValue() {
        harness.addToBattlefield(player1, new ArgentumMasticore());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        resolveUpkeepTrigger();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Argentum Masticore");
    }

    @Test
    @DisplayName("Discarding a card keeps the source even without a legal destruction target")
    void discardingACardDoesNotRequireADestructionTarget() {
        harness.addToBattlefield(player1, new ArgentumMasticore());
        harness.addToBattlefield(player2, new SerumCoreChimera());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        resolveUpkeepTrigger();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Argentum Masticore");
        harness.assertOnBattlefield(player2, "Serum-Core Chimera");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Declining to discard sacrifices Argentum Masticore")
    void decliningToDiscardSacrificesArgentumMasticore() {
        harness.addToBattlefield(player1, new ArgentumMasticore());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        resolveUpkeepTrigger();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Argentum Masticore");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("With an empty hand the source is sacrificed and nothing is destroyed")
    void emptyHandSacrificesTheSourceWithoutCreatingADestructionTrigger() {
        harness.addToBattlefield(player1, new ArgentumMasticore());
        harness.addToBattlefield(player2, new CopperLonglegs());
        harness.setHand(player1, List.of());

        resolveUpkeepTrigger();

        harness.assertInGraveyard(player1, "Argentum Masticore");
        harness.assertOnBattlefield(player2, "Copper Longlegs");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't target own permanents, lands or permanents with a higher mana value")
    void destructionTargetsExcludeOwnPermanentsLandsAndHigherManaValues() {
        harness.addToBattlefield(player1, new ArgentumMasticore());
        harness.addToBattlefield(player1, new CopperLonglegs());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CopperLonglegs());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new SerumCoreChimera());
        harness.setHand(player1, List.of(new CopperLonglegs()));

        resolveUpkeepTrigger();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        PendingInteraction.PermanentChoice choice =
                (PendingInteraction.PermanentChoice) gd.interaction.activeInteraction();
        assertThat(choice.validPermanentIds()).containsExactly(target.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.assertOnBattlefield(player2, "Copper Longlegs");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Copper Longlegs");
        harness.assertOnBattlefield(player1, "Copper Longlegs");
        harness.assertOnBattlefield(player2, "Plains");
        harness.assertOnBattlefield(player2, "Serum-Core Chimera");
    }

    @Test
    @DisplayName("Discarding a land keeps the source but can't target a permanent with nonzero mana value")
    void discardingALandKeepsTheSourceWithoutTargetingANonzeroManaValuePermanent() {
        harness.addToBattlefield(player1, new ArgentumMasticore());
        harness.addToBattlefield(player2, new CopperLonglegs());
        harness.setHand(player1, List.of(new Plains()));

        resolveUpkeepTrigger();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Plains");
        harness.assertOnBattlefield(player1, "Argentum Masticore");
        harness.assertOnBattlefield(player2, "Copper Longlegs");
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The upkeep ability still allows the discard and destruction after the source leaves")
    void upkeepAbilityStillAllowsDiscardAndDestructionAfterSourceLeaves() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new ArgentumMasticore());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CopperLonglegs());
        harness.setHand(player1, List.of(new CopperLonglegs()));

        advanceToUpkeep(player1);
        harness.getPermanentRemovalService().sacrificePermanentToGraveyard(gd, source);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Argentum Masticore");
        harness.assertInGraveyard(player1, "Copper Longlegs");
        harness.assertInGraveyard(player2, "Copper Longlegs");
    }

    @Test
    @DisplayName("The destruction ability can't target Thrun because its source isn't green")
    void destructionCannotTargetThrunFromANongreenSource() {
        harness.addToBattlefield(player1, new ArgentumMasticore());
        harness.addToBattlefield(player2, new ThrunBreakerOfSilence());
        harness.setHand(player1, List.of(new ArgentumMasticore()));

        resolveUpkeepTrigger();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Argentum Masticore");
        harness.assertOnBattlefield(player2, "Thrun, Breaker of Silence");
        harness.assertInGraveyard(player1, "Argentum Masticore");
    }

    @Test
    @DisplayName("Doesn't trigger during an opponent's upkeep")
    void doesNotTriggerDuringAnOpponentsUpkeep() {
        harness.addToBattlefield(player1, new ArgentumMasticore());
        harness.setHand(player1, List.of(new CopperLonglegs()));

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Argentum Masticore");
        harness.assertInHand(player1, "Copper Longlegs");
    }

    @Test
    @DisplayName("Protection from multicolored stops a multicolored creature from blocking it")
    void cannotBeBlockedByAMulticoloredCreature() {
        addCreatureReady(player1, new ArgentumMasticore());
        addCreatureReady(player2, new SerumCoreChimera());
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot block");
    }

    @Test
    @DisplayName("A monocolored creature can block it")
    void canBeBlockedByAMonocoloredCreature() {
        addCreatureReady(player1, new ArgentumMasticore());
        Permanent blocker = addCreatureReady(player2, new CopperLonglegs());
        declareAttackersAndPrepareBlockers(List.of(0));

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(blocker.isBlocking()).isTrue();
    }

    private void resolveUpkeepTrigger() {
        advanceToUpkeep(player1);
        harness.passBothPriorities();
    }
}
