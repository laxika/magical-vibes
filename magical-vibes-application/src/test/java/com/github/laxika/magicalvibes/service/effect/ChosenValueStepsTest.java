package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseColorAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseNumberAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtRandomEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect.ChooseOneOption;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.EnteringCreaturePowerBranchEffect;
import com.github.laxika.magicalvibes.model.effect.EnteringCreatureSourcePowerBranchEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.filter.PermanentHasChosenSpellColorPredicate;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A value chosen while something resolves is asked once, kept on its entry, and read by the steps after the question. */
@CardUsed({AirElemental.class, GrizzlyBears.class, HillGiant.class})
class ChosenValueStepsTest extends BaseCardTest {

    private static final CardEffect CHOOSE_COLOR = new ChooseColorAtResolutionEffect();
    private static final CardEffect BOOST_THAT_COLOR =
            BoostEffect.allCreatures(2, 2, new PermanentHasChosenSpellColorPredicate());

    private Permanent bears;
    private Permanent giant;

    @BeforeEach
    void creatures() {
        harness.forceActivePlayer(player1);
        bears = addCreatureReady(player1, new GrizzlyBears());
        giant = addCreatureReady(player1, new HillGiant());
    }

    /** Resolves an ability of player 1's Hill Giant, triggered by the Grizzly Bears, with {@code effects}. */
    private StackEntry resolve(CardEffect... effects) {
        StackEntry entry = TestStackDoor.triggered(giant.getCard(), player1.getId(), "Test ability",
                new ArrayList<>(List.of(effects)), null, giant.getId());
        entry.setTriggeringPermanentId(bears.getId());
        gd.stack.add(entry);
        harness.passBothPriorities();
        return entry;
    }

    private void assertAskedThenBoostsGreenOnce() {
        assertThat(gqs.getEffectivePower(gd, bears)).as("nothing happens before the answer").isEqualTo(2);
        harness.handleListChoice(player1, "GREEN");
        assertThat(gd.interaction.activeInteraction()).as("asked once").isNull();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, giant)).isEqualTo(3);
    }

    @Test
    @DisplayName("A mode chosen at random asks first and does the rest after the answer")
    void randomMode() {
        resolve(new ChooseOneAtRandomEffect(List.of(
                new ChooseOneOption("Boost", List.of(CHOOSE_COLOR, BOOST_THAT_COLOR)))));

        assertAskedThenBoostsGreenOnce();
    }

    @Test
    @DisplayName("The branch for the entering creature's power asks first and does the rest after the answer")
    void enteringCreaturePowerBranch() {
        resolve(new EnteringCreaturePowerBranchEffect(3, new DrawCardEffect(1),
                SequenceEffect.of(CHOOSE_COLOR, BOOST_THAT_COLOR)));

        assertAskedThenBoostsGreenOnce();
    }

    @Test
    @DisplayName("The branch for the entering creature's power against the source's asks first and does the rest after the answer")
    void enteringCreatureSourcePowerBranch() {
        resolve(new EnteringCreatureSourcePowerBranchEffect(
                new DrawCardEffect(1), SequenceEffect.of(CHOOSE_COLOR, BOOST_THAT_COLOR)));

        assertAskedThenBoostsGreenOnce();
    }

    @Test
    @DisplayName("An \"if\" around a question and what follows it asks first and does the rest after the answer")
    void conditional() {
        resolve(new ConditionalEffect(Conditions.xAtLeast(0), SequenceEffect.of(CHOOSE_COLOR, BOOST_THAT_COLOR)));

        assertAskedThenBoostsGreenOnce();
    }

    @Test
    @DisplayName("A \"you may\" around a question and what follows it asks once and does the rest after the answer")
    void may() {
        resolve(new MayEffect(SequenceEffect.of(CHOOSE_COLOR, BOOST_THAT_COLOR), "Boost?"));
        harness.handleMayAbilityChosen(player1, true);

        assertAskedThenBoostsGreenOnce();
    }

    @Test
    @DisplayName("A \"you may\" around a question alone asks it once")
    void mayOfTheQuestionAlone() {
        resolve(new MayEffect(CHOOSE_COLOR, "Choose?"), BOOST_THAT_COLOR);
        harness.handleMayAbilityChosen(player1, true);

        assertAskedThenBoostsGreenOnce();
    }

    @Test
    @DisplayName("A number without an upper bound becomes X for the next step and is asked once")
    void unboundedNumber() {
        resolve(new ChooseNumberAtResolutionEffect(Integer.MAX_VALUE), new GainLifeEffect(new XValue()));
        harness.handleXValueChosen(player1, 7);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertLife(player1, 27);
        assertThat(gd.chosenXValue).as("nothing is left for a later question").isNull();
    }

    @Test
    @DisplayName("A game copied at the question and the game itself go on with their own answers")
    void copiedGameKeepsItsOwnAnswer() {
        resolve(CHOOSE_COLOR, BOOST_THAT_COLOR);
        GameData copy = gd.simulationCopy();

        gs.handleInteractionAnswer(copy, player1, new InteractionAnswer.ListChoiceMade("RED"));
        assertAskedThenBoostsGreenOnce();

        assertThat(gqs.getEffectivePower(copy, gqs.findPermanentById(copy, bears.getId()))).isEqualTo(2);
        assertThat(gqs.getEffectivePower(copy, gqs.findPermanentById(copy, giant.getId()))).isEqualTo(5);
    }

    @Test
    @DisplayName("A color chosen in a resolution nested in a parked one isn't the parked one's")
    void nestedAnswerStaysWithTheNestedResolution() {
        StackEntry outer = resolve(CHOOSE_COLOR, new ChooseNumberAtResolutionEffect(3), BOOST_THAT_COLOR);
        harness.handleListChoice(player1, "GREEN");
        StackEntry nested = TestStackDoor.triggered(giant.getCard(), player1.getId(), "Nested ability",
                new ArrayList<>(List.of(CHOOSE_COLOR)), null, giant.getId());
        PendingInteraction outerQuestion = gd.interaction.activeInteraction();
        gd.interaction.clearAwaitingInput();
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(EffectResolutionService.class)
                .resolveNestedInParkedResolution(gd, nested));

        assertThat(outerQuestion).isNotNull();
        harness.handleListChoice(player1, "RED");

        assertThat(nested.chosenColor()).isEqualTo(CardColor.RED);
        assertThat(outer.chosenColor()).isEqualTo(CardColor.GREEN);
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, giant)).isEqualTo(3);
    }
}
