package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FaramirStewardOfGondor;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchivistOfGondor.class, FaramirStewardOfGondor.class})
class ArchivistOfGondorTest extends BaseCardTest {

    @Test
    @DisplayName("Your commander dealing combat damage to a player makes you the monarch if there is no monarch")
    void commanderCombatDamageMakesItsControllerTheMonarchWhenThereIsNoMonarch() {
        Card commanderCard = new FaramirStewardOfGondor();
        gd.makeCommander(player1.getId(), commanderCard);
        addCreatureReady(player1, new ArchivistOfGondor());
        addCreatureReady(player1, commanderCard);

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Your commander's combat damage still makes you the monarch if Archivist dies in the same damage step")
    void archivistDyingInTheSameCombatDamageStepStillTriggers() {
        Card commanderCard = new FaramirStewardOfGondor();
        gd.makeCommander(player1.getId(), commanderCard);
        Permanent archivist = addCreatureReady(player1, new ArchivistOfGondor());
        archivist.setMarkedDamage(1);
        addCreatureReady(player1, commanderCard);
        addCreatureReady(player2, new ArchivistOfGondor());

        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();
        resolveAllTriggers();

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Archivist of Gondor");
        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("A creature that isn't a commander doesn't make you the monarch")
    void noncommanderCombatDamageDoesNotMakeItsControllerTheMonarch() {
        addCreatureReady(player1, new ArchivistOfGondor());
        addCreatureReady(player1, new ArchivistOfGondor());

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(gd.monarchPlayerId).isNull();
    }

    @Test
    @DisplayName("The monarch draws from both Archivist and the inherent monarch ability")
    void monarchDrawsFromBothArchivistAndTheInherentMonarchAbility() {
        harness.addToBattlefield(player1, new ArchivistOfGondor());
        harness.setLibrary(player2, List.of(new ArchivistOfGondor(), new ArchivistOfGondor()));
        gd.monarchPlayerId = player2.getId();
        int handSize = gd.playerHands.get(player2.getId()).size();

        advanceToEndStep(player2);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handSize + 2);
    }

    @Test
    @DisplayName("No one draws at the end step of a player who isn't the monarch")
    void doesNotDrawAtANonmonarchEndStep() {
        harness.addToBattlefield(player1, new ArchivistOfGondor());
        harness.setLibrary(player2, List.of(new ArchivistOfGondor()));
        gd.monarchPlayerId = player1.getId();
        int handSize = gd.playerHands.get(player2.getId()).size();

        advanceToEndStep(player2);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handSize);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent's commander under your control doesn't make you the monarch")
    void opponentsCommanderControlledByYouDoesNotMakeYouMonarch() {
        Card commanderCard = new FaramirStewardOfGondor();
        gd.makeCommander(player2.getId(), commanderCard);
        addCreatureReady(player1, new ArchivistOfGondor());
        addCreatureReady(player1, commanderCard);

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(gd.monarchPlayerId).isNull();
    }

    @Test
    @DisplayName("Your commander under an opponent's control dealing combat damage to you makes you the monarch")
    void yourCommanderControlledByAnOpponentStillMakesYouMonarch() {
        Card commanderCard = new FaramirStewardOfGondor();
        gd.makeCommander(player1.getId(), commanderCard);
        harness.addToBattlefield(player1, new ArchivistOfGondor());
        addCreatureReady(player2, commanderCard);

        declareAttackers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of());
        resolveCombat(player2);
        resolveAllTriggers();

        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Your commander's combat damage doesn't trigger Archivist while there is a monarch")
    void commanderDamageDoesNotTriggerArchivistWhenAMonarchAlreadyExists() {
        Card commanderCard = new FaramirStewardOfGondor();
        gd.makeCommander(player1.getId(), commanderCard);
        addCreatureReady(player1, new ArchivistOfGondor());
        addCreatureReady(player1, commanderCard);
        gd.monarchPlayerId = player1.getId();

        declareAttackersAndPrepareBlockers(List.of(1));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of()));
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.resolveCombatDamage();

        assertThat(gd.currentStep).isEqualTo(TurnStep.COMBAT_DAMAGE);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.monarchPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("No one draws at the end step while there is no monarch")
    void noMonarchMeansNoEndStepDraw() {
        harness.addToBattlefield(player1, new ArchivistOfGondor());
        harness.setLibrary(player2, List.of(new ArchivistOfGondor()));
        int handSize = gd.playerHands.get(player2.getId()).size();

        advanceToEndStep(player2);

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handSize);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The commander trigger does nothing if a player became the monarch before it resolves")
    void becomingMonarchBeforeCommanderTriggerResolvesPreventsTakingTheCrown() {
        Card commanderCard = new FaramirStewardOfGondor();
        gd.makeCommander(player1.getId(), commanderCard);
        addCreatureReady(player1, new ArchivistOfGondor());
        addCreatureReady(player1, commanderCard);

        declareAttackersAndPrepareBlockers(List.of(1));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of()));
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.resolveCombatDamage();
        assertThat(gd.stack).hasSize(1);
        gd.monarchPlayerId = player2.getId();
        resolveAllTriggers();

        assertThat(gd.monarchPlayerId).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("The player who was the monarch as the end step began draws even if the monarch changes")
    void endStepDrawStillGoesToThePlayerWhoWasMonarchWhenItTriggered() {
        harness.addToBattlefield(player1, new ArchivistOfGondor());
        harness.setLibrary(player2, List.of(new ArchivistOfGondor(), new ArchivistOfGondor()));
        gd.monarchPlayerId = player2.getId();
        int originalMonarchHandSize = gd.playerHands.get(player2.getId()).size();
        int newMonarchHandSize = gd.playerHands.get(player1.getId()).size();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.END_STEP);

        gd.monarchPlayerId = player1.getId();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(originalMonarchHandSize + 2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(newMonarchHandSize);
    }

    private void advanceToEndStep(com.github.laxika.magicalvibes.model.Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
        resolveAllTriggers();
    }
}
