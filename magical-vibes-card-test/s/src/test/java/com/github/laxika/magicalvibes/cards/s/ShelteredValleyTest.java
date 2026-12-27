package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.b.BloodSun;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ShelteredValley.class, SchoolOfTheUnseen.class, BloodSun.class, SplendidReclamation.class,
        Forest.class})
class ShelteredValleyTest extends BaseCardTest {

    @Test
    @DisplayName("Entering sacrifices every other Sheltered Valley you control")
    void entrySacrificesOtherCopies() {
        harness.addToBattlefield(player1, new ShelteredValley());
        harness.addToBattlefield(player1, new ShelteredValley());
        harness.setHand(player1, List.of(new ShelteredValley()));

        harness.playLand(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        harness.assertOnBattlefield(player1, "Sheltered Valley");
    }

    @Test
    @DisplayName("Two Sheltered Valleys entering at the same time sacrifice neither, as neither is on the battlefield yet")
    void copiesEnteringTogetherSurvive() {
        harness.setGraveyard(player1, new ArrayList<>(List.of(new ShelteredValley(), new ShelteredValley())));
        harness.setHand(player1, List.of(new SplendidReclamation()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Sheltered Valley"))
                .hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getName().equals("Sheltered Valley"));
    }

    @Test
    @DisplayName("Entering with another land sacrifices the Sheltered Valley already there for good")
    void entersTogetherWithAnotherLand() {
        Permanent old = harness.addToBattlefieldAndReturn(player1, new ShelteredValley());
        harness.setGraveyard(player1, new ArrayList<>(List.of(new Forest(), new ShelteredValley())));
        harness.setHand(player1, List.of(new SplendidReclamation()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(old)
                .extracting(permanent -> permanent.getCard().getName())
                .containsExactlyInAnyOrder("Forest", "Sheltered Valley");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(old.getCard());
    }

    @Test
    @DisplayName("A face-down permanent has no name, so a face-down Sheltered Valley is not sacrificed")
    void faceDownCopySurvives() {
        Permanent faceDown = harness.addToBattlefieldAndReturn(player1, new ShelteredValley());
        faceDown.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.setHand(player1, List.of(new ShelteredValley()));

        harness.playLand(player1, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2).contains(faceDown);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An opponent's Sheltered Valley is not sacrificed")
    void opponentCopySurvives() {
        harness.addToBattlefield(player2, new ShelteredValley());
        harness.setHand(player1, List.of(new ShelteredValley()));

        harness.playLand(player1, 0);

        harness.assertOnBattlefield(player1, "Sheltered Valley");
        harness.assertOnBattlefield(player2, "Sheltered Valley");
    }

    @Test
    @DisplayName("Upkeep gains 1 life while you control three or fewer lands")
    void upkeepGainsLifeWithFewLands() {
        harness.addToBattlefield(player1, new ShelteredValley());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("Upkeep gains 1 life with exactly three lands")
    void upkeepGainsLifeWithExactlyThreeLands() {
        harness.addToBattlefield(player1, new ShelteredValley());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("Upkeep gains no life with four or more lands")
    void upkeepGainsNothingWithManyLands() {
        harness.addToBattlefield(player1, new ShelteredValley());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Upkeep life gain is lost if the land count becomes too high before resolution")
    void upkeepLifeGainChecksLandCountAgainOnResolution() {
        harness.addToBattlefield(player1, new ShelteredValley());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());

        advanceToUpkeep(player1);
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Only its controller's upkeep can trigger Sheltered Valley's life gain")
    void upkeepLifeGainTriggersOnlyOnControllersUpkeep() {
        harness.addToBattlefield(player1, new ShelteredValley());

        advanceToUpkeep(player2);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @CardUsed(BloodSun.class)
    @DisplayName("Blood Sun suppresses Sheltered Valley's entry replacement")
    void bloodSunSuppressesEntryReplacement() {
        harness.addToBattlefield(player1, new BloodSun());
        harness.addToBattlefield(player1, new ShelteredValley());
        harness.setHand(player1, List.of(new ShelteredValley()));

        harness.playLand(player1, 0);

        assertThat(countPermanents(player1, "Sheltered Valley")).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getName().equals("Sheltered Valley"));
    }

    @Test
    @DisplayName("Mana ability adds {C}")
    void manaAbilityAddsColorless() {
        harness.addToBattlefield(player1, new ShelteredValley());

        harness.activateAbility(player1, 0, 0, null, null);

        Permanent land = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("A land count dropping below four after upkeep begins does not create a trigger")
    void noTriggerWhenLandCountDropsAfterUpkeepBegins() {
        harness.addToBattlefield(player1, new ShelteredValley());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());
        harness.addToBattlefield(player1, new SchoolOfTheUnseen());
        Permanent otherLand = harness.addToBattlefieldAndReturn(player1, new SchoolOfTheUnseen());

        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, otherLand));
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("The upkeep ability resolves even if Sheltered Valley leaves the battlefield")
    void upkeepLifeGainSurvivesSourceLeaving() {
        Permanent valley = harness.addToBattlefieldAndReturn(player1, new ShelteredValley());

        advanceToUpkeep(player1);

        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, valley));
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
    }

    @Test
    @CardUsed(BloodSun.class)
    @DisplayName("Blood Sun suppresses the upkeep ability but preserves the mana ability")
    void bloodSunSuppressesUpkeepButPreservesMana() {
        harness.addToBattlefield(player1, new BloodSun());
        harness.addToBattlefield(player1, new ShelteredValley());

        harness.activateAbility(player1, 1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        advanceToUpkeep(player1);

        assertThat(gd.stack).isEmpty();
        harness.passBothPriorities();
        harness.assertLife(player1, 20);
    }
}
