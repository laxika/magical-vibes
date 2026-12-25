package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.MCTSEngine;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.cards.f.Firebolt;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.StranglingSoot;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;

@Tag("scryfall")
@DisplayName("The Hard AI casts from the graveyard, exile and the top of a library")
class HardAiZoneCastTest extends ZoneCastAiTestSupport {

    @Override
    protected AiDecisionEngine createAi() {
        HardAiDecisionEngine hard = new HardAiDecisionEngine(gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService());
        hard.setMctsEngine(new MCTSEngine(HeadlessSimulationContext.getSimulator(), 42L, 25));
        return hard;
    }

    @Test
    @DisplayName("Casts the card its search chose from the graveyard before combat")
    void castsWhatItsSearchChose() {
        turnTo(TurnStep.PRECOMBAT_MAIN);
        lands(5, Mountain::new);
        Firebolt firebolt = new Firebolt();
        harness.setGraveyard(player1, List.of(firebolt));
        harness.addToBattlefield(player2, new GrizzlyBears());

        act();

        assertThat(cardsOnStack()).containsExactly(firebolt.getId());
    }

    /** Has the search choose the only cast from another zone, with {@code target} answering its targets step. */
    private void searchChooses(UUID target) {
        MCTSEngine search = Mockito.mock(MCTSEngine.class);
        Mockito.when(search.search(any(), any(), anyInt(), any())).thenAnswer(call -> {
            List<SimulationAction> actions = call.getArgument(3);
            return actions.stream().filter(SimulationAction.BeginZoneCast.class::isInstance).findFirst().orElseThrow();
        });
        Mockito.when(search.lastBestLine()).thenReturn(List.of(new SimulationAction.AnswerCastStep(CastStep.TARGETS,
                new InteractionAnswer.PermanentChosen(target))));
        ((HardAiDecisionEngine) ai).setMctsEngine(search);
        turnTo(TurnStep.PRECOMBAT_MAIN);
        lands(5, Mountain::new);
        harness.setGraveyard(player1, List.of(new Firebolt()));
    }

    @Test
    @DisplayName("Answers the cast's steps with the line its search settled on")
    void replaysTheSearchedLine() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        searchChooses(player2.getId());

        act();

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(player2.getId()));
    }

    @Test
    @DisplayName("Chooses for itself where the searched answer isn't offered")
    void choosesWhereTheLineIsNotLegal() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        searchChooses(UUID.randomUUID());

        act();

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(bears.getId()));
    }

    @Test
    @DisplayName("Without a search uses a permission that ends this turn before an equal card in hand")
    void usesAPermissionThatEndsFirst() {
        harness.setHand(player1, List.of(new HillGiant()));
        lands(4, Mountain::new);
        HillGiant thisTurn = new HillGiant();
        mayPlayFromExile(thisTurn, Duration.UNTIL_END_OF_TURN);

        assertThat(((HardAiDecisionEngine) ai).tryCastSpell(gd)).isTrue();
        answer();

        assertThat(cardsOnStack()).containsExactly(thisTurn.getId());
    }

    @Test
    @DisplayName("Plays the land in its hand that lets it cast a spell rather than one in its graveyard that doesn't")
    void playsTheLandThatEnablesASpell() {
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        Forest inGraveyard = new Forest();
        harness.setGraveyard(player1, List.of(inGraveyard));
        Mountain inHand = new Mountain();
        HillGiant giant = new HillGiant();
        harness.setHand(player1, List.of(giant, inHand));
        lands(3, Forest::new);

        act();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(giant);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(inGraveyard);
    }

    @Test
    @DisplayName("Casts removal with flashback in the opponent's combat, not in its own main phase")
    void timesAnInstantFromTheGraveyard() {
        lands(6, Mountain::new);
        StranglingSoot soot = new StranglingSoot();
        harness.setGraveyard(player1, List.of(soot));
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        act();
        assertThat(gd.stack).isEmpty();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        gd.priorityPassedBy.add(player2.getId());
        act();

        assertThat(cardsOnStack()).containsExactly(soot.getId());
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(giant.getId());
    }

    @Test
    @DisplayName("Casts an instant in its last main phase when the permission ends this turn, whatever its timing")
    void castsAnInstantBeforeItsPermissionEnds() {
        lands(1, Mountain::new);
        Shock shock = new Shock();
        mayPlayFromExile(shock, Duration.PERMANENT);
        act();
        assertThat(gd.stack).isEmpty();

        turnTo(TurnStep.POSTCOMBAT_MAIN);
        gd.grantExilePlayPermission(shock.getId(), player1.getId(), Duration.UNTIL_END_OF_TURN);
        act();
        assertThat(cardsOnStack()).containsExactly(shock.getId());
    }
}
