package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HolographicDouble.class, GrizzlyBears.class, Shock.class, ThayanEvokers.class})
class HolographicDoubleTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles itself from hand, then conjures a duplicate of the creature card chosen from hand")
    void exilesItselfAndConjuresASelectedCreatureDuplicateIntoHand() {
        Card holographicDouble = new HolographicDouble();
        Card bears = new GrizzlyBears();
        Card evokers = new ThayanEvokers();
        Card shock = new Shock();
        harness.setHand(player1, List.of(holographicDouble, bears, evokers, shock));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(holographicDouble);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .extracting(Card::getId).containsExactlyInAnyOrder(bears.getId(), evokers.getId());

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Grizzly Bears", "Thayan Evokers", "Shock", "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("A lone creature card in hand is chosen without a prompt")
    void loneCreatureCardIsChosenWithoutAPrompt() {
        harness.setHand(player1, List.of(new HolographicDouble(), new GrizzlyBears(), new Shock()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Grizzly Bears", "Shock", "Grizzly Bears");
    }

    @Test
    @DisplayName("Noncreature cards in hand are not offered")
    void doesNotOfferNoncreatureCards() {
        Card holographicDouble = new HolographicDouble();
        Card shock = new Shock();
        harness.setHand(player1, List.of(holographicDouble, shock));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(shock);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(holographicDouble);
    }

    @Test
    @DisplayName("It can be activated as the last card in hand and doesn't conjure itself")
    void canActivateAsTheLastCardInHandWithoutConjuringItself() {
        Card source = new HolographicDouble();
        harness.setHand(player1, List.of(source));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(source);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The blue cost can't be paid with red mana")
    void cannotPayTheBlueCostWithRedMana() {
        Card source = new HolographicDouble();
        harness.setHand(player1, List.of(source));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(source);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A conjured duplicate keeps the hand ability")
    void conjuredDuplicateRetainsItsHandAbility() {
        Card source = new HolographicDouble();
        Card original = new HolographicDouble();
        harness.setHand(player1, List.of(source, original));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2).contains(original);
        Card duplicate = gd.playerHands.get(player1.getId()).stream()
                .filter(card -> !card.getId().equals(original.getId()))
                .findFirst().orElseThrow();
        int duplicateIndex = gd.playerHands.get(player1.getId()).indexOf(duplicate);

        harness.activateHandAbility(player1, duplicateIndex, null);

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(source, duplicate);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(original);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2).contains(original);
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .doesNotHaveDuplicates();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Conjuring the duplicate triggers conjure abilities")
    void conjuringTheDuplicateTriggersConjureAbilities() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        harness.setHand(player1, List.of(new HolographicDouble(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The log doesn't name the hand card chosen or its duplicate")
    void logNamesNoChosenHandCard() {
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new HolographicDouble(), bears, new ThayanEvokers(), new Shock()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Grizzly Bears"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                player1.getUsername() + " conjures a card into their hand."));
    }
}
