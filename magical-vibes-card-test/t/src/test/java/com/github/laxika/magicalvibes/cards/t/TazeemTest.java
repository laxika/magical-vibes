package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Tazeem.class, Forest.class, GrizzlyBears.class})
class TazeemTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new Tazeem(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    void chaosDrawsForEachLandControlledByPlanarController() {
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        int before = gd.playerHands.get(player1.getId()).size();

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(before + 2);
    }

    @Test
    void creaturesCannotBlockWhileTazeemIsFaceUp() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        addCreatureReady(player2, new GrizzlyBears());

        prepareDeclareBlockers();

        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(attacker);
        assertThatThrownBy(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, attackerIndex))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Creatures can't block");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.BlockerDeclaration.class);
    }

    @Test
    void chaosWithNoLandsDrawsNothingEvenWithOtherPermanents() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        int before = gd.playerHands.get(player1.getId()).size();
        int opponentBefore = gd.playerHands.get(player2.getId()).size();

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(before);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentBefore);
    }

    @Test
    void chaosCountsLandsAtResolutionAndResolvesAfterPlaneLeaves() {
        harness.addToBattlefield(player1, new Forest());
        int before = gd.playerHands.get(player1.getId()).size();
        int opponentBefore = gd.playerHands.get(player2.getId()).size();

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.addToBattlefield(player1, new Forest());
        gd.planechase.faceUp.clear();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(before + 2);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentBefore);
    }

    @Test
    void restrictionAppliesToPlanarControllersCreaturesAndEndsWhenPlaneLeaves() {
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        Permanent blocker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        prepareDeclareBlockers(player2);

        assertThat(bls.getBlockingIllegalityReason(bls.createBlockLegalityContext(gd,
                gd.playerBattlefields.get(player1.getId())), blocker, attacker).map(GameText::renderPublic))
                .contains("Creatures can't block");

        gd.planechase.faceUp.clear();

        assertThat(bls.getBlockingIllegalityReason(bls.createBlockLegalityContext(gd,
                gd.playerBattlefields.get(player1.getId())), blocker, attacker)).isEmpty();
    }
}
