package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarksteelPlate;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.s.StealArtifact;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AcolyteHybrid.class, DarksteelPlate.class, FountainOfYouth.class, GrizzlyBears.class,
        RestInPeace.class, Shatter.class, StealArtifact.class})
class AcolyteHybridTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking destroys an artifact and its controller draws a card")
    void attackingDestroysArtifactAndItsControllerDraws() {
        addAttacker();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        int handSizeBefore = gd.playerHands.get(player2.getId()).size();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Fountain of Youth");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handSizeBefore + 1);
    }

    @Test
    @DisplayName("Choosing zero targets leaves the artifact alone")
    void choosingZeroTargetsDoesNothing() {
        addAttacker();
        harness.addToBattlefield(player2, new FountainOfYouth());
        int handSizeBefore = gd.playerHands.get(player2.getId()).size();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Fountain of Youth");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handSizeBefore);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The attack trigger only allows artifact targets")
    void onlyArtifactsAreLegalTargets() {
        addAttacker();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());

        declareAttackers(List.of(0));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(artifact.getId()).doesNotContain(creature.getId());
    }

    @Test
    @DisplayName("An indestructible artifact is not destroyed and does not cause a draw")
    void indestructibleArtifactDoesNotCauseDraw() {
        addAttacker();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new DarksteelPlate());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        int handSizeBefore = gd.playerHands.get(player2.getId()).size();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Darksteel Plate");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handSizeBefore);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Attacking with no artifacts still puts the zero-target trigger on the stack")
    void attackingWithoutArtifactsStillTriggers() {
        addAttacker();

        declareAttackers(List.of(0));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Destroying your own artifact draws for you rather than the defending player")
    void ownArtifactDrawsForAttackingPlayer() {
        addAttacker();
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.setLibrary(player1, List.of(new AcolyteHybrid()));
        int ownHandSize = gd.playerHands.get(player1.getId()).size();
        int opponentHandSize = gd.playerHands.get(player2.getId()).size();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Fountain of Youth");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(ownHandSize + 1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandSize);
    }

    @Test
    @DisplayName("An artifact destroyed but exiled instead of going to the graveyard still draws a card")
    void artifactExiledByReplacementStillDraws() {
        addAttacker();
        FountainOfYouth fountain = new FountainOfYouth();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, fountain);
        harness.addToBattlefield(player2, new RestInPeace());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        int handSizeBefore = gd.playerHands.get(player2.getId()).size();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Fountain of Youth");
        harness.assertNotInGraveyard(player2, "Fountain of Youth");
        assertThat(gd.findExiledCard(fountain.getId())).isNotNull();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handSizeBefore + 1);
    }

    @Test
    @DisplayName("Destroying a stolen artifact draws for its controller, not its owner")
    void stolenArtifactDrawsForControllerNotOwner() {
        addAttacker();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new StealArtifact()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castEnchantment(player1, 0, artifact.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Fountain of Youth");
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        int controllerHandSize = gd.playerHands.get(player1.getId()).size();
        int ownerHandSize = gd.playerHands.get(player2.getId()).size();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Fountain of Youth");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(controllerHandSize + 1);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(ownerHandSize);
    }

    @Test
    @DisplayName("No card is drawn when the target artifact is destroyed in response")
    void targetDestroyedInResponseDoesNotCauseDraw() {
        addAttacker();
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new Shatter()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        int handSizeBefore = gd.playerHands.get(player2.getId()).size();

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(artifact.getId()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, artifact.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Fountain of Youth");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).hasSize(handSizeBefore);
    }

    private Permanent addAttacker() {
        return addCreatureReady(player1, new AcolyteHybrid());
    }
}
