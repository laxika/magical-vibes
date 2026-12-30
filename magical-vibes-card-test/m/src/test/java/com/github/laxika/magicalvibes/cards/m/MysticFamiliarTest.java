package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.c.CripplingFatigue;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MysticFamiliar.class, CripplingFatigue.class, GrizzlyBears.class})
class MysticFamiliarTest extends BaseCardTest {

    @Test
    @DisplayName("Remains 1/2 without threshold and has no protection from black")
    void noThresholdBonusBelowSevenCards() {
        fillGraveyard(player1, 6);
        Permanent familiar = addFamiliar(player1);

        assertThat(gqs.getEffectivePower(gd, familiar)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, familiar)).isEqualTo(2);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, familiar, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Gets +1/+1 and protection from black at threshold")
    void thresholdBonusAtSevenCards() {
        fillGraveyard(player1, 7);
        Permanent familiar = addFamiliar(player1);

        assertThat(gqs.getEffectivePower(gd, familiar)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, familiar)).isEqualTo(3);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, familiar, CardColor.BLACK)).isTrue();
    }

    @Test
    @DisplayName("Only its controller's graveyard counts")
    void opponentGraveyardDoesNotCount() {
        fillGraveyard(player2, 7);
        Permanent familiar = addFamiliar(player1);

        assertThat(gqs.getEffectivePower(gd, familiar)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, familiar)).isEqualTo(2);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, familiar, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Loses threshold abilities when its controller has fewer than seven graveyard cards")
    void losesThresholdAbilitiesBelowSevenCards() {
        fillGraveyard(player1, 7);
        Permanent familiar = addFamiliar(player1);
        assertThat(gqs.getEffectivePower(gd, familiar)).isEqualTo(2);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, familiar, CardColor.BLACK)).isTrue();

        gd.playerGraveyards.get(player1.getId()).removeFirst();

        assertThat(gqs.getEffectivePower(gd, familiar)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, familiar)).isEqualTo(2);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, familiar, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Cannot be targeted by a black spell while threshold is active")
    void cannotBeTargetedByBlackSpellAtThreshold() {
        fillGraveyard(player1, 7);
        Permanent familiar = addFamiliar(player1);

        harness.setHand(player2, List.of(new CripplingFatigue()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.castSorcery(player2, 0, familiar.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection from black");
    }

    @Test
    @DisplayName("Gains threshold abilities immediately when the seventh card enters the graveyard")
    void gainsThresholdWhileOnBattlefield() {
        fillGraveyard(player1, 6);
        Permanent familiar = addFamiliar(player1);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, familiar, CardColor.BLACK)).isFalse();

        fillGraveyard(player1, 7);

        assertThat(gqs.getEffectivePower(gd, familiar)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, familiar)).isEqualTo(3);
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, familiar, CardColor.BLACK)).isTrue();
    }

    @Test
    @DisplayName("A black spell cannot resolve against Familiar after it gains threshold")
    void gainingThresholdMakesBlackSpellTargetIllegal() {
        fillGraveyard(player1, 6);
        Permanent familiar = addFamiliar(player1);
        harness.setHand(player2, List.of(new CripplingFatigue()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castSorcery(player2, 0, familiar.getId());

        fillGraveyard(player1, 7);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Mystic Familiar");
        assertThat(gqs.getEffectivePower(gd, familiar)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, familiar)).isEqualTo(3);
        harness.assertInGraveyard(player2, "Crippling Fatigue");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A black spell can affect Familiar below threshold")
    void blackSpellResolvesBelowThreshold() {
        fillGraveyard(player1, 6);
        Permanent familiar = addFamiliar(player1);
        harness.setHand(player2, List.of(new CripplingFatigue()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player2, 0, familiar.getId());

        harness.assertNotOnBattlefield(player1, "Mystic Familiar");
        harness.assertInGraveyard(player1, "Mystic Familiar");
    }

    private Permanent addFamiliar(Player player) {
        return harness.addToBattlefieldAndReturn(player, new MysticFamiliar());
    }

    private void fillGraveyard(Player player, int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new CripplingFatigue());
        }
        harness.setGraveyard(player, cards);
    }
}
