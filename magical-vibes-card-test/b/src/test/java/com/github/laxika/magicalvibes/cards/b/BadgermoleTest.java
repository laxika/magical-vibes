package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({Badgermole.class, Forest.class, GrizzlyBears.class, RestInPeace.class, TurnToFrog.class, Unsummon.class})
class BadgermoleTest extends BaseCardTest {

    @Test
    @DisplayName("Enters by earthbending a land you control")
    void earthbendsLandOnEntry() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermole(land.getId());

        assertThat(gqs.isLand(gd, land)).isTrue();
        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, land, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, land, Keyword.TRAMPLE)).isTrue();
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Creatures you control with +1/+1 counters have trample")
    void counteredControlledCreaturesHaveTrample() {
        harness.addToBattlefield(player1, new Badgermole());
        Permanent counteredCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent uncounteredCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        counteredCreature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.hasKeyword(gd, counteredCreature, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, uncounteredCreature, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Cannot earthbend a land controlled by an opponent")
    void cannotTargetOpponentsLand() {
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.castFromHand(player1, new Badgermole(), "{4}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(ownLand.getId())
                .doesNotContain(opponentLand.getId());

        harness.handlePermanentChosen(player1, ownLand.getId());
        harness.passBothPriorities();
    }

    private void castBadgermole(java.util.UUID targetId) {
        harness.castFromHand(player1, new Badgermole(), "{4}{G}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("An earthbended land that dies returns tapped as an ordinary land")
    void earthbendedLandReturnsTappedAfterDeath() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermole(land.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, land));
        harness.passBothPriorities();
        assertReturnedLand(land);
    }

    @Test
    @DisplayName("An earthbended land that is exiled returns tapped as an ordinary land")
    void earthbendedLandReturnsTappedAfterExile() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermole(land.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, land));
        harness.passBothPriorities();
        assertReturnedLand(land);
        assertThat(gd.findExiledCard(land.getCard().getId())).isNull();
    }

    @Test
    @DisplayName("An earthbended land that lost its abilities still returns after it dies")
    void earthbendReturnSurvivesLandLosingAbilities() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermole(land.getId());
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, land.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, land));
        harness.passBothPriorities();
        assertReturnedLand(land);
    }

    @Test
    @DisplayName("An earthbended land that would die under Rest in Peace is exiled and returns tapped")
    void earthbendedLandExiledInsteadOfDyingReturns() {
        harness.addToBattlefield(player1, new RestInPeace());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermole(land.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, land));
        resolveAllTriggers();

        assertReturnedLand(land);
        assertThat(gd.findExiledCard(land.getCard().getId())).isNull();
    }

    @Test
    @DisplayName("An earthbended land returned to its owner's hand stays there")
    void earthbendedLandReturnedToHandStaysThere() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermole(land.getId());

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, land.getId());
        resolveAllTriggers();

        harness.assertInHand(player1, "Forest");
        harness.assertNotOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("A land that dies before the enters ability resolves does not return")
    void landThatDiesInResponseDoesNotReturn() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.castFromHand(player1, new Badgermole(), "{4}{G}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, land.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, land));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Forest");
        harness.assertNotOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Earthbending the same land again adds counters, and it returns only once after dying")
    void earthbendingTheSameLandTwiceAddsCountersAndReturnsItOnce() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermole(land.getId());
        castBadgermole(land.getId());

        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(4);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, land));
        resolveAllTriggers();

        assertReturnedLand(land);
        assertThat(countPermanents(player1, "Forest")).isEqualTo(1);
    }

    @Test
    @DisplayName("When Badgermole leaves, the land loses trample but stays an earthbended creature that returns")
    void badgermoleLeavingEndsOnlyTheTrampleGrant() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        castBadgermole(land.getId());
        Permanent badgermole = findPermanent(player1, "Badgermole");

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, badgermole));

        assertThat(gqs.hasKeyword(gd, land, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, land, Keyword.HASTE)).isTrue();
        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(2);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, land));
        resolveAllTriggers();

        assertReturnedLand(land);
    }

    @Test
    @DisplayName("Only your creatures, Badgermole included, have trample, and only while they have a +1/+1 counter")
    void trampleTracksCountersAndIncludesSourceButNotOpponents() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new Badgermole());
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        source.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        opponent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        assertThat(gqs.hasKeyword(gd, source, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponent, Keyword.TRAMPLE)).isFalse();
        source.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);
        source.setCounterCount(CounterType.CHARGE, 1);
        assertThat(gqs.hasKeyword(gd, source, Keyword.TRAMPLE)).isFalse();
    }

    private void assertReturnedLand(Permanent original) {
        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(original.getCard().getId()))
                .findFirst().orElseThrow();
        assertThat(returned.getId()).isNotEqualTo(original.getId());
        assertThat(returned.isTapped()).isTrue();
        assertThat(gqs.isCreature(gd, returned)).isFalse();
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertNotInGraveyard(player1, "Forest");
    }
}
