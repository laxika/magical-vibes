package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.a.AvianChangeling;
import com.github.laxika.magicalvibes.cards.c.CribSwap;
import com.github.laxika.magicalvibes.cards.e.ElvishWarrior;
import com.github.laxika.magicalvibes.cards.t.TormodTheDesecrator;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GraveSifter.class, ElvishWarrior.class, GoblinSledder.class, AvianChangeling.class, CribSwap.class,
        TormodTheDesecrator.class})
class GraveSifterTest extends BaseCardTest {

    @Test
    @DisplayName("Each player chooses a type and then their cards before the next player chooses (CR 101.4)")
    void eachPlayerFinishesTheirChoicesBeforeTheNextPlayerChooses() {
        harness.setGraveyard(player1, List.of(new ElvishWarrior(), new ElvishWarrior(), new GoblinSledder()));
        harness.setGraveyard(player2, List.of(new GoblinSledder(), new ElvishWarrior()));
        cast();

        assertThat(typeChooser()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, "ELF");

        assertThat(cardChoice().playerId()).isEqualTo(player1.getId());
        assertThat(cardChoice().cards()).extracting(Card::getName)
                .containsExactly("Elvish Warrior", "Elvish Warrior");
        chooseOfferedCards(player1, 0);

        assertThat(typeChooser()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, "GOBLIN");
        assertThat(cardChoice().playerId()).isEqualTo(player2.getId());
        chooseOfferedCards(player2, 0);

        harness.assertInHand(player1, "Elvish Warrior");
        harness.assertInHand(player2, "Goblin Sledder");
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Elvish Warrior", "Goblin Sledder");
        assertThat(gd.playerGraveyards.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Elvish Warrior");
    }

    @Test
    @DisplayName("No card returns until every player has chosen, then they all return together")
    void nothingReturnsBeforeEveryPlayerHasChosen() {
        harness.setGraveyard(player1, List.of(new ElvishWarrior()));
        harness.setGraveyard(player2, List.of(new GoblinSledder()));
        cast();

        harness.handleListChoice(player1, "ELF");
        chooseOfferedCards(player1, 0);
        harness.handleListChoice(player2, "GOBLIN");

        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Elvish Warrior");

        chooseOfferedCards(player2, 0);

        harness.assertInHand(player1, "Elvish Warrior");
        harness.assertInHand(player2, "Goblin Sledder");
    }

    @Test
    @DisplayName("A type one player chose is not offered to another player who chose a different type")
    void eachTypeAppliesOnlyToItsChooser() {
        harness.setGraveyard(player1, List.of(new ElvishWarrior()));
        harness.setGraveyard(player2, List.of(new ElvishWarrior(), new GoblinSledder()));
        cast();

        harness.handleListChoice(player1, "ELF");
        chooseOfferedCards(player1, 0);
        harness.handleListChoice(player2, "GOBLIN");

        assertThat(cardChoice().playerId()).isEqualTo(player2.getId());
        assertThat(cardChoice().cards()).extracting(Card::getName).containsExactly("Goblin Sledder");
    }

    @Test
    @DisplayName("Changeling and kindred cards of the chosen type match, and a player may return none")
    void changelingMatchesAndReturningZeroIsAllowed() {
        harness.setGraveyard(player1, List.of(new CribSwap()));
        harness.setGraveyard(player2, List.of(new GoblinSledder(), new AvianChangeling()));
        cast();

        harness.handleListChoice(player1, "SHAPESHIFTER");
        chooseOfferedCards(player1, 0);
        harness.handleListChoice(player2, "GIANT");
        assertThat(cardChoice().cards()).extracting(Card::getName).containsExactly("Avian Changeling");
        chooseOfferedCards(player2);

        harness.assertInHand(player1, "Crib Swap");
        assertThat(gd.playerGraveyards.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Goblin Sledder", "Avian Changeling");
    }

    @Test
    @DisplayName("Returns every matching card a player chooses, a changeling and a kindred card included")
    void returnsAllChosenMatchingCards() {
        harness.setGraveyard(player1, List.of(new ElvishWarrior(), new AvianChangeling(), new CribSwap(),
                new GoblinSledder()));
        harness.setGraveyard(player2, List.of());
        cast();

        harness.handleListChoice(player1, "ELF");
        chooseOfferedCards(player1, 0, 1, 2);
        harness.handleListChoice(player2, "GIANT");

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Elvish Warrior", "Avian Changeling", "Crib Swap");
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Goblin Sledder");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("With empty graveyards each player still chooses a type and the ability finishes")
    void emptyGraveyardsStillAllowTypeChoicesAndFinishResolving() {
        harness.setGraveyard(player1, List.of());
        harness.setGraveyard(player2, List.of());
        cast();

        harness.handleListChoice(player1, "ELF");
        harness.handleListChoice(player2, "GOBLIN");

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Grave Sifter");
    }

    @Test
    @DisplayName("Cards returned together trigger a leaves-the-graveyard ability once")
    void returningMultipleCardsTriggersTormodOnlyOnce() {
        harness.addToBattlefield(player1, new TormodTheDesecrator());
        harness.setGraveyard(player1, List.of(new ElvishWarrior(), new ElvishWarrior()));
        harness.setGraveyard(player2, List.of(new GoblinSledder()));
        cast();

        harness.handleListChoice(player1, "ELF");
        chooseOfferedCards(player1, 0, 1);
        harness.handleListChoice(player2, "GOBLIN");
        chooseOfferedCards(player2, 0);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(findPermanents(player1, "Zombie")).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    private void cast() {
        harness.setHand(player1, List.of(new GraveSifter()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private UUID typeChooser() {
        return gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId();
    }

    private PendingInteraction.MultiGraveyardChoice cardChoice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
    }
}
