package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.FuryCharm;
import com.github.laxika.magicalvibes.cards.k.KavuPredator;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ShroudedLore.class, KavuPredator.class, FuryCharm.class})
class ShroudedLoreTest extends BaseCardTest {

    private void castShroudedLore(ShroudedLore spell, int extraBlackMana) {
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);

        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLACK, 1 + extraBlackMana);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    /** The opponent is asked to choose among exactly these cards of the caster's graveyard. */
    private void assertOpponentChoosesAmong(Card... cards) {
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cards()).containsExactlyInAnyOrder(cards);
    }

    private void opponentChooses(Card card) {
        harness.handleMultipleCardsChosen(player2, List.of(card.getId()));
    }

    @Test
    @DisplayName("Opponent chooses from the caster's graveyard; declining the {B} returns that card")
    void declineReturnsTheChosenCard() {
        Card chosenCard = new KavuPredator();
        Card otherCard = new FuryCharm();
        ShroudedLore spell = new ShroudedLore();
        harness.setGraveyard(player1, List.of(chosenCard, otherCard));

        castShroudedLore(spell, 1);

        assertOpponentChoosesAmong(chosenCard, otherCard);

        opponentChooses(chosenCard);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).contains(chosenCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(otherCard, spell);
    }

    @Test
    @DisplayName("Paying {B} repeats the process and excludes already-chosen cards")
    void payingRepeatsAndExcludesChosenCards() {
        Card firstCard = new KavuPredator();
        Card secondCard = new FuryCharm();
        ShroudedLore spell = new ShroudedLore();
        Card thirdCard = new KavuPredator();
        harness.setGraveyard(player1, List.of(firstCard, secondCard, thirdCard));

        castShroudedLore(spell, 2);

        opponentChooses(firstCard);
        harness.handleMayAbilityChosen(player1, true);

        assertOpponentChoosesAmong(secondCard, thirdCard);

        opponentChooses(secondCard);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).contains(secondCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(firstCard, thirdCard, spell);
    }

    @Test
    @DisplayName("No payment is offered when the caster can't afford {B}")
    void noPaymentPromptWithoutMana() {
        Card chosenCard = new KavuPredator();
        Card otherCard = new FuryCharm();
        ShroudedLore spell = new ShroudedLore();
        harness.setGraveyard(player1, List.of(chosenCard, otherCard));

        castShroudedLore(spell, 0);

        opponentChooses(chosenCard);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).contains(chosenCard);
    }

    @Test
    @DisplayName("Paying with no unchosen cards skips the choice and offers payment again")
    void payingWithNoUnchosenCardsOffersPaymentAgain() {
        Card onlyCard = new KavuPredator();
        ShroudedLore spell = new ShroudedLore();
        harness.setGraveyard(player1, List.of(onlyCard));

        castShroudedLore(spell, 2);

        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.MayAbilityChoice payment =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(payment).isNotNull();
        assertThat(payment.playerId()).isEqualTo(player1.getId());

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(onlyCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spell);
    }

    @Test
    @DisplayName("An empty graveyard skips the card choice but still offers payment")
    void emptyGraveyardStillOffersPayment() {
        ShroudedLore spell = new ShroudedLore();
        harness.setGraveyard(player1, List.of());

        castShroudedLore(spell, 1);

        PendingInteraction.MayAbilityChoice payment =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(payment).isNotNull();
        assertThat(payment.playerId()).isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spell);
    }

    @Test
    @DisplayName("Shrouded Lore can't target its own controller")
    void cannotTargetSelf() {
        harness.setGraveyard(player1, List.of(new KavuPredator()));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new ShroudedLore()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Spending the last black mana returns the newly chosen card without another prompt")
    void paymentExhaustionReturnsLastChoice() {
        Card firstCard = new KavuPredator();
        Card secondCard = new KavuPredator();
        ShroudedLore spell = new ShroudedLore();
        harness.setGraveyard(player1, List.of(firstCard, secondCard));

        castShroudedLore(spell, 1);
        opponentChooses(firstCard);
        harness.handleMayAbilityChosen(player1, true);


        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(secondCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(firstCard, spell);
    }

    @Test
    @DisplayName("A separate Shrouded Lore can choose a card chosen by an earlier copy")
    void separateCastsHaveIndependentChoiceHistory() {
        Card firstCard = new KavuPredator();
        Card secondCard = new FuryCharm();
        ShroudedLore firstSpell = new ShroudedLore();
        harness.setGraveyard(player1, List.of(firstCard, secondCard));

        castShroudedLore(firstSpell, 1);
        opponentChooses(firstCard);
        harness.handleMayAbilityChosen(player1, true);

        ShroudedLore secondSpell = new ShroudedLore();
        castShroudedLore(secondSpell, 0);

        assertOpponentChoosesAmong(firstCard, firstSpell);
        opponentChooses(firstCard);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(firstSpell, secondSpell);
    }
}
