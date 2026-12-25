package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SunshowerDruid;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ClementTheWorrywort.class, GrizzlyBears.class, AirElemental.class, SunshowerDruid.class})
class ClementTheWorrywortTest extends BaseCardTest {

    @Test
    @DisplayName("Self-entry targets only an own creature with lesser mana value")
    void selfEntryTargetsOnlyLowerManaValueCreatureYouControl() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent airElemental = addCreatureReady(player1, new AirElemental());
        Permanent opponentBears = addCreatureReady(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ClementTheWorrywort(), "{1}{G}{U}");
        resolveAllTriggers();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(bears.getId())
                .doesNotContain(airElemental.getId(), opponentBears.getId(),
                        findPermanent(player1, "Clement, the Worrywort").getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Clement, the Worrywort");
    }

    @Test
    @DisplayName("Another creature entering triggers Clement's bounce ability")
    void anotherCreatureEntryTriggersBounce() {
        addCreatureReady(player1, new ClementTheWorrywort());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.castFromHand(player1, new AirElemental(), "{3}{U}{U}");
        resolveAllTriggers();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(bears.getId())
                .doesNotContain(findPermanent(player1, "Air Elemental").getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Air Elemental");
    }

    @Test
    @DisplayName("Clement can enter without a bounce target")
    void canEnterWithoutTarget() {
        harness.castFromHand(player1, new ClementTheWorrywort(), "{1}{G}{U}");
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Clement, the Worrywort");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A source leaving before resolution does not invalidate the chosen target")
    void sourceLeavingBeforeResolutionKeepsTargetLegal() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.castFromHand(player1, new ClementTheWorrywort(), "{1}{G}{U}");
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        Permanent clement = findPermanent(player1, "Clement, the Worrywort");
        gd.playerBattlefields.get(player1.getId()).remove(clement);
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Frog mana abilities add fixed-color creature-spell-only mana")
    void frogManaAbilitiesAddRestrictedGreenAndBlueMana() {
        Permanent clement = addCreatureReady(player1, new ClementTheWorrywort());

        harness.activateAbility(player1, 0, 0, null, null);
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        assertThat(pool.get(ManaColor.GREEN)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);

        clement.untap();
        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(pool.get(ManaColor.BLUE)).isZero();
        assertThat(pool.getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A larger entering creature can return Clement itself")
    void largerEnteringCreatureCanReturnClement() {
        Permanent clement = addCreatureReady(player1, new ClementTheWorrywort());
        harness.castFromHand(player1, new AirElemental(), "{3}{U}{U}");
        resolveAllTriggers();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(clement.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(clement.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Clement, the Worrywort");
        harness.assertInHand(player1, "Clement, the Worrywort");
        harness.assertOnBattlefield(player1, "Air Elemental");
    }

    @Test
    @DisplayName("An entering creature cannot return itself or an equal mana value creature")
    void smallerEnteringCreatureCannotReturnEqualManaValueCreatures() {
        addCreatureReady(player1, new ClementTheWorrywort());
        addCreatureReady(player1, new GrizzlyBears());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(3);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Controller can choose no target even when a legal creature exists")
    void canDeclineLegalBounceTarget() {
        addCreatureReady(player1, new GrizzlyBears());
        harness.castFromHand(player1, new ClementTheWorrywort(), "{1}{G}{U}");
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Clement, the Worrywort");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Frog mana can pay for a creature spell")
    void restrictedManaPaysForCreatureSpell() {
        addCreatureReady(player1, new ClementTheWorrywort());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        if (gd.interaction.isAwaitingInput()) {
            harness.handlePermanentChosen(player1, player1.getId());
            resolveAllTriggers();
        }

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player1.getId())
                .getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.GREEN)).isZero();
    }

    @Test
    @DisplayName("Other controlled Frogs receive restricted mana abilities")
    void otherControlledFrogsReceiveManaAbilities() {
        addCreatureReady(player1, new ClementTheWorrywort());
        Permanent druid = addCreatureReady(player1, new SunshowerDruid());
        harness.activateAbility(player1, 1, 0, null, null);

        assertThat(druid.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId())
                .getRestrictedMana(ManaRestriction.CreatureSpells.class::isInstance, ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Only Frogs receive Clement's mana abilities")
    void onlyFrogsReceiveManaAbilities() {
        addCreatureReady(player1, new ClementTheWorrywort());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(bears.isTapped()).isFalse();
    }

}
