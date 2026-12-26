package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.interaction.AiInteractionStrategies;
import com.github.laxika.magicalvibes.ai.interaction.AiInteractionContext;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.cards.w.WintersChill;
import com.github.laxika.magicalvibes.cards.w.WhirlwindDenial;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredIsland;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.f.ForbiddenRitual;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.t.TormentOfScarabs;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** How the AI answers an "unless" payment that can be made in more than one way, and one for a spell. */
@DisplayName("AI answers to an unless payment")
class UnlessAlternativeRansomAiTest extends HardAiDecisionEngineTestSupport {

    @Test
    @DisplayName("Torment of Scarabs: the hard AI keeps its Serra Angel and discards a card instead")
    void hardAiPicksTheWayWorthMost() {
        HardAiDecisionEngine ai = createHardAi(player2);
        Permanent curse = harness.addToBattlefieldAndReturn(player1, new TormentOfScarabs());
        curse.setAttachedTo(player2.getId());
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.setLife(player2, 20);

        if (!player2.getId().equals(gd.activePlayerId)) {
            harness.beginLaterTurn();
        }
        harness.performUntapStep(player2);
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
        harness.passBothPriorities();
        gd.status = GameStatus.RUNNING;
        answerEverything(ai);

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Serra Angel"));
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Winter's Chill: the hard AI taps its lands and pays {2} for its attacking Serra Angel")
    void hardAiTapsForTheWayItPicks() {
        HardAiDecisionEngine ai = createHardAi(player2);
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player1, new SnowCoveredIsland());
        harness.setHand(player2, List.of());
        angel.setSummoningSick(false);
        angel.setAttacking(true);
        angel.setAttackTarget(player1.getId());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player1, List.of(new WintersChill()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castInstantForX(player1, 0, 1, List.of(angel.getId()));
        harness.passBothPriorities();
        gd.status = GameStatus.RUNNING;
        assertThat(harness.optionLabels(player2)).containsExactly("Pay {2}", "Pay {1}", "Don't pay");

        answerEverything(ai);

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Plains"))
                .allMatch(Permanent::isTapped);
        assertThat(DelayedPermanentMoves.waiting(gd)).isEmpty();
    }

    @Test
    @DisplayName("Whirlwind Denial: the hard AI pays {4} to keep its Serra Angel spell")
    void hardAiPaysForItsSpell() {
        HardAiDecisionEngine ai = createHardAi(player2);
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player2, new Plains());
        }
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new SerraAngel()));
        harness.addMana(player2, ManaColor.WHITE, 5);
        harness.castCreature(player2, 0);
        harness.setHand(player1, List.of(new WhirlwindDenial()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.passPriority(player2);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        gd.status = GameStatus.RUNNING;
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();

        answerEverything(ai);

        assertThat(gd.stack).singleElement()
                .satisfies(spell -> assertThat(spell.getCard().getName()).isEqualTo("Serra Angel"));
        assertThat(gd.playerBattlefields.get(player2.getId())).allMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Forbidden Ritual: the easy AI doesn't sacrifice its whole board to repeat the process")
    void easyAiDoesNotRepeatAnyNumberOfTimes() throws Exception {
        harness.addToBattlefield(player2, new SerraAngel());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new Plains());
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new ForbiddenRitual()));
        harness.addMana(player2, ManaColor.BLACK, 4);
        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(harness.getPermanentId(player2, "Plains")));
        gd.status = GameStatus.RUNNING;
        PendingInteraction.MayAbilityChoice asked =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        AiGameActions gameActions = mock(AiGameActions.class);

        AiInteractionStrategies.forInteraction(asked).answer(asked, new AiInteractionContext(gd, gd.id,
                player2.getId(), harness.getGameQueryService(), gameActions));

        verify(gameActions).answerInteraction(new InteractionAnswer.MayAbilityChosen(false));
    }

    private void answerEverything(HardAiDecisionEngine ai) {
        for (int answers = 0; answers < 5 && gd.interaction.activeInteraction() != null; answers++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
    }
}
