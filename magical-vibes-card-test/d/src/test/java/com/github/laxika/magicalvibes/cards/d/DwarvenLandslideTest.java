package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DwarvenLandslide.class, Forest.class, GrizzlyBears.class, Mountain.class})
class DwarvenLandslideTest extends BaseCardTest {

    @Test
    void withoutKickerDestroysOneTargetLand() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Mountain());
        harness.setHand(player1, List.of(new DwarvenLandslide()));
        addBaseMana();

        UUID targetId = harness.getPermanentId(player2, "Forest");
        harness.castAndResolveSorcery(player1, 0, targetId);

        harness.assertInGraveyard(player2, "Forest");
        harness.assertOnBattlefield(player2, "Mountain");
    }

    @Test
    void cannotTargetNonLandWithoutKicker() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DwarvenLandslide()));
        addBaseMana();

        UUID targetId = harness.getPermanentId(player2, "Grizzly Bears");
        assertThatThrownBy(() -> harness.castSorcery(player1, 0, targetId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a land");
    }

    @Test
    void kickedDestroysAnotherTargetLandAndSacrificesALand() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Mountain());
        harness.setHand(player1, List.of(new DwarvenLandslide()));
        addKickedMana();

        UUID sacrificeId = harness.getPermanentId(player1, "Mountain");
        UUID firstTargetId = harness.getPermanentId(player2, "Forest");
        UUID secondTargetId = harness.getPermanentId(player2, "Mountain");
        harness.castKickedSorceryWithSacrifice(player1, 0, firstTargetId, secondTargetId, sacrificeId);
        harness.assertInGraveyard(player1, "Mountain");
        harness.assertOnBattlefield(player2, "Forest");
        harness.assertOnBattlefield(player2, "Mountain");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Mountain");
        harness.assertInGraveyard(player2, "Forest");
        harness.assertInGraveyard(player2, "Mountain");
    }

    @Test
    void kickedAdditionalTargetMustBeALand() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new DwarvenLandslide()));
        addKickedMana();

        UUID sacrificeId = harness.getPermanentId(player1, "Mountain");
        UUID firstTargetId = harness.getPermanentId(player2, "Forest");
        UUID secondTargetId = harness.getPermanentId(player2, "Grizzly Bears");
        assertThatThrownBy(() -> harness.castKickedSorceryWithSacrifice(
                player1, 0, firstTargetId, secondTargetId, sacrificeId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a land");
    }

    @Test
    void cannotUseNonLandAsKickerSacrifice() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Mountain());
        harness.setHand(player1, List.of(new DwarvenLandslide()));
        addKickedMana();

        UUID firstTargetId = harness.getPermanentId(player2, "Forest");
        UUID secondTargetId = harness.getPermanentId(player2, "Mountain");
        UUID sacrificeId = harness.getPermanentId(player1, "Grizzly Bears");
        assertThatThrownBy(() -> harness.castKickedSorceryWithSacrifice(
                player1, 0, firstTargetId, secondTargetId, sacrificeId))
                .hasMessageContaining("a land");
    }

    @Test
    void cannotTargetSameLandTwiceWhenKicked() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new DwarvenLandslide()));
        addKickedMana();

        UUID targetId = harness.getPermanentId(player2, "Forest");
        UUID sacrificeId = harness.getPermanentId(player1, "Mountain");
        assertThatThrownBy(() -> harness.castKickedSorceryWithSacrifice(
                player1, 0, targetId, targetId, sacrificeId))
                .hasMessageContaining("All targets must be different");
    }

    @Test
    void sacrificedPrimaryTargetDoesNotPreventDestroyingSecondTarget() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new DwarvenLandslide()));
        addKickedMana();

        UUID sacrificeId = harness.getPermanentId(player1, "Mountain");
        UUID otherTargetId = harness.getPermanentId(player2, "Forest");
        harness.castKickedSorceryWithSacrifice(player1, 0, sacrificeId, otherTargetId, sacrificeId);
        harness.assertInGraveyard(player1, "Mountain");
        harness.assertOnBattlefield(player2, "Forest");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Forest");
        harness.assertInGraveyard(player1, "Dwarven Landslide");
    }

    @Test
    void sacrificedSecondTargetDoesNotPreventDestroyingPrimaryTarget() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new DwarvenLandslide()));
        addKickedMana();

        UUID sacrificeId = harness.getPermanentId(player1, "Mountain");
        UUID otherTargetId = harness.getPermanentId(player2, "Forest");
        harness.castKickedSorceryWithSacrifice(player1, 0, otherTargetId, sacrificeId, sacrificeId);
        harness.assertInGraveyard(player1, "Mountain");
        harness.assertOnBattlefield(player2, "Forest");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Forest");
        harness.assertInGraveyard(player1, "Dwarven Landslide");
    }

    @Test
    void cannotSacrificeOpponentsLandToPayKicker() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Mountain());
        harness.setHand(player1, List.of(new DwarvenLandslide()));
        addKickedMana();

        UUID firstTargetId = harness.getPermanentId(player2, "Forest");
        UUID secondTargetId = harness.getPermanentId(player2, "Mountain");
        assertThatThrownBy(() -> harness.castKickedSorceryWithSacrifice(
                player1, 0, firstTargetId, secondTargetId, secondTargetId))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player2, "Forest");
        harness.assertOnBattlefield(player2, "Mountain");
        harness.assertInHand(player1, "Dwarven Landslide");
    }

    @Nested
    @DisplayName("Cast from the top of the library")
    @CardUsed({FutureSight.class})
    class FromLibraryTop {

        @Test
        @DisplayName("Kicked with Future Sight, it destroys both target lands and sacrifices a land")
        void kickedWithTwoTargets() {
            UUID sacrificeId = prepareLibraryTopCast();
            UUID forestId = harness.getPermanentId(player2, "Forest");
            UUID mountainId = harness.getPermanentId(player2, "Mountain");

            dispatchKicked(List.of(forestId, mountainId), sacrificeId);

            assertThat(gd.stack.getLast().isKicked()).isTrue();
            assertThat(gd.stack.getLast().getTargetIds()).containsExactly(forestId, mountainId);
            harness.assertInGraveyard(player1, "Mountain");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();

            harness.assertInGraveyard(player2, "Forest");
            harness.assertInGraveyard(player2, "Mountain");
        }

        @Test
        @DisplayName("Kicked with only one target, it is refused before anything is paid")
        void kickedWithOneTargetIsRefused() {
            UUID sacrificeId = prepareLibraryTopCast();
            UUID forestId = harness.getPermanentId(player2, "Forest");

            assertThatThrownBy(() -> dispatchKicked(List.of(forestId), sacrificeId))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isInstanceOf(DwarvenLandslide.class);
            harness.assertOnBattlefield(player1, "Mountain");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(7);
            assertThat(gd.stack).isEmpty();
        }

        private UUID prepareLibraryTopCast() {
            harness.addToBattlefield(player1, new FutureSight());
            harness.addToBattlefield(player1, new Mountain());
            harness.addToBattlefield(player2, new Forest());
            harness.addToBattlefield(player2, new Mountain());
            harness.setLibrary(player1, List.of(new DwarvenLandslide()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            addKickedMana();
            return harness.getPermanentId(player1, "Mountain");
        }

        private void dispatchKicked(List<UUID> targetIds, UUID sacrificeId) {
            UUID targetId = targetIds.size() == 1 ? targetIds.getFirst() : null;
            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                    .targetId(targetId).targetIds(targetIds.size() == 1 ? null : targetIds).kicked(true)
                    .fromLibraryTop(true).pay(CostPayment.permanent(CostKey.kicker(0), sacrificeId)).build());
        }
    }

    private void addBaseMana() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    private void addKickedMana() {
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
    }
}
