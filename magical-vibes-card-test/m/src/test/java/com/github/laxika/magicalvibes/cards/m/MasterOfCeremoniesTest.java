package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MasterOfCeremonies.class, GrizzlyBears.class})
class MasterOfCeremoniesTest extends BaseCardTest {

    @Test
    @DisplayName("Money makes you and that opponent each create a Treasure")
    void moneyMakesBothPlayersCreateTreasure() {
        beginChoice();

        harness.handleListChoice(player2, MasterOfCeremonies.MONEY);

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
        assertThat(countPermanents(player2, "Treasure")).isEqualTo(1);
        assertThat(countPermanents(player1, "Citizen")).isZero();
        assertThat(countPermanents(player2, "Citizen")).isZero();
    }

    @Test
    @DisplayName("Friends makes you and that opponent each create a Citizen")
    void friendsMakesBothPlayersCreateCitizens() {
        beginChoice();

        harness.handleListChoice(player2, MasterOfCeremonies.FRIENDS);

        assertThat(countPermanents(player1, "Citizen")).isEqualTo(1);
        assertThat(countPermanents(player2, "Citizen")).isEqualTo(1);
        assertThat(countPermanents(player1, "Treasure")).isZero();
        assertThat(countPermanents(player2, "Treasure")).isZero();
    }

    @Test
    @DisplayName("Secrets makes you and that opponent each draw a card")
    void secretsMakesBothPlayersDraw() {
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        beginChoice();

        harness.handleListChoice(player2, MasterOfCeremonies.SECRETS);

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Does not trigger during an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new MasterOfCeremonies());
        gd.turnNumber = 2;

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(countPermanents(player1, "Treasure")).isZero();
        assertThat(countPermanents(player2, "Treasure")).isZero();
    }

    @Test
    @DisplayName("The trigger still resolves after Master of Ceremonies left the battlefield")
    void triggerResolvesAfterSourceLeavesBattlefield() {
        harness.addToBattlefield(player1, new MasterOfCeremonies());
        gd.turnNumber = 2;
        advanceToUpkeep(player1);
        gd.playerBattlefields.get(player1.getId()).clear();
        resolveAllTriggers();

        harness.handleListChoice(player2, MasterOfCeremonies.MONEY);

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
        assertThat(countPermanents(player2, "Treasure")).isEqualTo(1);
    }

    @Test
    @DisplayName("Under another controller it triggers on their upkeep and their opponent chooses")
    void otherControllerTriggersOnTheirOwnUpkeepAndOpponentChooses() {
        harness.addToBattlefield(player2, new MasterOfCeremonies());
        gd.turnNumber = 2;
        advanceToUpkeep(player2);
        resolveAllTriggers();

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, MasterOfCeremonies.FRIENDS);

        assertThat(countPermanents(player1, "Citizen")).isEqualTo(1);
        assertThat(countPermanents(player2, "Citizen")).isEqualTo(1);
    }

    private void beginChoice() {
        harness.addToBattlefield(player1, new MasterOfCeremonies());
        gd.turnNumber = 2;
        advanceToUpkeep(player1);
        harness.passBothPriorities();

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.options())
                .containsExactlyElementsOf(List.of(MasterOfCeremonies.MONEY, MasterOfCeremonies.FRIENDS, MasterOfCeremonies.SECRETS));
    }
}
