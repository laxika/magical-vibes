package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.g.GlacialWall;
import com.github.laxika.magicalvibes.cards.s.SeaSpirit;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.service.turn.StepTriggerService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Norritt.class, BalduvianBears.class, GlacialWall.class, SeaSpirit.class})
class NorrittTest extends BaseCardTest {

    private Permanent addReadyNorritt() {
        return addCreatureReady(player1, new Norritt());
    }

    private void runEndStep() {
        harness.forceStep(TurnStep.END_STEP);
        gd.interaction.clearAwaitingInput();
        harness.inMutationScope(
                () -> GameTestEngineContext.get().getBean(StepTriggerService.class).handleEndStepTriggers(gd));
        resolveAllTriggers();
    }

    @Test
    @DisplayName("First ability untaps target blue creature")
    void untapsTargetBlueCreature() {
        Permanent norritt = addReadyNorritt();
        Permanent seaSpirit = addCreatureReady(player2, new SeaSpirit());
        seaSpirit.tap();

        harness.activateAbility(player1, 0, 0, null, seaSpirit.getId());
        harness.passBothPriorities();

        assertThat(seaSpirit.isTapped()).isFalse();
        assertThat(norritt.isTapped()).isTrue();
    }

    @Test
    @DisplayName("First ability cannot target a nonblue creature")
    void cannotUntapNonblue() {
        addReadyNorritt();
        Permanent bears = addCreatureReady(player2, new BalduvianBears());
        bears.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Second ability forces target to attack this turn if able")
    void forcesTargetToAttack() {
        addReadyNorritt();
        Permanent target = addCreatureReady(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();

        declareAttackers(player2, List.of(0));

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), target.getId())).isTrue();
    }

    @Test
    @DisplayName("At end step, destroys the target if it didn't attack")
    void destroysIfDidNotAttack() {
        addReadyNorritt();
        Permanent lazy = addCreatureReady(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        harness.activateAbility(player1, 0, 1, null, lazy.getId());
        harness.passBothPriorities();

        runEndStep();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(lazy);
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("Destroys the target if it cannot legally attack")
    void destroysIfCannotAttack() {
        addReadyNorritt();
        Permanent tapped = addCreatureReady(player2, new BalduvianBears());
        tapped.tap();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        harness.activateAbility(player1, 0, 1, null, tapped.getId());
        harness.passBothPriorities();

        runEndStep();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(tapped);
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("At end step, spares the target if it attacked")
    void sparesIfAttacked() {
        addReadyNorritt();
        Permanent attacker = addCreatureReady(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        harness.activateAbility(player1, 0, 1, null, attacker.getId());
        harness.passBothPriorities();
        declareAttackers(player2, List.of(0));

        runEndStep();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(attacker);
    }

    @Test
    @DisplayName("The end-step ability triggers even if the target attacked, and checks the attack as it resolves")
    void endStepAbilityChecksTheAttackAsItResolves() {
        addReadyNorritt();
        Permanent attacker = addCreatureReady(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        harness.activateAbility(player1, 0, 1, null, attacker.getId());
        harness.passBothPriorities();
        declareAttackers(player2, List.of(0));

        harness.forceStep(TurnStep.END_STEP);
        gd.interaction.clearAwaitingInput();
        harness.inMutationScope(
                () -> GameTestEngineContext.get().getBean(StepTriggerService.class).handleEndStepTriggers(gd));

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isInstanceOf(Norritt.class));
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(attacker);
    }

    @Test
    @DisplayName("Cannot target a Wall or a creature not controlled since the turn began")
    void rejectsWallAndNewlyControlledCreature() {
        addReadyNorritt();
        Permanent wall = addCreatureReady(player2, new GlacialWall());
        Permanent fresh = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        fresh.setSummoningSick(true);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, wall.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, fresh.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a creature not controlled by the active player")
    void rejectsNonActiveController() {
        addReadyNorritt();
        Permanent own = addCreatureReady(player1, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, own.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot activate second ability after attackers are declared")
    void cannotActivateAfterAttackersDeclared() {
        addReadyNorritt();
        Permanent target = addCreatureReady(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("before attackers are declared");
    }

    @Test
    @DisplayName("Cannot activate second ability during a second combat phase")
    void cannotActivateInSecondCombat() {
        addReadyNorritt();
        Permanent target = addCreatureReady(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        PhaseFixtures.setCombatPhasesBegun(gd, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("before attackers are declared");
    }

    @Test
    @DisplayName("First ability can untap a blue Wall controlled by its controller")
    void untapsOwnBlueWall() {
        addReadyNorritt();
        Permanent wall = addCreatureReady(player1, new GlacialWall());
        wall.tap();

        harness.activateAbility(player1, 0, 0, null, wall.getId());
        harness.passBothPriorities();

        assertThat(wall.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An able target cannot be omitted from attackers")
    void cannotOmitAbleTargetFromAttackers() {
        addReadyNorritt();
        Permanent target = addCreatureReady(player2, new BalduvianBears());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> declareAttackers(player2, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Delayed destruction survives Norritt leaving the battlefield")
    void destroysNonattackerAfterNorrittLeaves() {
        Permanent norritt = addReadyNorritt();
        Permanent target = addCreatureReady(player2, new BalduvianBears());
        target.tap();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(norritt);
        gd.playerGraveyards.get(player1.getId()).add(norritt.getCard());

        runEndStep();

        harness.assertNotOnBattlefield(player2, "Balduvian Bears");
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }
}
