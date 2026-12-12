package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GallantCitizen;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TetherTechnician.class, GallantCitizen.class})
class TetherTechnicianTest extends BaseCardTest {

    private void castTechnician(GallantCitizen... hand) {
        List<Card> cards = new ArrayList<>();
        cards.add(new TetherTechnician());
        cards.addAll(List.of(hand));
        harness.setHand(player1, cards);
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Discarding a card deals 2 damage to the chosen player")
    void discardDealsDamageToPlayer() {
        harness.setLife(player2, 20);
        castTechnician(new GallantCitizen());

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Gallant Citizen");
    }

    @Test
    @DisplayName("Discarding a card deals 2 damage to the chosen creature")
    void discardDealsDamageToCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GallantCitizen());
        castTechnician(new GallantCitizen());

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
    }

    @Test
    @DisplayName("Declining keeps the card in hand and deals no damage")
    void decliningDoesNothing() {
        harness.setLife(player2, 20);
        GallantCitizen kept = new GallantCitizen();
        castTechnician(kept);

        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player2, 20);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("With an empty hand nothing is discarded and no damage is dealt")
    void emptyHandDealsNoDamage() {
        harness.setLife(player2, 20);
        castTechnician();

        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, true);
        }

        harness.assertLife(player2, 20);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
