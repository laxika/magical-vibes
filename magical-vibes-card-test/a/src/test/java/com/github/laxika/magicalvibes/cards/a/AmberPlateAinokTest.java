package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({AmberPlateAinok.class, ActOfAggression.class, Shock.class})
class AmberPlateAinokTest extends BaseCardTest {

    @Test
    @DisplayName("A tapped Amber-Plate Ainok endures with a +1/+1 counter in the second main phase")
    void tappedAinokEnduresWithCounter() {
        Permanent ainok = addAinokReady(player1);
        ainok.tap();

        advanceToPostcombatMain(player1);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Put 1 +1/+1 counter on this permanent");

        assertThat(ainok.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
    }

    @Test
    @DisplayName("A tapped Amber-Plate Ainok can endure by creating a Spirit")
    void tappedAinokEnduresWithSpirit() {
        addAinokReady(player1).tap();

        advanceToPostcombatMain(player1);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Create a 1/1 white Spirit creature token");

        assertThat(findPermanents(player1, "Spirit")).hasSize(1);
    }

    @Test
    @DisplayName("An untapped Amber-Plate Ainok does not endure")
    void untappedAinokDoesNotEndure() {
        addAinokReady(player1);

        advanceToPostcombatMain(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Double team conjures a copy without double team")
    void doubleTeamConjuresCopy() {
        Permanent ainok = addAinokReady(player1);

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, ainok, Keyword.DOUBLE_TEAM)).isFalse();
        Card copy = gd.playerHands.get(player1.getId()).stream()
                .filter(card -> card.getName().equals("Amber-Plate Ainok"))
                .findFirst()
                .orElseThrow();
        assertThat(copy.getKeywords()).doesNotContain(Keyword.DOUBLE_TEAM);
    }

    @Test
    @DisplayName("A tapped Amber-Plate Ainok does not endure in an opponent's second main phase")
    void doesNotEndureInOpponentsSecondMainPhase() {
        addAinokReady(player1).tap();

        advanceToPostcombatMain(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed({AmberPlateAinok.class, ActOfAggression.class})
    @DisplayName("Amber-Plate Ainok does not endure if it was untapped before the trigger resolves")
    void doesNotEndureWhenUntappedInResponse() {
        Permanent ainok = putTriggerOnStackAndSteal();
        assertThat(ainok.isTapped()).isFalse();

        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(ainok.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
        assertThat(findPermanents(player2, "Spirit")).isEmpty();
    }

    @Test
    @CardUsed({AmberPlateAinok.class, ActOfAggression.class})
    @DisplayName("The player who gained control of Amber-Plate Ainok makes the endure choice and creates the Spirit")
    void newControllerChoosesHowItEndures() {
        Permanent ainok = putTriggerOnStackAndSteal();
        ainok.tap();

        resolveAllTriggers();
        harness.handleListChoice(player2, "Create a 1/1 white Spirit creature token");

        assertThat(findPermanents(player2, "Spirit")).hasSize(1);
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
    }

    @Test
    @CardUsed({AmberPlateAinok.class, Shock.class})
    @DisplayName("A Spirit is created without a choice if the tapped Amber-Plate Ainok died before the trigger resolves")
    void createsSpiritWhenAinokDiedInResponse() {
        Permanent ainok = addAinokReady(player1);
        ainok.tap();
        advanceToPostcombatMain(player1);
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, ainok.getId());
        harness.assertInGraveyard(player1, "Amber-Plate Ainok");
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(findPermanents(player1, "Spirit")).hasSize(1);
        assertThat(findPermanents(player2, "Spirit")).isEmpty();
    }

    @Test
    @CardUsed({AmberPlateAinok.class, ActOfAggression.class, Shock.class})
    @DisplayName("The player who last controlled Amber-Plate Ainok creates the Spirit when it was stolen and died before the trigger resolves")
    void lastControllerCreatesSpiritAfterAinokWasStolenAndDied() {
        Permanent ainok = putTriggerOnStackAndSteal();
        ainok.tap();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, ainok.getId());
        harness.assertInGraveyard(player1, "Amber-Plate Ainok");
        resolveAllTriggers();

        assertThat(findPermanents(player2, "Spirit")).hasSize(1);
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
    }

    /** Leaves player1's endure trigger on the stack under a resolved Act of Aggression, which untaps the Ainok. */
    private Permanent putTriggerOnStackAndSteal() {
        Permanent ainok = addAinokReady(player1);
        ainok.tap();
        advanceToPostcombatMain(player1);
        assertThat(gd.stack).hasSize(1);
        harness.setHand(player2, List.of(new ActOfAggression()));
        harness.addMana(player2, ManaColor.RED, 5);

        harness.castAndResolveInstant(player2, 0, ainok.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(ainok);
        assertThat(gd.stack).hasSize(1);
        return ainok;
    }

    private Permanent addAinokReady(Player player) {
        return addCreatureReady(player, new AmberPlateAinok());
    }

    private void advanceToPostcombatMain(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        assertThat(gd.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
    }
}
