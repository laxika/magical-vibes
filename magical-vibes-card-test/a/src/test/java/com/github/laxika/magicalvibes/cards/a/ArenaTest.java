package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GladecoverScout;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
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

@CardUsed({Arena.class, GiantGrowth.class, GladecoverScout.class, GrizzlyBears.class, LlanowarElves.class})
class ArenaTest extends BaseCardTest {

    @Test
    @DisplayName("Opponent chooses the second creature, which is tapped and fights the first")
    void opponentChoosesSecondCreatureAndItFights() {
        Permanent arena = harness.addToBattlefieldAndReturn(player1, new Arena());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, bears.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validPermanentIds()).containsExactly(elves.getId());

        harness.handlePermanentChosen(player2, elves.getId());
        harness.passBothPriorities();

        assertThat(arena.isTapped()).isTrue();
        assertThat(bears.isTapped()).isTrue();
        harness.assertInGraveyard(player2, "Llanowar Elves");
    }

    @Test
    @DisplayName("Taps the opponent's target and applies fight damage to a surviving creature")
    void tapsOpponentTargetAndAppliesFightDamage() {
        Permanent arena = harness.addToBattlefieldAndReturn(player1, new Arena());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, elves.getId());
        harness.handlePermanentChosen(player2, bears.getId());
        harness.passBothPriorities();

        assertThat(arena.isTapped()).isTrue();
        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
        harness.assertInGraveyard(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("Taps the remaining target but does not fight when one target is gone")
    void tapsRemainingTargetWhenOpponentTargetIsGone() {
        Permanent arena = harness.addToBattlefieldAndReturn(player1, new Arena());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.handlePermanentChosen(player2, elves.getId());
        gd.playerBattlefields.get(player2.getId()).clear();
        harness.passBothPriorities();

        assertThat(arena.isTapped()).isTrue();
        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Already tapped creatures can be chosen and still fight")
    void alreadyTappedCreaturesStillFight() {
        harness.addToBattlefield(player1, new Arena());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        bears.tap();
        elves.tap();
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.handlePermanentChosen(player2, elves.getId());
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
        harness.assertInGraveyard(player2, "Llanowar Elves");
    }

    @Test
    @DisplayName("The opponent chooses among their creatures, leaving unchosen creatures untouched")
    void opponentCanChooseAmongTheirCreatures() {
        Permanent arena = harness.addToBattlefieldAndReturn(player1, new Arena());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent otherBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, bears.getId());
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validPermanentIds()).containsExactlyInAnyOrder(otherBears.getId(), elves.getId());
        harness.handlePermanentChosen(player2, elves.getId());
        harness.passBothPriorities();

        assertThat(arena.isTapped()).isTrue();
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
        assertThat(otherBears.isTapped()).isFalse();
        assertThat(otherBears.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Llanowar Elves");
    }

    @Test
    @DisplayName("Taps the opponent's creature without fighting when the first target is gone")
    void tapsRemainingTargetWhenFirstTargetIsGone() {
        harness.addToBattlefield(player1, new Arena());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, elves.getId());
        harness.handlePermanentChosen(player2, bears.getId());
        gd.playerBattlefields.get(player1.getId()).remove(elves);
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The ability resolves even if Arena leaves the battlefield")
    void abilityResolvesAfterArenaLeaves() {
        Permanent arena = harness.addToBattlefieldAndReturn(player1, new Arena());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.handlePermanentChosen(player2, elves.getId());
        gd.playerBattlefields.get(player1.getId()).remove(arena);
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
        harness.assertInGraveyard(player2, "Llanowar Elves");
    }

    @Test
    @DisplayName("Both creatures deal lethal fight damage to each other")
    void bothCreaturesDealLethalDamage() {
        harness.addToBattlefield(player1, new Arena());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, first.getId());
        harness.handlePermanentChosen(player2, second.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @CardUsed(GladecoverScout.class)
    @DisplayName("The opponent can't choose their own hexproof creature")
    void opponentCannotChooseHexproofCreature() {
        harness.addToBattlefield(player1, new Arena());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GladecoverScout());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, bears.getId());

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).containsExactly(elves.getId());
    }

    @Test
    @CardUsed(GladecoverScout.class)
    @DisplayName("Can't be activated, and no cost is paid, when the opponent has no creature that can be targeted")
    void cannotActivateWithoutLegalOpposingTarget() {
        Permanent arena = harness.addToBattlefieldAndReturn(player1, new Arena());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GladecoverScout());
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(arena.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The first target must be a creature the activating player controls")
    void firstTargetMustBeControlledByActivator() {
        Permanent arena = harness.addToBattlefieldAndReturn(player1, new Arena());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, elves.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(arena.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An opponent's target that comes under the activator's control is neither tapped nor fought")
    void opponentTargetBecomesIllegalAfterControlChange() {
        harness.addToBattlefield(player1, new Arena());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.handlePermanentChosen(player2, elves.getId());
        gd.playerBattlefields.get(player2.getId()).remove(elves);
        gd.playerBattlefields.get(player1.getId()).add(elves);
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(bears.getMarkedDamage()).isZero();
        assertThat(elves.isTapped()).isFalse();
        harness.assertOnBattlefield(player1, "Llanowar Elves");
    }

    @Test
    @CardUsed(GiantGrowth.class)
    @DisplayName("Fight damage uses each creature's power as the ability resolves")
    void usesPowerOnResolution() {
        harness.addToBattlefield(player1, new Arena());
        Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.activateAbility(player1, 0, null, elves.getId());
        harness.handlePermanentChosen(player2, bears.getId());
        harness.castInstant(player1, 0, elves.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        assertThat(elves.getMarkedDamage()).isEqualTo(2);
    }
}
