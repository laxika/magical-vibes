package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.w.WurmsTooth;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({OodSphere.class, GrizzlyBears.class, WurmsTooth.class})
class OodSphereTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new OodSphere(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    void grantsConvokeToNoncreatureSpellsCastByAnyPlayer() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new WurmsTooth()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        gs.playCard(gd, player2, CastRequest.forCard(0).convokeCreatureIds(List.of(creature.getId()))
                .build());

        assertThat(creature.isTapped()).isTrue();
    }

    @Test
    void chaosGoadsAnOpposingCreatureAndPreventsItFromTapping() {
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        resolveChaosTarget(target);

        assertThat(gqs.isGoaded(gd, target)).isTrue();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.tapPermanent(player2,
                gd.playerBattlefields.get(player2.getId()).indexOf(target)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    void restrictedCreatureMayTapWhenDeclaredAsAttacker() {
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        resolveChaosTarget(target);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () ->
                gs.declareAttackers(gd, player2, List.of(0), Map.of(0, player1.getId())));

        assertThat(target.isAttacking()).isTrue();
        assertThat(target.isTapped()).isTrue();
    }

    private void resolveChaosTarget(Permanent target) {
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(target.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
    }
}
