package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.HeadlessSimulationContext;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.ImiStatue;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.Smoke;
import com.github.laxika.magicalvibes.cards.s.StaticOrb;
import com.github.laxika.magicalvibes.cards.w.WinterOrb;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** How the AI answers an untap step several untap locks bind at once, whose caps cover different permanents. */
@DisplayName("AI answers under several untap locks")
class UntapLockAiTest extends HardAiDecisionEngineTestSupport {

    @Test
    @DisplayName("Under Winter Orb and Static Orb the AI untaps one land and one other permanent")
    void aiKeepsWithinBothOrbs() {
        HardAiDecisionEngine ai = createHardAi(player2);
        harness.addToBattlefield(player1, new WinterOrb());
        harness.addToBattlefield(player1, new StaticOrb());
        Permanent first = tapped(new Forest());
        Permanent second = tapped(new Forest());
        Permanent third = tapped(new Forest());
        Permanent petal = tapped(new LotusPetal());
        beginUntapChoice();

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        assertThat(petal.isTapped()).isFalse();
        assertThat(List.of(first, second, third)).filteredOn(land -> !land.isTapped()).hasSize(1);
    }

    @Test
    @DisplayName("An artifact creature doesn't use up the caps of both Smoke and Imi Statue")
    void aiUntapsAsManyAsOverlappingCapsAllow() {
        HardAiDecisionEngine ai = createHardAi(player2);
        harness.addToBattlefield(player1, new Smoke());
        harness.addToBattlefield(player1, new ImiStatue());
        Permanent ornithopter = tapped(new Ornithopter());
        Permanent petal = tapped(new LotusPetal());
        Permanent bears = tapped(new GrizzlyBears());
        beginUntapChoice();

        ai.handleEvent(AiDecisionKind.INTERACTION);

        assertThat(ornithopter.isTapped()).isTrue();
        assertThat(petal.isTapped()).isFalse();
        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A simulated game goes on past an untap step two orbs bind")
    void simulationKeepsWithinBothOrbs() {
        harness.addToBattlefield(player1, new WinterOrb());
        harness.addToBattlefield(player1, new StaticOrb());
        Permanent first = tapped(new Forest());
        Permanent second = tapped(new Forest());
        Permanent third = tapped(new Forest());
        Permanent petal = tapped(new LotusPetal());
        beginUntapChoice();

        HeadlessSimulationContext.getSimulator()
                .applyAction(gd, player2.getId(), new SimulationAction.PassPriority());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNull();
        assertThat(petal.isTapped()).isFalse();
        assertThat(List.of(first, second, third)).filteredOn(land -> !land.isTapped()).hasSize(1);
    }

    private Permanent tapped(Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, card);
        permanent.tap();
        return permanent;
    }

    private void beginUntapChoice() {
        pinLibrariesAndHands();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passUntilWithNoAttackers(player2, TurnStep.UNTAP);
        gd.status = GameStatus.RUNNING;
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)).isNotNull();
    }
}
