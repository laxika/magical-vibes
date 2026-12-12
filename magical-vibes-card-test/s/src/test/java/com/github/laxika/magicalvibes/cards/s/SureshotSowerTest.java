package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SureshotSower.class, AirElemental.class, GrizzlyBears.class})
class SureshotSowerTest extends BaseCardTest {

    @Test
    @DisplayName("Discarding it from hand destroys target creature with flying")
    void destroysFlyingCreature() {
        harness.setHand(player1, List.of(new SureshotSower()));
        Permanent flyer = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.activateHandAbility(player1, 0, flyer.getId());

        harness.assertNotInHand(player1, "Sureshot Sower");
        harness.assertInGraveyard(player1, "Sureshot Sower");

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Air Elemental");
        harness.assertInGraveyard(player2, "Air Elemental");
    }

    @Test
    @DisplayName("Cannot target a creature without flying")
    void cannotTargetNonFlyer() {
        harness.setHand(player1, List.of(new SureshotSower()));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 4);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Sureshot Sower");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot be activated without enough mana; the card stays in hand")
    void requiresMana() {
        harness.setHand(player1, List.of(new SureshotSower()));
        Permanent flyer = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, flyer.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Sureshot Sower");
        harness.assertOnBattlefield(player2, "Air Elemental");
    }
}
