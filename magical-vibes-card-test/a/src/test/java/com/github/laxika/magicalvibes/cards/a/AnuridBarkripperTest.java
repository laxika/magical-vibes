package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.t.Threaten;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnuridBarkripper.class, AvenFogbringer.class, Threaten.class})
class AnuridBarkripperTest extends BaseCardTest {

    @Test
    @DisplayName("Gets +2/+2 with seven cards in controller's graveyard")
    void boostAtThreshold() {
        harness.setGraveyard(player1, graveyardCards(7));
        Permanent barkripper = harness.addToBattlefieldAndReturn(player1, new AnuridBarkripper());

        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(4);
    }

    @Test
    @DisplayName("Does not get the boost with fewer than seven cards in controller's graveyard")
    void noBoostBelowThreshold() {
        harness.setGraveyard(player1, graveyardCards(6));
        Permanent barkripper = harness.addToBattlefieldAndReturn(player1, new AnuridBarkripper());

        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(2);
    }

    @Test
    @DisplayName("Opponent's graveyard does not count")
    void opponentGraveyardDoesNotCount() {
        harness.setGraveyard(player2, graveyardCards(7));
        Permanent barkripper = harness.addToBattlefieldAndReturn(player1, new AnuridBarkripper());

        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(2);
    }

    @Test
    @DisplayName("Loses the boost when controller's graveyard drops below seven cards")
    void losesBoostWhenGraveyardShrinks() {
        harness.setGraveyard(player1, graveyardCards(7));
        Permanent barkripper = harness.addToBattlefieldAndReturn(player1, new AnuridBarkripper());
        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(4);

        harness.setGraveyard(player1, graveyardCards(6));

        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(2);
    }

    @Test
    @DisplayName("Gains the boost immediately when the graveyard reaches threshold")
    void gainsBoostWhenGraveyardGrows() {
        harness.setGraveyard(player1, graveyardCards(6));
        Permanent barkripper = harness.addToBattlefieldAndReturn(player1, new AnuridBarkripper());

        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(2);

        harness.setGraveyard(player1, graveyardCards(7));

        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(4);
    }

    @Test
    @DisplayName("Threshold above seven cards boosts only Barkripper and does not scale")
    void boostAboveThresholdAffectsOnlySelf() {
        harness.setGraveyard(player1, graveyardCards(10));
        Permanent barkripper = harness.addToBattlefieldAndReturn(player1, new AnuridBarkripper());
        Permanent friendly = harness.addToBattlefieldAndReturn(player1, new AvenFogbringer());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new AnuridBarkripper());

        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, friendly)).isEqualTo(friendly.getCard().getPower());
        assertThat(gqs.getEffectiveToughness(gd, friendly)).isEqualTo(friendly.getCard().getToughness());
        assertThat(gqs.getEffectivePower(gd, opposing)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opposing)).isEqualTo(2);
    }

    @Test
    @CardUsed({AnuridBarkripper.class, AvenFogbringer.class, Threaten.class})
    @DisplayName("After a control change, counts the new controller's graveyard, including the resolved Threaten")
    void countsNewControllersGraveyard() {
        harness.setGraveyard(player1, graveyardCards(6));
        Permanent barkripper = harness.addToBattlefieldAndReturn(player2, new AnuridBarkripper());
        harness.setHand(player1, List.of(new Threaten()));
        harness.addMana(player1, ManaColor.RED, 3);
        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(2);

        harness.castAndResolveSorcery(player1, 0, barkripper.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(barkripper);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(7);
        assertThat(gqs.getEffectivePower(gd, barkripper)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, barkripper)).isEqualTo(4);
    }

    private List<Card> graveyardCards(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new AvenFogbringer());
        }
        return cards;
    }

}
