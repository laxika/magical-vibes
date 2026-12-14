package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.c.CallTheCavalry;
import com.github.laxika.magicalvibes.cards.d.Deduce;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FranticScapegoat.class, FugitiveCodebreaker.class, CallTheCavalry.class, Deduce.class, Shock.class})
class FranticScapegoatTest extends BaseCardTest {

    @Test
    @DisplayName("Suspects itself when it enters")
    void entersTheBattlefieldSuspected() {
        harness.castFromHand(player1, new FranticScapegoat(), "{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Frantic Scapegoat").isSuspected()).isTrue();
    }

    @Test
    @DisplayName("Suspecting the entering creature makes this creature no longer suspected")
    void maySuspectOneOtherCreatureAndClearItself() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        castCodebreaker();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        Permanent codebreaker = findPermanent(player1, "Fugitive Codebreaker");
        assertThat(codebreaker.isSuspected()).isTrue();
        assertThat(scapegoat.isSuspected()).isFalse();
    }

    @Test
    @DisplayName("Only a creature that entered can be suspected, and a lone one is chosen unasked")
    void onlyTheEnteringCreatureCanBeSuspected() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        Permanent existingCodebreaker = addCreatureReady(player1, new FugitiveCodebreaker());
        castCodebreaker();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        Permanent enteringCodebreaker = findPermanents(player1, "Fugitive Codebreaker").getLast();
        assertThat(existingCodebreaker.isSuspected()).isFalse();
        assertThat(enteringCodebreaker.isSuspected()).isTrue();
        assertThat(scapegoat.isSuspected()).isFalse();
    }

    @Test
    @CardUsed(CallTheCavalry.class)
    @DisplayName("Creatures entering together trigger once and the controller chooses which one to suspect")
    void tokenBatchCreatesOneMayTrigger() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        harness.castFromHand(player1, new CallTheCavalry(), "{3}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        Permanent chosenKnight = findPermanents(player1, "Knight").getFirst();
        harness.handlePermanentChosen(player1, chosenKnight.getId());

        assertThat(chosenKnight.isSuspected()).isTrue();
        assertThat(scapegoat.isSuspected()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining leaves both creatures as they were")
    void decliningLeavesBothCreaturesUnchanged() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        castCodebreaker();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(scapegoat.isSuspected()).isTrue();
        assertThat(findPermanent(player1, "Fugitive Codebreaker").isSuspected()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Does not trigger while this creature is not suspected")
    void unsuspectedScapegoatDoesNotTrigger() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        harness.castFromHand(player1, new FugitiveCodebreaker(), "{1}{R}");
        harness.passBothPriorities();

        assertThat(scapegoat.isSuspected()).isFalse();
        assertThat(findPermanent(player1, "Fugitive Codebreaker").isSuspected()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Does nothing if this creature is no longer suspected as the ability resolves")
    void becomingUnsuspectedBeforeResolutionPreventsTransfer() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        harness.castFromHand(player1, new FugitiveCodebreaker(), "{1}{R}");
        harness.passBothPriorities();
        scapegoat.setSuspected(false);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Fugitive Codebreaker").isSuspected()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed(Deduce.class)
    @DisplayName("A noncreature token entering does not trigger it")
    void noncreatureTokenDoesNotTrigger() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        harness.castFromHand(player1, new Deduce(), "{1}{U}");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Clue")).isNotNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(scapegoat.isSuspected()).isTrue();
    }

    @Test
    @CardUsed(Shock.class)
    @DisplayName("Still suspects the creature after this creature died while suspected")
    void transferStillResolvesAfterSuspectedScapegoatDies() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        harness.castFromHand(player1, new FugitiveCodebreaker(), "{1}{R}");
        harness.passBothPriorities();

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.ensurePriority(player2);
        harness.castAndResolveInstant(player2, 0, scapegoat.getId());
        harness.assertInGraveyard(player1, "Frantic Scapegoat");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(findPermanent(player1, "Fugitive Codebreaker").isSuspected()).isTrue();
    }

    @Test
    @DisplayName("Choosing an entering creature that is already suspected leaves this creature suspected")
    void alreadySuspectedEnteringCreatureKeepsScapegoatSuspected() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        harness.castFromHand(player1, new FugitiveCodebreaker(), "{1}{R}");
        harness.passBothPriorities();
        Permanent codebreaker = findPermanent(player1, "Fugitive Codebreaker");
        codebreaker.setSuspected(true);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);

        assertThat(codebreaker.isSuspected()).isTrue();
        assertThat(scapegoat.isSuspected()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed(CallTheCavalry.class)
    @DisplayName("Of creatures entering together, choosing one already suspected leaves this creature suspected")
    void choosingAlreadySuspectedTokenKeepsScapegoatSuspected() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        harness.castFromHand(player1, new CallTheCavalry(), "{3}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        List<Permanent> knights = findPermanents(player1, "Knight");
        Permanent suspectedKnight = knights.getFirst();
        suspectedKnight.setSuspected(true);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, suspectedKnight.getId());

        assertThat(suspectedKnight.isSuspected()).isTrue();
        assertThat(knights.getLast().isSuspected()).isFalse();
        assertThat(scapegoat.isSuspected()).isTrue();
    }

    @Test
    @DisplayName("An opponent's creature entering does not trigger it")
    void opponentCreatureDoesNotTrigger() {
        Permanent scapegoat = addCreatureReady(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        Permanent opposingCreature = harness.enterBattlefieldAndReturn(player2, new FugitiveCodebreaker());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(opposingCreature.isSuspected()).isFalse();
        assertThat(scapegoat.isSuspected()).isTrue();
    }

    private void castCodebreaker() {
        harness.castFromHand(player1, new FugitiveCodebreaker(), "{1}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
