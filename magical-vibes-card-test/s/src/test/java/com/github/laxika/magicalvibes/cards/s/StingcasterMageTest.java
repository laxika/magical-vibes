package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({StingcasterMage.class, Shock.class, GrizzlyBears.class})
class StingcasterMageTest extends BaseCardTest {

    @Test
    @DisplayName("Only instant and sorcery cards in your graveyard can be chosen")
    void onlyInstantOrSorceryCanBeChosen() {
        Shock shock = new Shock();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(shock, bears));

        harness.castFromHand(player1, new StingcasterMage(), "{1}{R}");
        harness.passBothPriorities();

        List<UUID> validIds = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds();
        assertThat(validIds).containsExactly(shock.getId());
    }

    @Test
    @DisplayName("Chosen card can be cast from the graveyard for its mana cost and is then exiled")
    void grantedFlashbackCastsAndExiles() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.castFromHand(player1, new StingcasterMage(), "{1}{R}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.RED, 1);
        int lifeBefore = gd.getLife(player2.getId());

        harness.castFlashback(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, lifeBefore - 2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shock);
    }

    @Test
    @DisplayName("Granted flashback wears off at end of turn")
    void grantedFlashbackExpires() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.castFromHand(player1, new StingcasterMage(), "{1}{R}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Shock");
    }
}
