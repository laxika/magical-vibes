package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchfiendOfDespair.class, FountainOfYouth.class, Shock.class, Unsummon.class})
class ArchfiendOfDespairTest extends BaseCardTest {

    @Test
    @DisplayName("Opponents can't gain life")
    void preventsOpponentLifeGain() {
        harness.addToBattlefield(player1, new ArchfiendOfDespair());
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.setLife(player2, 20);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Controller can gain life")
    void allowsControllerLifeGain() {
        harness.addToBattlefield(player1, new ArchfiendOfDespair());
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("At end step, each opponent loses life equal to life lost this turn")
    void losesLifeEqualToLifeLostThisTurn() {
        harness.addToBattlefield(player1, new ArchfiendOfDespair());
        harness.setLife(player2, 20);

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);

        resolveEndStep(player1);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(16);
    }

    @Test
    @DisplayName("Triggers at the beginning of an opponent's end step")
    void triggersDuringOpponentsEndStep() {
        harness.addToBattlefield(player1, new ArchfiendOfDespair());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        resolveEndStep(player2);

        harness.assertLife(player2, 16);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Life lost by the controller makes neither player lose more life")
    void doesNotMakeControllerLoseLife() {
        harness.addToBattlefield(player1, new ArchfiendOfDespair());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player1.getId());

        resolveEndStep(player1);

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Counts life lost before it entered and ignores life gained")
    void countsLifeLostBeforeEnteringAndDoesNotSubtractLifeGained() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.addToBattlefield(player2, new FountainOfYouth());
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        harness.assertLife(player2, 19);
        harness.addToBattlefield(player1, new ArchfiendOfDespair());

        resolveEndStep(player1);

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("A second Archfiend's trigger also counts the life lost to the first one's")
    void multipleArchfiendsCountLifeLostToEarlierTrigger() {
        harness.addToBattlefield(player1, new ArchfiendOfDespair());
        harness.addToBattlefield(player1, new ArchfiendOfDespair());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());

        resolveEndStep(player1);

        harness.assertLife(player2, 12);
    }

    @Test
    @DisplayName("Triggers with no life lost yet and counts life lost in response")
    void countsLifeLostInResponseEvenWhenNoneWasLostAtTriggerTime() {
        harness.addToBattlefield(player1, new ArchfiendOfDespair());
        harness.setLife(player2, 20);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("An opponent who lost no life this turn loses none at the end step")
    void noLifeLostMeansNoAdditionalLifeLoss() {
        harness.addToBattlefield(player1, new ArchfiendOfDespair());
        harness.setLife(player2, 20);

        resolveEndStep(player1);

        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Counts life lost to combat damage")
    void countsLifeLostToCombatDamage() {
        addCreatureReady(player1, new ArchfiendOfDespair());
        harness.setLife(player2, 20);

        declareAttackers(List.of(0));
        resolveCombat();
        harness.assertLife(player2, 14);

        resolveEndStep(player1);

        harness.assertLife(player2, 8);
    }

    @Test
    @DisplayName("Its trigger still resolves after it leaves the battlefield")
    @CardUsed({ArchfiendOfDespair.class, Shock.class, Unsummon.class})
    void triggerResolvesAfterLeavingBattlefield() {
        Permanent archfiend = addCreatureReady(player1, new ArchfiendOfDespair());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, archfiend.getId());
        harness.assertNotOnBattlefield(player1, "Archfiend of Despair");
        harness.assertLife(player2, 18);
        resolveAllTriggers();

        harness.assertLife(player2, 16);
    }

    private void resolveEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
        resolveAllTriggers();
    }
}
