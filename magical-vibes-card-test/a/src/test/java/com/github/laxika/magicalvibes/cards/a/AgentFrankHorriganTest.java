package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.cards.g.GenerousPatron;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.s.SakashimasStudent;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AgentFrankHorrigan.class, CorpsejackMenace.class, GenerousPatron.class, GrizzlyBears.class,
        HardenedScales.class, SakashimasStudent.class, VorinclexMonstrousRaider.class})
class AgentFrankHorriganTest extends BaseCardTest {

    @Test
    @DisplayName("Agent Frank Horrigan has indestructible after attacking this turn")
    void hasIndestructibleAfterAttacking() {
        Permanent horrigan = addCreatureReady(player1, new AgentFrankHorrigan());

        assertThat(gqs.hasKeyword(gd, horrigan, Keyword.INDESTRUCTIBLE)).isFalse();

        declareAttackers(List.of(0));

        assertThat(gqs.hasKeyword(gd, horrigan, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Agent Frank Horrigan proliferates twice when it enters")
    void proliferatesTwiceWhenEntering() {
        Permanent bears = addCreatureWithCounter();
        castHorrigan();

        resolveAllTriggers();
        proliferateOn(bears);
        proliferateOn(bears);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Agent Frank Horrigan proliferates twice when it attacks")
    void proliferatesTwiceWhenAttacking() {
        Permanent horrigan = addCreatureReady(player1, new AgentFrankHorrigan());
        Permanent bears = addCreatureWithCounter();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        proliferateOn(bears);
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> proliferateOn(bears));

        assertThat(horrigan.isAttacking()).isTrue();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Indestructible persists after combat and expires on the next turn")
    void indestructibleLastsOnlyForTheTurnItAttacked() {
        Permanent horrigan = addCreatureReady(player1, new AgentFrankHorrigan());
        declareAttackers(List.of(0));
        resolveAllTriggers();

        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(horrigan.isAttacking()).isFalse();
        assertThat(gqs.hasKeyword(gd, horrigan, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.passUntil(player2, TurnStep.UPKEEP);
        assertThat(gqs.hasKeyword(gd, horrigan, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Entering finishes after two independent proliferate choices")
    void enteringFinishesAfterTwoIndependentChoices() {
        Permanent opponent = addCreatureReady(player2, new AgentFrankHorrigan());
        opponent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        castHorrigan();
        resolveAllTriggers();

        harness.handleMultiplePermanentsChosen(player1, List.of());
        assertThat(opponent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> proliferateOn(opponent));

        assertThat(opponent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Attacking proliferates every existing player counter kind exactly twice")
    void attackingProliferatesPlayerCountersExactlyTwice() {
        addCreatureReady(player1, new AgentFrankHorrigan());
        gd.playerPoisonCounters.put(player2.getId(), 1);
        gd.playerRadCounters.put(player2.getId(), 2);
        declareAttackers(List.of(0));
        resolveAllTriggers();

        harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId()));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> harness.handleMultiplePermanentsChosen(player1, List.of(player2.getId())));

        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(3);
        assertThat(gd.playerRadCounters.get(player2.getId())).isEqualTo(4);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @DisplayName("Entering with no counters available completes without a choice")
    void enteringWithNoCountersCompletes() {
        castHorrigan();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Agent Frank Horrigan");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({AgentFrankHorrigan.class, GrizzlyBears.class, SakashimasStudent.class})
    @DisplayName("A copy of Agent Frank Horrigan that enters attacking hasn't attacked and isn't indestructible")
    void enteringAttackingDoesNotGiveIndestructible() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent original = addCreatureReady(player2, new AgentFrankHorrigan());
        original.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        declareAttackers(List.of(0));
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        SakashimasStudent studentCard = new SakashimasStudent();
        harness.setHand(player1, List.of(studentCard));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateHandAbility(player1, 0, attacker.getId());
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());
        // The copied enters ability stops at its proliferate choice, still in the declare blockers step.
        resolveAllTriggers();

        Permanent copy = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard() == studentCard)
                .findFirst()
                .orElseThrow();
        assertThat(copy.getCard().getName()).isEqualTo("Agent Frank Horrigan");
        assertThat(copy.isAttacking()).isTrue();
        assertThat(gqs.hasKeyword(gd, copy, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @CardUsed({AgentFrankHorrigan.class, GenerousPatron.class, GrizzlyBears.class})
    @DisplayName("Proliferating a creature an opponent controls triggers Generous Patron")
    void proliferatingTriggersCountersPutOnCreatureAbility() {
        addCreatureReady(player1, new GenerousPatron());
        Permanent opposingBears = addCreatureReady(player2, new GrizzlyBears());
        opposingBears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        castHorrigan();
        resolveAllTriggers();

        proliferateOn(opposingBears);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            harness.handleMultiplePermanentsChosen(player1, List.of());
            resolveAllTriggers();
        });

        assertThat(opposingBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed({AgentFrankHorrigan.class, GrizzlyBears.class, VorinclexMonstrousRaider.class})
    @DisplayName("Its controller's Vorinclex doubles the counters proliferated onto an opponent's creature")
    void proliferatingPlayerPutsTheCounters() {
        addCreatureReady(player1, new VorinclexMonstrousRaider());
        Permanent opposingBears = addCreatureReady(player2, new GrizzlyBears());
        opposingBears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        castHorrigan();
        resolveAllTriggers();

        proliferateOn(opposingBears);

        assertThat(opposingBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @CardUsed({AgentFrankHorrigan.class, CorpsejackMenace.class, GrizzlyBears.class, HardenedScales.class})
    @DisplayName("The creature's controller chooses the order of Hardened Scales and Corpsejack Menace when proliferating")
    void controllerChoosesReplacementOrderWhenProliferating() {
        harness.addToBattlefield(player1, new HardenedScales());
        addCreatureReady(player1, new CorpsejackMenace());
        Permanent bears = addCreatureWithCounter();
        castHorrigan();
        resolveAllTriggers();

        proliferateOn(bears);

        // No counter is put until the order is chosen: it decides between three and four more counters.
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private Permanent addCreatureWithCounter() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        return bears;
    }

    private void castHorrigan() {
        harness.castFromHand(player1, new AgentFrankHorrigan(), "{5}{B}{G}");
    }

    private void proliferateOn(Permanent permanent) {
        harness.handleMultiplePermanentsChosen(player1, List.of(permanent.getId()));
    }
}
