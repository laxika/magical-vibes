package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.ChitteringHost;
import com.github.laxika.magicalvibes.cards.g.GrafRats;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.m.MidnightScavengers;
import com.github.laxika.magicalvibes.cards.y.YouthfulKnight;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Agyrem.class, ChitteringHost.class, GrafRats.class, GrizzlyBears.class, JaceBeleren.class,
        MidnightScavengers.class, YouthfulKnight.class})
class AgyremTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new Agyrem(), gd.nextTimestamp()));
    }

    @Test
    @DisplayName("A white creature that dies returns to its owner's battlefield at the next end step")
    void returnsWhiteCreaturesToTheirOwnersBattlefieldAtNextEndStep() {
        Permanent knight = addCreatureReady(player2, new YouthfulKnight());

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, knight));
        harness.passBothPriorities();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gs.advanceStep(gd);
        harness.passBothPriorities();

        assertThat(countPermanents(player2, "Youthful Knight")).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player2.getId())).noneMatch(
                card -> card.getName().equals("Youthful Knight"));
    }

    @Test
    @DisplayName("A nonwhite creature that dies returns to its owner's hand at the next end step")
    void returnsNonwhiteCreaturesToTheirOwnersHandAtNextEndStep() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, bears));
        harness.passBothPriorities();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gs.advanceStep(gd);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).anyMatch(
                card -> card.getName().equals("Grizzly Bears"));
        assertThat(gd.playerGraveyards.get(player2.getId())).noneMatch(
                card -> card.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("After chaos ensues, creatures can't attack the plane's controller until a player planeswalks")
    void chaosPreventsCreaturesFromAttackingTheControllerUntilPlaneswalk() {
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        Permanent opposingAttacker = addCreatureReady(player1, new GrizzlyBears());

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        assertThat(als.canAttackDefender(gd, attacker, player1.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, opposingAttacker, player2.getId())).isTrue();

        harness.inMutationScope(() -> planar.planeswalk(gd));

        assertThat(als.canAttackDefender(gd, attacker, player1.getId())).isTrue();
    }

    @Test
    @DisplayName("A white creature stays in the graveyard until the delayed trigger resolves")
    void whiteReturnWaitsForTheDelayedTriggerToResolve() {
        Permanent knight = addCreatureReady(player2, new YouthfulKnight());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, knight));
        harness.passBothPriorities();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gs.advanceStep(gd);

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(knight.getCard());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(countPermanents(player2, "Youthful Knight")).isEqualTo(1);
    }

    @Test
    @DisplayName("A nonwhite creature stays in the graveyard until the delayed trigger resolves")
    void nonwhiteReturnWaitsForTheDelayedTriggerToResolve() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, bears));
        harness.passBothPriorities();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gs.advanceStep(gd);

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(bears.getCard());
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(bears.getCard());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player2.getId())).contains(bears.getCard());
    }

    @Test
    @DisplayName("A creature that was white as it last existed returns to the battlefield, not to hand")
    void creatureThatWasGrantedWhiteReturnsToTheBattlefieldRatherThanHand() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        PermanentGrants.color(gd, bears, CardColor.WHITE);
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, bears));
        harness.passBothPriorities();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gs.advanceStep(gd);
        harness.passBothPriorities();

        assertThat(countPermanents(player2, "Grizzly Bears")).isEqualTo(1);
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(bears.getCard());
    }

    @Test
    @DisplayName("When a melded nonwhite creature dies, both cards that represented it return to their owner's hand")
    void meldedCreatureReturnsBothCardsToHand() {
        harness.addToBattlefield(player1, new GrafRats());
        harness.addToBattlefield(player1, new MidnightScavengers());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        harness.passBothPriorities(); // melds; the enters ability stays on the stack, so no attack is declared yet
        Permanent host = findPermanent(player1, "Chittering Host");

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, host));
        resolveAllTriggers();
        harness.assertInGraveyard(player1, "Graf Rats");
        harness.assertInGraveyard(player1, "Midnight Scavengers");

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gs.advanceStep(gd);
        resolveAllTriggers();

        harness.assertInHand(player1, "Graf Rats");
        harness.assertInHand(player1, "Midnight Scavengers");
    }

    @Test
    @DisplayName("Cards that left the graveyard and died again are new objects the first delayed triggers don't return")
    void doesNotReturnCardsThatLeftTheGraveyardAndCameBack() {
        Permanent knight = addCreatureReady(player2, new YouthfulKnight());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.inMutationScope(() -> {
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, knight);
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears);
        });
        resolveAllTriggers();

        // Without a face-up plane the second deaths set up no return of their own.
        gd.planechase.faceUp.clear();
        harness.inMutationScope(() -> {
            harness.getPermanentRemovalService().removeCardFromGraveyardById(gd, knight.getCard().getId());
            harness.getPermanentRemovalService().removeCardFromGraveyardById(gd, bears.getCard().getId());
        });
        Permanent newKnight = addCreatureReady(player2, knight.getCard());
        Permanent newBears = addCreatureReady(player2, bears.getCard());
        harness.inMutationScope(() -> {
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, newKnight);
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, newBears);
        });

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gs.advanceStep(gd);
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Youthful Knight");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Youthful Knight");
        harness.assertNotInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("After chaos ensues, creatures can still attack planeswalkers the plane's controller controls")
    void chaosDoesNotProtectPlaneswalkers() {
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());

        harness.inMutationScope(() -> planar.chaos(gd));
        resolveAllTriggers();

        assertThat(als.canAttackDefender(gd, attacker, player1.getId())).isFalse();
        assertThat(als.canAttackDefender(gd, attacker, jace.getId())).isTrue();
    }

    @Test
    @DisplayName("Stolen creatures return to their owner even after a player planeswalks away")
    void stolenCreaturesReturnToTheirOwnerEvenAfterPlaneswalkingAway() {
        Permanent knight = addCreatureReady(player1, new YouthfulKnight());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        gd.stolenCreatures.put(knight.getId(), player2.getId());
        gd.stolenCreatures.put(bears.getId(), player2.getId());
        harness.inMutationScope(() -> {
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, knight);
            harness.getPermanentRemovalService().removePermanentToGraveyard(gd, bears);
        });
        resolveAllTriggers();
        harness.inMutationScope(() -> planar.planeswalk(gd));

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gs.advanceStep(gd);
        resolveAllTriggers();

        assertThat(countPermanents(player2, "Youthful Knight")).isEqualTo(1);
        assertThat(countPermanents(player1, "Youthful Knight")).isZero();
        assertThat(gd.playerHands.get(player2.getId())).contains(bears.getCard());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears.getCard());
    }
}
