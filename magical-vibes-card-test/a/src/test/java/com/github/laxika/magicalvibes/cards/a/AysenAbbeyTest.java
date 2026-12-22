package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(AysenAbbey.class)
class AysenAbbeyTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping for {C} adds one colorless mana without using the stack")
    void tapForColorless() {
        harness.addToBattlefield(player1, new AysenAbbey());
        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("{1}, {T} spends one generic mana and adds {W}")
    void tapForWhite() {
        harness.addToBattlefield(player1, new AysenAbbey());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("{2}, {T} adds the chosen one of {G} or {U}")
    void tapForGreenOrBlue() {
        harness.addToBattlefield(player1, new AysenAbbey());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, 2, null, null);
        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("{2}, {T} can add green when green is chosen")
    void tapForGreen() {
        harness.addToBattlefield(player1, new AysenAbbey());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, 2, null, null);
        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(0);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("{2}, {T} rejects a color other than green or blue and still lets a legal color be chosen")
    void greenOrBlueAbilityRejectsOtherColors() {
        harness.addToBattlefield(player1, new AysenAbbey());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, 2, null, null);

        assertThatThrownBy(() -> harness.handleListChoice(player1, "WHITE"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.handleListChoice(player1, "BLUE");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Mana abilities require Aysen Abbey to be untapped")
    void manaAbilitiesRequireUntappedAbbey() {
        var abbey = harness.addToBattlefieldAndReturn(player1, new AysenAbbey());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(abbey.isTapped()).isTrue();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Costed abilities cannot be activated without mana to pay")
    void costedAbilitiesRequireMana() {
        harness.addToBattlefield(player1, new AysenAbbey());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Colored mana can pay the generic cost of producing white mana")
    void whiteAbilityAcceptsColoredPayment() {
        var abbey = harness.addToBattlefieldAndReturn(player1, new AysenAbbey());
        harness.addMana(player1, ManaColor.RED, 1);
        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(abbey.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Producing green spends both colored mana used to pay its generic cost")
    void greenAbilitySpendsTwoColoredManaAndTaps() {
        var abbey = harness.addToBattlefieldAndReturn(player1, new AysenAbbey());
        harness.addMana(player1, ManaColor.RED, 2);
        GameData gd = harness.getGameData();

        harness.activateAbility(player1, 0, 2, null, null);
        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(abbey.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("One available mana cannot pay the two-mana ability or consume its costs")
    void twoManaAbilityCannotUseItsOwnOutputToPay() {
        var abbey = harness.addToBattlefieldAndReturn(player1, new AysenAbbey());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        GameData gd = harness.getGameData();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(abbey.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.stack).isEmpty();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(abbey.isTapped()).isTrue();
    }
}
