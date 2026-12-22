package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.d.DampingSphere;
import com.github.laxika.magicalvibes.cards.s.SimicGrowthChamber;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AzoriusChancery.class, SimicGrowthChamber.class, AzoriusGuildmage.class})
class AzoriusChanceryTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped and returns a chosen land to its owner's hand")
    void entersTappedAndReturnsChosenLand() {
        Permanent growthChamber = harness.addToBattlefieldAndReturn(player1, new SimicGrowthChamber());
        harness.setHand(player1, List.of(new AzoriusChancery()));

        harness.playLand(player1, 0);

        Permanent chancery = findPermanent(player1, "Azorius Chancery");
        assertThat(chancery.isTapped()).isTrue();

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, growthChamber.getId());

        harness.assertOnBattlefield(player1, "Azorius Chancery");
        harness.assertInHand(player1, "Simic Growth Chamber");
        harness.assertNotOnBattlefield(player1, "Simic Growth Chamber");
    }

    @Test
    @DisplayName("Can return itself when it is the only land")
    void canReturnItself() {
        harness.setHand(player1, List.of(new AzoriusChancery()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        Permanent chancery = findPermanent(player1, "Azorius Chancery");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(chancery.getId());
        harness.handlePermanentChosen(player1, chancery.getId());

        harness.assertNotOnBattlefield(player1, "Azorius Chancery");
        harness.assertInHand(player1, "Azorius Chancery");
    }

    @Test
    @DisplayName("Only offers lands controlled by its controller")
    void onlyOffersControlledLands() {
        Permanent growthChamber = harness.addToBattlefieldAndReturn(player1, new SimicGrowthChamber());
        Permanent opponentGrowthChamber = harness.addToBattlefieldAndReturn(player2, new SimicGrowthChamber());
        Permanent guildmage = harness.addToBattlefieldAndReturn(player1, new AzoriusGuildmage());
        harness.setHand(player1, List.of(new AzoriusChancery()));

        harness.playLand(player1, 0);
        Permanent chancery = findPermanent(player1, "Azorius Chancery");
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).containsExactlyInAnyOrder(growthChamber.getId(), chancery.getId());
        assertThat(choice.validPermanentIds()).doesNotContain(opponentGrowthChamber.getId(), guildmage.getId());

        harness.handlePermanentChosen(player1, growthChamber.getId());
    }

    @Test
    @DisplayName("Returns a controlled land to its owner even when the opponent owns it")
    void returnsLandToOpponentOwner() {
        Permanent growthChamber = harness.addToBattlefieldAndReturn(player1, new SimicGrowthChamber());
        gd.stolenCreatures.put(growthChamber.getId(), player2.getId());
        gd.addFloatingEffect(new FloatingContinuousEffect(UUID.randomUUID(),
                "Control change", null, player1.getId(),
                new GainControlOfTargetEffect(Duration.PERMANENT), growthChamber.getId(),
                null, null, Duration.PERMANENT, 0));
        harness.setHand(player1, List.of(new AzoriusChancery()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, growthChamber.getId());

        harness.assertNotOnBattlefield(player1, "Simic Growth Chamber");
        harness.assertNotInHand(player1, "Simic Growth Chamber");
        harness.assertInHand(player2, "Simic Growth Chamber");
        harness.assertOnBattlefield(player1, "Azorius Chancery");
    }

    @Test
    @DisplayName("Can return itself even when another land is available")
    void canReturnItselfWithAnotherLandAvailable() {
        harness.addToBattlefield(player1, new SimicGrowthChamber());
        harness.setHand(player1, List.of(new AzoriusChancery()));

        harness.playLand(player1, 0);
        Permanent chancery = findPermanent(player1, "Azorius Chancery");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, chancery.getId());

        harness.assertInHand(player1, "Azorius Chancery");
        harness.assertNotOnBattlefield(player1, "Azorius Chancery");
        harness.assertOnBattlefield(player1, "Simic Growth Chamber");
    }

    @Test
    @CardUsed(Boomerang.class)
    @DisplayName("Still returns another land when Azorius Chancery leaves the battlefield in response")
    void returnsAnotherLandAfterLeavingInResponse() {
        Permanent growthChamber = harness.addToBattlefieldAndReturn(player1, new SimicGrowthChamber());
        harness.setHand(player1, List.of(new AzoriusChancery(), new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.playLand(player1, 0);
        Permanent chancery = findPermanent(player1, "Azorius Chancery");
        harness.castAndResolveInstant(player1, 0, chancery.getId());
        harness.assertInHand(player1, "Azorius Chancery");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(growthChamber.getId());
        harness.handlePermanentChosen(player1, growthChamber.getId());

        harness.assertInHand(player1, "Simic Growth Chamber");
        harness.assertNotOnBattlefield(player1, "Simic Growth Chamber");
    }

    @Test
    @CardUsed(DampingSphere.class)
    @DisplayName("Its white and blue mana count as two mana, so Damping Sphere makes it produce one colorless mana")
    void dampingSphereReplacesBothMana() {
        harness.addToBattlefield(player1, new AzoriusChancery());
        harness.addToBattlefield(player2, new DampingSphere());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("Mana ability resolves immediately without using the stack")
    void manaAbilityDoesNotUseStack() {
        harness.addToBattlefield(player1, new AzoriusChancery());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Tapping adds one white and one blue mana")
    void manaAbilityAddsWhiteAndBlue() {
        Permanent chancery = harness.addToBattlefieldAndReturn(player1, new AzoriusChancery());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(chancery.isTapped()).isTrue();
    }
}
