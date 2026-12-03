package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({OathOfGhouls.class, Forest.class, GrizzlyBears.class})
class OathOfGhoulsTest extends BaseCardTest {

    @Test
    @DisplayName("The active player targets an opponent with fewer creature cards and returns their own creature card")
    void activePlayerChoosesOpponentWithFewerCreatureCardsAndReturnsTheirOwnCreature() {
        Card returned = new GrizzlyBears();
        harness.addToBattlefield(player1, new OathOfGhouls());
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.setGraveyard(player2, List.of(returned));

        advanceToUpkeep(player2);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(player1.getId());
        harness.handlePermanentChosen(player2, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player2.getId())).contains(returned);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("Declining leaves the active player's graveyard untouched")
    void decliningLeavesActivePlayersGraveyardUntouched() {
        harness.addToBattlefield(player1, new OathOfGhouls());
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        advanceToUpkeep(player2);
        harness.handlePermanentChosen(player2, player1.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .doesNotContain("Grizzly Bears");
    }

    @Test
    @DisplayName("The ability does nothing if the target no longer has fewer creature cards as it resolves")
    void targetMustStillHaveFewerCreatureCardsWhenTheAbilityResolves() {
        harness.addToBattlefield(player1, new OathOfGhouls());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Forest()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));

        advanceToUpkeep(player2);
        harness.handlePermanentChosen(player2, player1.getId());
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerHands.get(player2.getId()))
                .extracting(Card::getName)
                .doesNotContain("Grizzly Bears");
    }

    @Test
    @DisplayName("Nothing triggers when no opponent has fewer creature cards in their graveyard")
    void doesNotTriggerWhenNoOpponentHasFewerCreatureCards() {
        harness.addToBattlefield(player1, new OathOfGhouls());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        advanceToUpkeep(player2);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The controller may return their own creature card on their own upkeep")
    void activePlayerMayReturnTheirOwnCreatureOnTheirOwnUpkeep() {
        harness.addToBattlefield(player1, new OathOfGhouls());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new Forest()));

        advanceToUpkeep(player1);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("The ability does nothing if the opponent gains enough creature cards before it resolves")
    void abilityDoesNotResolveWhenOpponentGainsEnoughCreatureCards() {
        harness.addToBattlefield(player1, new OathOfGhouls());
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        advanceToUpkeep(player2);
        harness.handlePermanentChosen(player2, player1.getId());
        harness.setGraveyard(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.assertNotInHand(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The creature card to return is chosen from the graveyard as the ability resolves")
    void creatureToReturnIsChosenFromTheGraveyardAtResolution() {
        Card original = new GrizzlyBears();
        Card replacement = new GrizzlyBears();
        harness.addToBattlefield(player1, new OathOfGhouls());
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.setGraveyard(player2, List.of(original));

        advanceToUpkeep(player2);
        harness.handlePermanentChosen(player2, player1.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.setGraveyard(player2, List.of(new Forest(), replacement));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player2.getId())).contains(replacement).doesNotContain(original);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("Only creature cards are offered for the return")
    void returnChoiceOnlyOffersCreatureCards() {
        Card kept = new GrizzlyBears();
        Card returned = new GrizzlyBears();
        harness.addToBattlefield(player1, new OathOfGhouls());
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.setGraveyard(player2, List.of(new Forest(), kept, returned));

        advanceToUpkeep(player2);
        harness.handlePermanentChosen(player2, player1.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cards()).containsExactlyInAnyOrder(kept, returned);
        harness.handleMultipleCardsChosen(player2, List.of(returned.getId()));

        assertThat(gd.playerHands.get(player2.getId())).contains(returned).doesNotContain(kept);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2).contains(kept);
    }
}
