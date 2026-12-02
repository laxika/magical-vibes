package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CantBeControlledByOtherPlayersEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PerplexingChimera.class, GrizzlyBears.class, Shock.class})
class PerplexingChimeraTest extends BaseCardTest {

    @Test
    void opponentSpellCanBeExchangedForTheChimera() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        preparePlayerTwoMainPhase();

        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Perplexing Chimera");
    }

    @Test
    void decliningTheExchangeLeavesBothObjectsWithTheirOriginalControllers() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        preparePlayerTwoMainPhase();

        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Perplexing Chimera");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    void exchangedSpellCanBeRetargetedUsingItsNewController() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent newTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        preparePlayerTwoMainPhase();

        harness.castInstant(player2, 0, originalTarget.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, newTarget.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    void exchangedInstantReturnsToItsOwnerWhenItLeavesTheStack() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        preparePlayerTwoMainPhase();

        harness.castInstant(player2, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Shock");
        harness.assertNotInGraveyard(player1, "Shock");
    }

    @Test
    void controllerCastingTheirOwnSpellDoesNotTriggerTheChimera() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, target.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    void exchangeDecisionIsMadeOnlyWhenTheTriggerResolves() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        preparePlayerTwoMainPhase();

        harness.castCreature(player2, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
    }

    @Test
    void earlierTriggerCannotExchangeObjectsNowControlledByTheSamePlayer() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        harness.setHand(player2, List.of(new Shock(), new Shock()));
        harness.addMana(player2, ManaColor.RED, 2);
        preparePlayerTwoMainPhase();

        harness.castInstant(player2, 0, player1.getId());
        harness.castInstant(player2, 0, player1.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player2, "Perplexing Chimera");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.passBothPriorities();
        harness.assertLife(player1, 16);
        harness.assertOnBattlefield(player2, "Perplexing Chimera");
    }

    @Test
    void exchangeDoesNothingWhenTheChimeraHasLeftTheBattlefield() {
        Permanent chimera = harness.addToBattlefieldAndReturn(player1, new PerplexingChimera());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        preparePlayerTwoMainPhase();

        harness.castCreature(player2, 0);
        gd.playerBattlefields.get(player1.getId()).remove(chimera);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Declining the exchange offers no new targets for the spell")
    void decliningTheExchangeOffersNoNewTargets() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        preparePlayerTwoMainPhase();

        harness.castInstant(player2, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).containsExactly("Shock");
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("After the exchange the Chimera's controller is asked about new targets")
    void exchangeAsksTheChimerasControllerAboutNewTargets() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        preparePlayerTwoMainPhase();

        harness.castInstant(player2, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        // The Chimera's trigger is still resolving while the new targets are asked (CR 608.2n).
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName())
                .containsExactly("Shock", "Perplexing Chimera");
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        harness.assertOnBattlefield(player2, "Perplexing Chimera");

        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).containsExactly("Shock");
    }

    @Test
    @DisplayName("An exchanged spell with no targets asks nothing about new targets")
    void exchangedSpellWithoutTargetsAsksNothing() {
        harness.addToBattlefield(player1, new PerplexingChimera());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        preparePlayerTwoMainPhase();

        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("A Chimera that can't be controlled by other players leaves the spell with its controller")
    void restrictedChimeraStopsTheWholeExchange() {
        // No implemented card grants this restriction to a creature; use a runtime copy to exercise the prohibition.
        Card restrictedChimera = new PerplexingChimera().createRuntimeCopy();
        restrictedChimera.addStaticEffect(new CantBeControlledByOtherPlayersEffect());
        harness.addToBattlefield(player1, restrictedChimera);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        preparePlayerTwoMainPhase();

        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Perplexing Chimera");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    private void preparePlayerTwoMainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
