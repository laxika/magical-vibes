package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.e.EvilPresence;
import com.github.laxika.magicalvibes.cards.m.MagicalHack;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Badlands.class, EvilPresence.class, MagicalHack.class})
class BadlandsTest extends BaseCardTest {

    @Test
    @DisplayName("Badlands produces black mana")
    void producesBlackMana() {
        Permanent badlands = addBadlandsReady();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(badlands.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Badlands produces red mana")
    void producesRedMana() {
        Permanent badlands = addBadlandsReady();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(badlands.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Badlands can produce mana immediately after entering and does not use the stack")
    void producesManaImmediatelyAfterEntering() {
        Permanent badlands = harness.enterBattlefieldAndReturn(player1, new Badlands());

        assertThat(badlands.isTapped()).isFalse();
        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(badlands.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Badlands cannot produce both colors from a single tap")
    void cannotActivateAgainWhileTapped() {
        Permanent badlands = harness.addToBattlefieldAndReturn(player1, new Badlands());
        harness.activateAbility(player1, 0, 1, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Permanent is already tapped");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
        assertThat(badlands.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Badlands turned into a Swamp by Evil Presence has only the black mana ability")
    @CardUsed(EvilPresence.class)
    void landTypeSetterLeavesOnlyBlackManaAbility() {
        Permanent badlands = addBadlandsReady();
        harness.addToBattlefieldAndReturn(player2, new EvilPresence()).setAttachedTo(badlands.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Invalid ability index");
        assertThat(badlands.isTapped()).isFalse();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }

    @Test
    @DisplayName("Badlands whose Mountain type was changed to Island can still be tapped for black mana")
    @CardUsed(MagicalHack.class)
    void textChangeOfOneTypeKeepsManaOfTheOtherType() {
        Permanent badlands = addBadlandsReady();
        changeMountainToIsland(badlands);

        assertThat(gqs.effectiveBasicLandTypes(gd, badlands))
                .containsExactlyInAnyOrder(CardSubtype.SWAMP, CardSubtype.ISLAND);
        harness.tapPermanent(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
        harness.handleListChoice(player1, "BLACK");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }

    @Test
    @DisplayName("Badlands whose Mountain type was changed to Island has no red mana ability")
    @CardUsed(MagicalHack.class)
    void textChangeRemovesManaAbilityOfTheReplacedType() {
        Permanent badlands = addBadlandsReady();
        changeMountainToIsland(badlands);

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(1);
    }

    private void changeMountainToIsland(Permanent land) {
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, land.getId());
        harness.handleListChoice(player1, "MOUNTAIN");
        harness.handleListChoice(player1, "ISLAND");
    }

    private Permanent addBadlandsReady() {
        Permanent badlands = harness.addToBattlefieldAndReturn(player1, new Badlands());
        badlands.setSummoningSick(false);
        return badlands;
    }
}
