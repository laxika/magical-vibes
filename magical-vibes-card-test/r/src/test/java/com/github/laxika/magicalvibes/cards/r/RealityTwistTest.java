package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.i.InfernalDarkness;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.p.Plateau;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.v.VolcanicIsland;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RealityTwist.class, Plains.class, Swamp.class, Mountain.class, Forest.class,
        Island.class, VolcanicIsland.class, Plateau.class, InfernalDarkness.class})
class RealityTwistTest extends BaseCardTest {

    @BeforeEach
    void giveBothPlayersAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    @Test
    @CardUsed({Plains.class, Swamp.class, Mountain.class, Forest.class, Island.class})
    @DisplayName("Remaps each basic land type's mana, leaving Islands unchanged")
    void remapsBasicLandTypes() {
        harness.addToBattlefield(player1, new RealityTwist());
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Island());

        harness.tapPermanent(player1, 1);
        harness.tapPermanent(player1, 2);
        harness.tapPermanent(player1, 3);
        harness.tapPermanent(player1, 4);
        harness.tapPermanent(player1, 5);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @CardUsed(Forest.class)
    @DisplayName("Applies to lands controlled by another player")
    void appliesGlobally() {
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new RealityTwist());

        harness.tapPermanent(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
    }

    @Test
    @CardUsed(VolcanicIsland.class)
    @DisplayName("A land with a listed and an unlisted basic type produces only the listed type's color")
    void unlistedBasicTypeAddsNoColor() {
        harness.addToBattlefield(player1, new VolcanicIsland());
        harness.addToBattlefield(player2, new RealityTwist());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @CardUsed(Plateau.class)
    @DisplayName("A land with two listed basic types can choose either listed color")
    void twoListedTypesCanChooseEitherListedColor() {
        harness.addToBattlefield(player1, new Plateau());
        harness.addToBattlefield(player2, new RealityTwist());

        harness.activateAbility(player1, 0, 0, null, null);

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).containsExactlyInAnyOrder("RED", "WHITE");

        harness.handleListChoice(player1, "RED");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
    }

    @Test
    @DisplayName("Cumulative upkeep is paid once per age counter")
    void cumulativeUpkeepIsPaidPerAgeCounter() {
        Permanent realityTwist = harness.addToBattlefieldAndReturn(player1, new RealityTwist());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(realityTwist.getCounterCount(CounterType.AGE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(realityTwist);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(realityTwist.getCounterCount(CounterType.AGE)).isEqualTo(2);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(realityTwist);
    }

    @Test
    @DisplayName("Declining cumulative upkeep sacrifices Reality Twist")
    void decliningCumulativeUpkeepSacrifices() {
        Permanent realityTwist = harness.addToBattlefieldAndReturn(player1, new RealityTwist());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(realityTwist);
        harness.assertInGraveyard(player1, "Reality Twist");
    }

    @Test
    @DisplayName("The land controller chooses the outcome of competing mana replacements")
    void controllerChoosesBetweenRealityTwistAndInfernalDarkness() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new RealityTwist());
        harness.addToBattlefield(player2, new InfernalDarkness());

        harness.tapPermanent(player1, 0);

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).containsExactlyInAnyOrder(
                "Reality Twist: produces {W}", "Infernal Darkness: produces {B}");
        harness.handleListChoice(player1, "Infernal Darkness: produces {B}");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Mana replacement ends when Reality Twist is sacrificed")
    void manaReplacementEndsAfterUnpaidUpkeep() {
        harness.addToBattlefield(player1, new RealityTwist());
        harness.addToBattlefield(player1, new Forest());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.assertInGraveyard(player1, "Reality Twist");

        harness.tapPermanent(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isZero();
    }

    @Test
    @DisplayName("Another player's upkeep does not age Reality Twist")
    void doesNotTriggerDuringOpponentsUpkeep() {
        Permanent realityTwist = harness.addToBattlefieldAndReturn(player1, new RealityTwist());

        advanceToUpkeep(player2);

        assertThat(realityTwist.getCounterCount(CounterType.AGE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

}
