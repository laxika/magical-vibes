package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.h.Hurricane;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AngelsMercy.class, AnyaMercilessAngel.class, Hurricane.class})
class AnyaMercilessAngelTest extends BaseCardTest {

    @Test
    @DisplayName("Gets +3/+3 and indestructible for an opponent below half starting life")
    void getsBonusWhenOpponentIsBelowHalfStartingLife() {
        Permanent anya = addCreatureReady(player1, new AnyaMercilessAngel());
        harness.setLife(player2, 9);

        assertThat(gqs.getEffectivePower(gd, anya)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, anya)).isEqualTo(7);
        assertThat(gqs.hasKeyword(gd, anya, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Does not count an opponent at exactly half starting life")
    void doesNotGetBonusAtHalfStartingLife() {
        Permanent anya = addCreatureReady(player1, new AnyaMercilessAngel());
        harness.setLife(player2, 10);

        assertThat(gqs.getEffectivePower(gd, anya)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, anya)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, anya, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Controller's low life total does not enable Anya's abilities")
    void doesNotCountControllerLife() {
        Permanent anya = harness.addToBattlefieldAndReturn(player1, new AnyaMercilessAngel());
        harness.setLife(player1, 9);
        harness.setLife(player2, 20);

        assertThat(gqs.getEffectivePower(gd, anya)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, anya)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, anya, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Abilities update immediately as an opponent crosses the life threshold")
    void updatesAsOpponentLosesAndGainsLife() {
        Permanent anya = harness.addToBattlefieldAndReturn(player1, new AnyaMercilessAngel());
        harness.setLife(player2, 10);

        assertThat(gqs.getEffectivePower(gd, anya)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, anya)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, anya, Keyword.INDESTRUCTIBLE)).isFalse();

        harness.setLife(player2, 9);

        assertThat(gqs.getEffectivePower(gd, anya)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, anya)).isEqualTo(7);
        assertThat(gqs.hasKeyword(gd, anya, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.setLife(player2, 10);

        assertThat(gqs.getEffectivePower(gd, anya)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, anya)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, anya, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Survives damage dealt at the same time as the damage that puts an opponent below half life")
    @CardUsed({AnyaMercilessAngel.class, Hurricane.class})
    void survivesSimultaneousDamageThatEnablesAbilities() {
        Permanent anya = harness.addToBattlefieldAndReturn(player1, new AnyaMercilessAngel());
        harness.setLife(player2, 16);
        harness.setHand(player1, List.of(new Hurricane()));
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.castAndResolveSorcery(player1, 0, 7);

        harness.assertLife(player2, 9);
        harness.assertOnBattlefield(player1, "Anya, Merciless Angel");
        assertThat(anya.getMarkedDamage()).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, anya)).isEqualTo(7);
        assertThat(gqs.hasKeyword(gd, anya, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Is destroyed by damage already marked on it once the opponent gains life back above the threshold")
    @CardUsed({AngelsMercy.class, AnyaMercilessAngel.class, Hurricane.class})
    void diesToMarkedDamageWhenOpponentGainsLife() {
        harness.addToBattlefield(player1, new AnyaMercilessAngel());
        harness.setLife(player2, 13);
        harness.setHand(player1, List.of(new Hurricane()));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.castAndResolveSorcery(player1, 0, 4);
        harness.assertLife(player2, 9);
        harness.assertOnBattlefield(player1, "Anya, Merciless Angel");

        harness.castFromHand(player2, new AngelsMercy(), "{2}{W}{W}");
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        harness.assertNotOnBattlefield(player1, "Anya, Merciless Angel");
        harness.assertInGraveyard(player1, "Anya, Merciless Angel");
    }

    @Test
    @DisplayName("Commander opponent at 19 life enables the bonus and indestructible")
    void usesCommanderStartingLife() {
        gd.format = DeckFormat.COMMANDER;
        harness.setLife(player1, 40);
        harness.setLife(player2, 19);
        Permanent anya = harness.addToBattlefieldAndReturn(player1, new AnyaMercilessAngel());

        assertThat(gqs.getEffectivePower(gd, anya)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, anya)).isEqualTo(7);
        assertThat(gqs.hasKeyword(gd, anya, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Commander opponent at exactly 20 life does not enable either ability")
    void excludesExactlyHalfCommanderStartingLife() {
        gd.format = DeckFormat.COMMANDER;
        harness.setLife(player1, 40);
        harness.setLife(player2, 20);
        Permanent anya = harness.addToBattlefieldAndReturn(player1, new AnyaMercilessAngel());

        assertThat(gqs.getEffectivePower(gd, anya)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, anya)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, anya, Keyword.INDESTRUCTIBLE)).isFalse();
    }
}
