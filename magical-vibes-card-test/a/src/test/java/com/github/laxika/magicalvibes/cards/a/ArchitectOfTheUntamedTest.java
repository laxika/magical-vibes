package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.t.TidyConclusion;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchitectOfTheUntamed.class, Forest.class, TidyConclusion.class})
class ArchitectOfTheUntamedTest extends BaseCardTest {

    @Test
    @DisplayName("Playing a land gives its controller one energy")
    void landfallGivesOneEnergy() {
        addCreatureReady(player1, new ArchitectOfTheUntamed());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Paying eight energy creates a 6/6 colorless Beast artifact creature token")
    void paysEightEnergyToCreateSixSixColorlessBeastArtifactCreatureToken() {
        addCreatureReady(player1, new ArchitectOfTheUntamed());
        gd.playerEnergyCounters.put(player1.getId(), 8);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        Permanent beast = findPermanent(player1, "Beast");
        assertThat(beast.getCard().isToken()).isTrue();
        assertThat(gqs.getEffectivePower(gd, beast)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, beast)).isEqualTo(6);
        assertThat(beast.getCard().getColor()).isNull();
        assertThat(beast.getCard().getAdditionalTypes()).contains(CardType.ARTIFACT);
    }

    @Test
    @DisplayName("The ability can't be activated by a player without energy")
    void cannotActivateWithoutEightEnergy() {
        addCreatureReady(player1, new ArchitectOfTheUntamed());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("eight energy counters");
    }

    @Test
    @DisplayName("Seven energy isn't enough to activate the ability and none of it is spent")
    void cannotActivateWithSevenEnergy() {
        addCreatureReady(player1, new ArchitectOfTheUntamed());
        gd.playerEnergyCounters.put(player1.getId(), 7);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("eight energy counters");

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(7);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A land entering under an opponent's control gives no energy")
    void opponentsLandDoesNotGiveEnergy() {
        addCreatureReady(player1, new ArchitectOfTheUntamed());

        harness.enterBattlefieldAndReturn(player2, new Forest());
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gd.playerEnergyCounters.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("Each land put onto the battlefield without being played gives one energy")
    void eachLandEnteringWithoutBeingPlayedGivesEnergy() {
        addCreatureReady(player1, new ArchitectOfTheUntamed());
        gd.playerEnergyCounters.put(player1.getId(), 3);

        harness.enterBattlefieldAndReturn(player1, new Forest());
        harness.passBothPriorities();
        harness.enterBattlefieldAndReturn(player1, new Forest());
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(5);
        assertThat(gd.playerEnergyCounters.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("A nonland permanent entering gives no energy, and one land then triggers each Architect")
    void nonlandGivesNoEnergyAndEachArchitectTriggersForALand() {
        addCreatureReady(player1, new ArchitectOfTheUntamed());

        harness.enterBattlefieldAndReturn(player1, new ArchitectOfTheUntamed());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();

        harness.enterBattlefieldAndReturn(player1, new Forest());
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("The ability can be activated while tapped and summoning sick, and energy is paid on activation")
    void canActivateWhileTappedAndSummoningSickAndPaysBeforeResolution() {
        Permanent architect = harness.addToBattlefieldAndReturn(player1, new ArchitectOfTheUntamed());
        architect.setSummoningSick(true);
        architect.tap();
        gd.playerEnergyCounters.put(player1.getId(), 10);

        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(countPermanents(player1, "Beast")).isZero();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("eight energy counters");

        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Beast")).isEqualTo(1);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("With sixteen energy the ability can be activated twice in a row for two Beasts")
    void canActivateTwiceWithSixteenEnergy() {
        addCreatureReady(player1, new ArchitectOfTheUntamed());
        gd.playerEnergyCounters.put(player1.getId(), 16);

        harness.activateAbility(player1, 0, null, null);
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Beast")).isEqualTo(2);
    }

    @Test
    @DisplayName("The Beast is still created if Architect of the Untamed is destroyed in response")
    void beastIsCreatedAfterArchitectIsDestroyedInResponse() {
        Permanent architect = addCreatureReady(player1, new ArchitectOfTheUntamed());
        gd.playerEnergyCounters.put(player1.getId(), 8);
        harness.setHand(player1, List.of(new TidyConclusion()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.activateAbility(player1, 0, null, null);
        harness.castAndResolveInstant(player1, 0, architect.getId());

        harness.assertNotOnBattlefield(player1, "Architect of the Untamed");
        assertThat(countPermanents(player1, "Beast")).isZero();

        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Beast")).isEqualTo(1);
    }

    @Test
    @DisplayName("The landfall trigger still gives energy if Architect of the Untamed is destroyed in response")
    void landfallResolvesAfterArchitectIsDestroyedInResponse() {
        Permanent architect = addCreatureReady(player1, new ArchitectOfTheUntamed());
        harness.setHand(player1, List.of(new Forest(), new TidyConclusion()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.playLand(player1, 0);
        harness.castAndResolveInstant(player1, 0, architect.getId());

        harness.assertNotOnBattlefield(player1, "Architect of the Untamed");
        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();

        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
    }
}
