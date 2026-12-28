package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;

@CardUsed({GiantCaterpillar.class})
class GiantCaterpillarTest extends BaseCardTest {

    @Test
    @DisplayName("Ability sacrifices self and registers delayed Butterfly; no token yet")
    void abilityRegistersDelayedButterfly() {
        setupCaterpillar();

        harness.activateAbility(player1, 0, null, null);

        harness.assertNotOnBattlefield(player1, "Giant Caterpillar");
        harness.assertInGraveyard(player1, "Giant Caterpillar");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP)).isEmpty();

        harness.passBothPriorities();

        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP)).hasSize(1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP).getFirst().controllerId())
                .isEqualTo(player1.getId());
        harness.assertNotOnBattlefield(player1, "Butterfly");
    }

    @Test
    @DisplayName("Creates a 1/1 green Insect Butterfly with flying at next end step")
    void createsButterflyTokenAtNextEndStep() {
        setupCaterpillar();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(gd.stack).isNotEmpty();
        harness.passBothPriorities();

        Permanent token = findPermanent(player1, "Butterfly");
        assertThat(token.getCard().getType()).isEqualTo(CardType.CREATURE);
        assertThat(token.getCard().getPower()).isEqualTo(1);
        assertThat(token.getCard().getToughness()).isEqualTo(1);
        assertThat(token.getCard().getColors()).containsExactly(CardColor.GREEN);
        assertThat(token.getCard().getKeywords()).contains(Keyword.FLYING);
        assertThat(token.getCard().getSubtypes()).contains(CardSubtype.INSECT);
        assertThat(token.getCard().isToken()).isTrue();
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP)).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate without green mana")
    void cannotActivateWithoutGreenMana() {
        addCreatureReady(player1, new GiantCaterpillar());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Giant Caterpillar");
        harness.assertNotInGraveyard(player1, "Giant Caterpillar");
    }

    @Test
    @DisplayName("Can activate during an opponent's turn")
    void canActivateDuringOpponentsTurn() {
        addCreatureReady(player1, new GiantCaterpillar());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Giant Caterpillar");
        harness.assertInGraveyard(player1, "Giant Caterpillar");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP)).hasSize(1);
    }

    @Test
    @DisplayName("Creates the Butterfly at the next end step even when it is the opponent's")
    void createsButterflyAtOpponentsNextEndStep() {
        setupCaterpillar();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player2, TurnStep.END_STEP);
        assertThat(gd.stack).isNotEmpty();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Butterfly");
        harness.assertNotOnBattlefield(player2, "Butterfly");
    }

    @Test
    @DisplayName("Can sacrifice a tapped creature with summoning sickness")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent caterpillar = harness.addToBattlefieldAndReturn(player1, new GiantCaterpillar());
        caterpillar.setSummoningSick(true);
        caterpillar.tap();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Giant Caterpillar");
        harness.assertNotOnBattlefield(player1, "Butterfly");
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Butterfly")).isEqualTo(1);
    }

    @Test
    @DisplayName("Activation during the end step waits until the following turn's end step")
    void activationDuringEndStepWaitsForNextTurnsEndStep() {
        setupCaterpillar();
        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.withAutoStop(TurnStep.END_STEP, () -> {
            harness.activateAbility(player1, 0, null, null);
            harness.passBothPriorities();
        });

        harness.assertInGraveyard(player1, "Giant Caterpillar");
        harness.assertNotOnBattlefield(player1, "Butterfly");

        harness.passUntil(player2, TurnStep.END_STEP);
        harness.assertNotOnBattlefield(player1, "Butterfly");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Butterfly")).isEqualTo(1);
        harness.assertNotOnBattlefield(player2, "Butterfly");

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        assertThat(gd.stack).isEmpty();
        assertThat(countPermanents(player1, "Butterfly")).isEqualTo(1);
    }

    private void setupCaterpillar() {
        addCreatureReady(player1, new GiantCaterpillar());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player1);
    }
}
