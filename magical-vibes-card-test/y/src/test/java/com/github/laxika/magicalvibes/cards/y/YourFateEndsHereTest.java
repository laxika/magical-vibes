package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({YourFateEndsHere.class, GrizzlyBears.class, HillGiant.class, Island.class, JaceBeleren.class})
class YourFateEndsHereTest extends BaseCardTest {

    private void prepareCast() {
        harness.setHand(player1, List.of(new YourFateEndsHere()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    @Test
    @DisplayName("Destroys a creature with mana value 3 or greater and surveils 1")
    void destroysCreatureAndSurveils() {
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Card topCard = new Island();
        Card secondCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard, secondCard));
        prepareCast();

        harness.castAndResolveInstant(player1, 0, giant.getId());

        harness.assertInGraveyard(player2, "Hill Giant");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(topCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(secondCard);
    }

    @Test
    @DisplayName("Destroys a planeswalker with mana value 3")
    void destroysPlaneswalker() {
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        harness.setLibrary(player1, List.of());
        prepareCast();

        harness.castAndResolveInstant(player1, 0, jace.getId());

        harness.assertInGraveyard(player2, "Jace Beleren");
    }

    @Test
    @DisplayName("Cannot target a creature with mana value less than 3")
    void cannotTargetLowManaValueCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareCast();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("mana value 3 or greater");
    }
}
