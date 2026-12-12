package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DarkMatterManipulator.class, Forest.class, Shock.class})
class DarkMatterManipulatorTest extends BaseCardTest {

    @Test
    @DisplayName("Entering mills three cards from its controller's library")
    void entersAndMillsThree() {
        harness.setLibrary(player1, cards(4));
        harness.setLibrary(player2, cards(4));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new DarkMatterManipulator()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Gets +2/+0 for every full seven cards in its controller's graveyard")
    void getsTwoPowerPerSevenCards() {
        Permanent manipulator = harness.addToBattlefieldAndReturn(player1, new DarkMatterManipulator());

        harness.setGraveyard(player1, cards(6));
        assertThat(gqs.getEffectivePower(gd, manipulator)).isEqualTo(1);

        harness.setGraveyard(player1, cards(7));
        assertThat(gqs.getEffectivePower(gd, manipulator)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, manipulator)).isEqualTo(2);

        harness.setGraveyard(player1, cards(14));
        assertThat(gqs.getEffectivePower(gd, manipulator)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, manipulator)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does not count cards in an opponent's graveyard")
    void ignoresOpponentGraveyard() {
        Permanent manipulator = harness.addToBattlefieldAndReturn(player1, new DarkMatterManipulator());

        harness.setGraveyard(player2, cards(14));

        assertThat(gqs.getEffectivePower(gd, manipulator)).isEqualTo(1);
    }

    private static List<Card> cards(int n) {
        List<Card> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(i % 2 == 0 ? new Forest() : new Shock());
        }
        return list;
    }
}
