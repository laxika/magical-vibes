package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EyeOfJace.class, GrizzlyBears.class})
class EyeOfJaceTest extends BaseCardTest {

    @Test
    @DisplayName("Surveilling the seventh card into the graveyard sacrifices it, deals 2 to each opponent and gains 2 life")
    void surveilReachesSevenCards() {
        harness.addToBattlefield(player1, new EyeOfJace());
        harness.setGraveyard(player1, bears(6));
        Card top = new GrizzlyBears();
        harness.setLibrary(player1, List.of(top, new GrizzlyBears()));
        int life1 = gd.getLife(player1.getId());
        int life2 = gd.getLife(player2.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(top);
        harness.assertNotOnBattlefield(player1, "Eye of Jace");
        harness.assertInGraveyard(player1, "Eye of Jace");
        assertThat(gd.getLife(player2.getId())).isEqualTo(life2 - 2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(life1 + 2);
    }

    @Test
    @DisplayName("With seven cards already in the graveyard it triggers even when the card stays on top")
    void alreadySevenCards() {
        harness.addToBattlefield(player1, new EyeOfJace());
        harness.setGraveyard(player1, bears(7));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        int life1 = gd.getLife(player1.getId());
        int life2 = gd.getLife(player2.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Eye of Jace");
        assertThat(gd.getLife(player2.getId())).isEqualTo(life2 - 2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(life1 + 2);
    }

    @Test
    @DisplayName("With fewer than seven cards in the graveyard it only surveils")
    void fewerThanSevenCards() {
        harness.addToBattlefield(player1, new EyeOfJace());
        harness.setGraveyard(player1, bears(5));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        int life1 = gd.getLife(player1.getId());
        int life2 = gd.getLife(player2.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(6);
        harness.assertOnBattlefield(player1, "Eye of Jace");
        assertThat(gd.getLife(player2.getId())).isEqualTo(life2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(life1);
    }

    @Test
    @DisplayName("Does not trigger during the opponent's upkeep")
    void notOnOpponentsUpkeep() {
        harness.addToBattlefield(player1, new EyeOfJace());
        harness.setGraveyard(player1, bears(7));

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Eye of Jace");
    }

    private List<Card> bears(int n) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            cards.add(new GrizzlyBears());
        }
        return cards;
    }
}
