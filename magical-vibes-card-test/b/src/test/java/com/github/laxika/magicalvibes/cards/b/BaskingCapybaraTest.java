package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.a.Abrade;
import com.github.laxika.magicalvibes.cards.s.SorcerousSpyglass;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BaskingCapybara.class, Plains.class, Abrade.class, SorcerousSpyglass.class})
class BaskingCapybaraTest extends BaseCardTest {

    @Test
    @DisplayName("Gets +3/+0 with four permanent cards in your graveyard")
    void getsPlusThreePowerWithFourPermanentCardsInControllerGraveyard() {
        harness.setGraveyard(player1, List.of(new Plains(), new Plains(), new Plains(), new Plains()));
        Permanent capybara = harness.addToBattlefieldAndReturn(player1, new BaskingCapybara());

        assertThat(gqs.getEffectivePower(gd, capybara)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, capybara)).isEqualTo(3);
    }

    @Test
    @DisplayName("Doesn't count nonpermanent cards or cards in an opponent's graveyard")
    void doesNotCountNonpermanentCardsOrOpponentsGraveyard() {
        harness.setGraveyard(player1, List.of(new Plains(), new Plains(), new Plains(), new Abrade()));
        harness.setGraveyard(player2, List.of(new Plains(), new Plains(), new Plains(), new Plains()));
        Permanent capybara = harness.addToBattlefieldAndReturn(player1, new BaskingCapybara());

        assertThat(gqs.getEffectivePower(gd, capybara)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, capybara)).isEqualTo(3);
    }

    @Test
    @DisplayName("Loses the bonus when your graveyard drops below four permanent cards")
    void losesBoostWhenControllerGraveyardDropsBelowFourPermanentCards() {
        harness.setGraveyard(player1, List.of(new Plains(), new Plains(), new Plains(), new Plains()));
        Permanent capybara = harness.addToBattlefieldAndReturn(player1, new BaskingCapybara());

        assertThat(gqs.getEffectivePower(gd, capybara)).isEqualTo(4);

        harness.setGraveyard(player1, List.of(new Plains(), new Plains(), new Plains()));

        assertThat(gqs.getEffectivePower(gd, capybara)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, capybara)).isEqualTo(3);
    }

    @Test
    @DisplayName("Counts different permanent card types together, boosts only itself and doesn't grow past four cards")
    void gainsBoostAsMixedPermanentCardsReachThresholdAndBoostsOnlyItself() {
        Permanent capybara = harness.addToBattlefieldAndReturn(player1, new BaskingCapybara());
        Permanent opposingCapybara = harness.addToBattlefieldAndReturn(player2, new BaskingCapybara());
        harness.setGraveyard(player1, List.of(new Plains(), new BaskingCapybara(), new SorcerousSpyglass()));

        assertThat(gqs.getEffectivePower(gd, capybara)).isEqualTo(1);

        harness.setGraveyard(player1, List.of(new Plains(), new Plains(), new BaskingCapybara(),
                new SorcerousSpyglass(), new Abrade()));

        assertThat(gqs.getEffectivePower(gd, capybara)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, capybara)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, opposingCapybara)).isEqualTo(1);

        harness.setGraveyard(player1, List.of(new Plains(), new Plains(), new Plains(),
                new BaskingCapybara(), new SorcerousSpyglass()));

        assertThat(gqs.getEffectivePower(gd, capybara)).isEqualTo(4);
    }

    @Test
    @DisplayName("Gets +3/+0 when another creature dying puts the fourth permanent card into your graveyard")
    void gainsBoostWhenDyingCreatureIsFourthPermanentCard() {
        harness.setGraveyard(player1, List.of(new Plains(), new Plains(), new Plains()));
        Permanent survivor = harness.addToBattlefieldAndReturn(player1, new BaskingCapybara());
        Permanent dying = harness.addToBattlefieldAndReturn(player1, new BaskingCapybara());
        harness.setHand(player1, List.of(new Abrade()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, 0, dying.getId());
        assertThat(gqs.getEffectivePower(gd, survivor)).isEqualTo(1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Basking Capybara");
        assertThat(gqs.getEffectivePower(gd, survivor)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, survivor)).isEqualTo(3);
    }
}
