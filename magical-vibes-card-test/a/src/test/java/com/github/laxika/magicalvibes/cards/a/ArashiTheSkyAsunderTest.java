package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.InnerChamberGuard;
import com.github.laxika.magicalvibes.cards.r.RadjanSpirit;
import com.github.laxika.magicalvibes.cards.s.ShinenOfFlightsWings;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArashiTheSkyAsunder.class, ArabaMothrider.class, InnerChamberGuard.class, RadjanSpirit.class,
        ShinenOfFlightsWings.class})
class ArashiTheSkyAsunderTest extends BaseCardTest {

    @Test
    @DisplayName("Battlefield ability deals X damage to target creature with flying")
    void battlefieldAbilityDealsXDamageToTargetCreatureWithFlying() {
        Permanent arashi = addCreatureReady(player1, new ArashiTheSkyAsunder());
        Permanent target = addCreatureReady(player2, new ArabaMothrider());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, 2, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Araba Mothrider");
        assertThat(arashi.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Channel discards Arashi as a cost and deals X damage to each creature with flying")
    void channelDealsXDamageToEachCreatureWithFlyingAndDiscardsSource() {
        harness.setHand(player1, List.of(new ArashiTheSkyAsunder()));
        addCreatureReady(player1, new ArabaMothrider());
        addCreatureReady(player2, new InnerChamberGuard());
        addCreatureReady(player2, new ArabaMothrider());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateHandAbility(player1, 0, null, 1);
        harness.assertNotInHand(player1, "Arashi, the Sky Asunder");
        harness.assertInGraveyard(player1, "Arashi, the Sky Asunder");
        harness.assertOnBattlefield(player1, "Araba Mothrider");
        harness.assertOnBattlefield(player2, "Araba Mothrider");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Arashi, the Sky Asunder");
        harness.assertOnBattlefield(player2, "Inner-Chamber Guard");
        harness.assertInGraveyard(player1, "Araba Mothrider");
        harness.assertInGraveyard(player2, "Araba Mothrider");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Channel with X = 0 deals no damage but still discards Arashi")
    void channelAllowsZeroDamageAndStillDiscardsSource() {
        harness.setHand(player1, List.of(new ArashiTheSkyAsunder()));
        harness.addToBattlefield(player1, new ArabaMothrider());
        harness.addToBattlefield(player2, new ArabaMothrider());
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateHandAbility(player1, 0, null, 0);
        harness.assertNotInHand(player1, "Arashi, the Sky Asunder");
        harness.assertInGraveyard(player1, "Arashi, the Sky Asunder");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Araba Mothrider");
        harness.assertOnBattlefield(player2, "Araba Mothrider");
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Battlefield ability still deals damage after Arashi leaves the battlefield")
    void battlefieldAbilityResolvesAfterSourceLeavesBattlefield() {
        Permanent arashi = addCreatureReady(player1, new ArashiTheSkyAsunder());
        Permanent target = addCreatureReady(player2, new ArabaMothrider());
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, 1, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(arashi);
        gd.playerGraveyards.get(player1.getId()).add(arashi.getCard());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Araba Mothrider");
    }

    @Test
    @DisplayName("Battlefield ability with X = 0 deals no damage but still taps Arashi")
    void battlefieldAbilityAllowsZeroDamage() {
        Permanent arashi = addCreatureReady(player1, new ArashiTheSkyAsunder());
        Permanent target = addCreatureReady(player2, new ArabaMothrider());
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.activateAbility(player1, 0, 0, target.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Araba Mothrider");
        assertThat(arashi.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Battlefield ability cannot target a creature without flying")
    void battlefieldAbilityCannotTargetCreatureWithoutFlying() {
        addCreatureReady(player1, new ArashiTheSkyAsunder());
        Permanent target = addCreatureReady(player2, new InnerChamberGuard());
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature with flying");
    }

    @Test
    @DisplayName("Battlefield ability cannot be activated while Arashi is summoning sick")
    void battlefieldAbilityCannotBeActivatedWhileSummoningSick() {
        Permanent arashi = harness.addToBattlefieldAndReturn(player1, new ArashiTheSkyAsunder());
        arashi.setSummoningSick(true);
        Permanent target = addCreatureReady(player2, new ArabaMothrider());
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");

        assertThat(arashi.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Battlefield ability deals no damage to a target that loses flying in response")
    void battlefieldAbilityDoesNotDamageTargetThatLosesFlyingInResponse() {
        addCreatureReady(player1, new ArashiTheSkyAsunder());
        addCreatureReady(player2, new RadjanSpirit());
        Permanent target = addCreatureReady(player2, new ArabaMothrider());
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.activateAbility(player1, 0, 1, target.getId());
        harness.activateAbility(player2, 0, null, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(target.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player2, "Araba Mothrider");
    }

    @Test
    @DisplayName("Channel requires two green mana in addition to X")
    void channelRequiresTwoGreenManaInAdditionToX() {
        harness.setHand(player1, List.of(new ArashiTheSkyAsunder()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null, 2))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Arashi, the Sky Asunder");
        harness.assertNotInGraveyard(player1, "Arashi, the Sky Asunder");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Channel damages a creature that gained flying after it was activated")
    void channelDamagesCreatureThatGainsFlyingInResponse() {
        harness.setHand(player1, List.of(new ArashiTheSkyAsunder()));
        harness.setHand(player2, List.of(new ShinenOfFlightsWings()));
        Permanent gainsFlying = addCreatureReady(player2, new InnerChamberGuard());
        Permanent grounded = addCreatureReady(player2, new InnerChamberGuard());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateHandAbility(player1, 0, null, 1);
        harness.activateHandAbility(player2, 0, gainsFlying.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gainsFlying.getMarkedDamage()).isEqualTo(1);
        assertThat(grounded.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Channel does not damage a creature that lost flying after it was activated")
    void channelDoesNotDamageCreatureThatLosesFlyingInResponse() {
        harness.setHand(player1, List.of(new ArashiTheSkyAsunder()));
        addCreatureReady(player1, new ArabaMothrider());
        addCreatureReady(player2, new RadjanSpirit());
        Permanent saved = addCreatureReady(player2, new ArabaMothrider());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateHandAbility(player1, 0, null, 1);
        harness.activateAbility(player2, 0, null, saved.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(saved.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player2, "Araba Mothrider");
        harness.assertInGraveyard(player1, "Araba Mothrider");
    }
}
