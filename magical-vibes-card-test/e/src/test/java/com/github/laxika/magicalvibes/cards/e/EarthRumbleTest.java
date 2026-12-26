package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.p.PhantasmalBear;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({EarthRumble.class, Forest.class, HillGiant.class, GrizzlyBears.class})
class EarthRumbleTest extends BaseCardTest {

    @Test
    @DisplayName("Earthbends the land, then the chosen creature you control fights the chosen creature an opponent controls")
    void earthbendsThenFightsChosenCreatures() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new EarthRumble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0, land.getId());

        PendingInteraction.MultiPermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(firstChoice.validIds()).contains(ownCreature.getId());
        assertThat(firstChoice.validPlayerIds()).isEmpty();

        harness.handleMultiplePermanentsChosen(player1, List.of(ownCreature.getId()));
        PendingInteraction.PermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(secondChoice.validPermanentIds()).containsExactly(opposingCreature.getId());

        harness.handlePermanentChosen(player1, opposingCreature.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Hill Giant");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("May choose no creature you control, and then no creature fights")
    void mayChooseNoCreatureToFight() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new EarthRumble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0, land.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handlePermanentChosen(player1, opposingCreature.getId());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, land)).isTrue();
        harness.assertOnBattlefield(player1, "Hill Giant");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(ownCreature.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("The earthbent land may fight and returns tapped after dying")
    void earthbentLandCanFightAndReturnsTappedAfterDying() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new EarthRumble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0, land.getId());
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(land.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(land.getId()));
        harness.handlePermanentChosen(player1, opposingCreature.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Forest");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Forest");
        harness.assertNotInGraveyard(player1, "Forest");
        Permanent returnedLand = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(returnedLand.getId()).isNotEqualTo(land.getId());
        assertThat(returnedLand.isTapped()).isTrue();
        assertThat(returnedLand.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.isCreature(gd, returnedLand)).isFalse();
    }

    @Test
    @DisplayName("Earthbends with no creature an opponent controls, and the fight ability is removed without asking for its optional target")
    void earthbendsEvenWithoutAnOpposingCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        harness.setHand(player1, List.of(new EarthRumble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0, land.getId());

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .contains("Earth Rumble's triggered ability has no valid targets.");
        assertThat(ownCreature.getMarkedDamage()).isZero();
        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(gqs.isLand(gd, land)).isTrue();
        assertThat(gqs.hasKeyword(gd, land, Keyword.HASTE)).isTrue();
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Earth Rumble");
    }

    @Test
    @CardUsed({PhantasmalBear.class})
    @DisplayName("Becoming a target of the fight ability triggers before the fight resolves")
    void becomingTargetOfFightTriggersBeforeFightResolves() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new PhantasmalBear());
        harness.setHand(player1, List.of(new EarthRumble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0, land.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(land.getId()));
        harness.handlePermanentChosen(player1, opposingCreature.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Phantasmal Bear");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(land);
        assertThat(land.getMarkedDamage()).isZero();
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(land);
        assertThat(land.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed({PhantasmalBear.class})
    @DisplayName("Declining the creature you control still targets the creature an opponent controls")
    void decliningFriendlyTargetStillTargetsOpposingCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new PhantasmalBear());
        harness.setHand(player1, List.of(new EarthRumble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0, land.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handlePermanentChosen(player1, opposingCreature.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Phantasmal Bear");
        assertThat(land.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A cast that asks for its targets asks for the land alone, the fight's targets being chosen by its ability")
    void stepwiseCastAsksOnlyForTheLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        beginCast();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(land.getId());
        harness.handlePermanentChosen(player1, land.getId());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.handleMultiplePermanentsChosen(player1, List.of(ownCreature.getId()));
        harness.handlePermanentChosen(player1, opposingCreature.getId());
        harness.passBothPriorities();

        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Hill Giant");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A cast that asks for its targets can be made with no creature an opponent controls")
    void stepwiseCastNeedsNoOpposingCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        beginCast();

        harness.handlePermanentChosen(player1, land.getId());
        harness.passBothPriorities();

        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertInGraveyard(player1, "Earth Rumble");
    }

    @Test
    @DisplayName("Can't be cast with the fight's targets named beside the land")
    void rejectsTheFightsTargetsAsItIsCast() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new EarthRumble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0,
                List.of(land.getId(), ownCreature.getId(), opposingCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    private void beginCast() {
        harness.setHand(player1, List.of(new EarthRumble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.beginCast(player1, PlayCardRequest.forCard(0).build());
    }

    @Test
    @DisplayName("Chooses only the land as it is cast, and does nothing once the land has left")
    void doesNothingWhenTheLandLeavesBeforeResolution() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.addToBattlefield(player1, new HillGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new EarthRumble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castSorcery(player1, 0, 0, land.getId());
        assertThat(gd.stack.getFirst().getTargetIds()).doesNotContain(
                gd.playerBattlefields.get(player2.getId()).getFirst().getId());
        gd.playerBattlefields.get(player1.getId()).remove(land);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Hill Giant");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }
}
