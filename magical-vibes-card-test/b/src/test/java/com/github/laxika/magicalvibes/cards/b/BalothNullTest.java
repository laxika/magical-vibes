package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalothNull.class, Forest.class, GrizzlyBears.class, GroundSeal.class})
class BalothNullTest extends BaseCardTest {

    @Test
    @DisplayName("ETB prompts to return up to two creature cards from the graveyard")
    void etbPromptsForCreatures() {
        Card firstCreature = new GrizzlyBears();
        Card secondCreature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(firstCreature, secondCreature));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(firstCreature.getId(), secondCreature.getId());
    }

    @Test
    @DisplayName("Returning two creature cards puts both in hand")
    void returnsTwoCreaturesToHand() {
        Card firstCreature = new GrizzlyBears();
        Card secondCreature = new GrizzlyBears();
        Card nonCreature = new Forest();
        harness.setGraveyard(player1, List.of(firstCreature, secondCreature, nonCreature));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();

        List<UUID> targets = new ArrayList<>(
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds());
        harness.handleMultipleCardsChosen(player1, targets);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(firstCreature, secondCreature);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(nonCreature);
    }

    @Test
    @DisplayName("Only creature cards are valid targets")
    void onlyCreaturesAreValidTargets() {
        Card nonCreature = new Forest();
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(nonCreature, creature));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)
                .validCardIds()).containsExactly(creature.getId());
    }

    @Test
    @DisplayName("Choosing zero targets returns nothing")
    void choosingZeroReturnsNothing() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();

        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(creature);
    }

    @Test
    @DisplayName("No creature cards in the graveyard creates no prompt")
    void noCreaturesNoPrompt() {
        Card forest = new Forest();
        harness.setGraveyard(player1, List.of(forest));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest);
    }

    @Test
    @DisplayName("Choosing one of several creatures returns only the selected card")
    void returnsOnlyOneSelectedCreature() {
        Card selected = new BalothNull();
        Card unselected = new BalothNull();
        harness.setGraveyard(player1, List.of(selected, unselected));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();
        harness.handleMultipleCardsChosen(player1, List.of(selected.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(selected);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(unselected);
    }

    @Test
    @DisplayName("Opponent's creature cards are excluded from the target choice")
    void excludesOpponentsGraveyard() {
        Card ownCreature = new BalothNull();
        Card opposingCreature = new BalothNull();
        harness.setGraveyard(player1, List.of(ownCreature));
        harness.setGraveyard(player2, List.of(opposingCreature));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)
                .validCardIds()).containsExactly(ownCreature.getId());
        harness.handleMultipleCardsChosen(player1, List.of(ownCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ownCreature);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opposingCreature);
    }

    @Test
    @DisplayName("The remaining legal target returns when another target leaves the graveyard")
    void returnsRemainingLegalTarget() {
        Card removedCreature = new BalothNull();
        Card remainingCreature = new BalothNull();
        harness.setGraveyard(player1, List.of(removedCreature, remainingCreature));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();
        harness.handleMultipleCardsChosen(player1,
                List.of(removedCreature.getId(), remainingCreature.getId()));
        harness.setGraveyard(player1, List.of(remainingCreature));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(remainingCreature);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("With three creature cards in the graveyard, no more than two can be targeted")
    void cannotTargetThreeCreatures() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(first, second, third));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(first.getId(), second.getId(), third.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), third.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(first, third);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(second);
    }

    @Test
    @DisplayName("Doesn't return a targeted card that left the graveyard and came back before resolution")
    void doesNotReturnATargetThatLeftAndCameBack() {
        Card stayed = new GrizzlyBears();
        Card cameBack = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(stayed, cameBack));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();
        harness.handleMultipleCardsChosen(player1, List.of(stayed.getId(), cameBack.getId()));
        gd.markGraveyardExit(cameBack.getId());
        gd.markGraveyardEntry(cameBack);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(stayed);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(cameBack);
    }

    @Test
    @CardUsed({BalothNull.class, GrizzlyBears.class, GroundSeal.class})
    @DisplayName("Offers no targets while cards in graveyards can't be targeted")
    void offersNoTargetsUnderGroundSeal() {
        Card creature = new GrizzlyBears();
        harness.addToBattlefield(player2, new GroundSeal());
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(creature);
    }

    @Test
    @CardUsed({BalothNull.class, GrizzlyBears.class, GroundSeal.class})
    @DisplayName("Returns nothing if cards in graveyards can't be targeted anymore as the ability resolves")
    void returnsNothingWhenTargetsBecomeIllegal() {
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(first, second));
        harness.setHand(player1, List.of(new BalothNull()));

        castBalothNull();
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        harness.addToBattlefield(player2, new GroundSeal());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second);
    }

    private void castBalothNull() {
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }
}
