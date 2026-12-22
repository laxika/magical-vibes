package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BriarbridgeTracker;
import com.github.laxika.magicalvibes.cards.b.BristlebudFarmer;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.d.DressDown;
import com.github.laxika.magicalvibes.cards.f.ForswornPaladin;
import com.github.laxika.magicalvibes.cards.g.GildedGoose;
import com.github.laxika.magicalvibes.cards.h.HardEvidence;
import com.github.laxika.magicalvibes.cards.n.NoviceInspector;
import com.github.laxika.magicalvibes.cards.s.SecondHarvest;
import com.github.laxika.magicalvibes.cards.v.ValMaroonedSurveyor;
import com.github.laxika.magicalvibes.cards.w.WilyGoblin;
import com.github.laxika.magicalvibes.cards.w.WishGoodLuck;
import com.github.laxika.magicalvibes.cards.x.Xorn;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AcademyManufactor.class, BristlebudFarmer.class, ForswornPaladin.class,
        NoviceInspector.class, WilyGoblin.class, GildedGoose.class, BriarbridgeTracker.class,
        SecondHarvest.class, Xorn.class, DoublingSeason.class, DressDown.class, HardEvidence.class,
        ValMaroonedSurveyor.class, WishGoodLuck.class})
class AcademyManufactorTest extends BaseCardTest {

    @Test
    @DisplayName("Creating a Crab and a Clue adds a Food and a Treasure for the Clue only")
    void leavesOtherTokensUnchanged() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        castHardEvidence();

        assertThat(countPermanents(player1, "Crab")).isOne();
        assertThat(countPermanents(player1, "Clue")).isOne();
        assertThat(countPermanents(player1, "Food")).isOne();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @DisplayName("Does not replace tokens while it has lost its abilities")
    void doesNotReplaceTokensWithoutAbilities() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new DressDown());
        castHardEvidence();

        assertThat(countPermanents(player1, "Clue")).isOne();
        assertThat(countPermanents(player1, "Food")).isZero();
        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    @Test
    @DisplayName("Investigating once triggers investigate abilities once however many Clues are created")
    void additionalCluesAreNotInvestigations() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new ValMaroonedSurveyor());
        castHardEvidence();
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Clue")).isEqualTo(3);
        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Creating a Treasure does not count as investigating")
    void clueCreatedInsteadOfTreasureIsNotAnInvestigation() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new ValMaroonedSurveyor());
        harness.setHand(player1, List.of(new WilyGoblin()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Clue")).isOne();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Creating a tapped Treasure creates all three tokens tapped, unlike creating an untapped Food")
    void tokensReplacingATappedTokenEnterTapped() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.castFromHand(player1, new WishGoodLuck(), "{R}{G}");
        harness.passBothPriorities();

        for (String name : List.of("Clue", "Food", "Treasure")) {
            assertThat(findPermanents(player1, name)).as(name)
                    .extracting(Permanent::isTapped)
                    .containsExactlyInAnyOrder(true, false);
        }
        assertThat(countPermanents(player1, "Vehicle")).isOne();
    }

    private void castHardEvidence() {
        harness.setHand(player1, List.of(new HardEvidence()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    @Test
    @DisplayName("Creating two Foods creates two of each token instead")
    void replacesFoodCreationWithEachTokenType() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.setHand(player1, List.of(new BristlebudFarmer()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Food")).isEqualTo(2);
        assertThat(countPermanents(player1, "Clue")).isEqualTo(2);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Test
    @DisplayName("A Treasure created by an activated ability becomes one of each token")
    void replacesTreasureCreationWithEachTokenType() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        addCreatureReady(player1, new ForswornPaladin());
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Food")).isOne();
        assertThat(countPermanents(player1, "Clue")).isOne();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @DisplayName("Investigating creates one of each token instead")
    void replacesClueCreationWithEachTokenType() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.setHand(player1, List.of(new NoviceInspector()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Food")).isOne();
        assertThat(countPermanents(player1, "Clue")).isOne();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @DisplayName("Two Manufactors turn one Clue into three of each token")
    void multipleManufactorsMultiplyEachTokenTypeByThreePerCopy() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.setHand(player1, List.of(new NoviceInspector()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Food")).isEqualTo(3);
        assertThat(countPermanents(player1, "Clue")).isEqualTo(3);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(3);
    }

    @Test
    @DisplayName("A Treasure created by an enters trigger becomes one of each token")
    void replacesTreasureWithOneOfEachToken() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.setHand(player1, List.of(new WilyGoblin()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(findPermanents(player1, "Clue")).hasSize(1);
        assertThat(findPermanents(player1, "Food")).hasSize(1);
    }

    @Test
    @DisplayName("Creating one Food creates one of each token instead")
    void replacesFoodWithOneOfEachToken() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.setHand(player1, List.of(new GildedGoose()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(findPermanents(player1, "Clue")).hasSize(1);
        assertThat(findPermanents(player1, "Food")).hasSize(1);
    }

    @Test
    @DisplayName("Investigating with Briarbridge Tracker creates one of each token instead")
    void replacesClueWithOneOfEachToken() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.setHand(player1, List.of(new BriarbridgeTracker()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        assertThat(findPermanents(player1, "Clue")).hasSize(1);
        assertThat(findPermanents(player1, "Food")).hasSize(1);
    }

    @Test
    @DisplayName("Two Manufactors turn one Treasure into three of each token")
    void multipleManufactorsCompoundTheReplacement() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.setHand(player1, List.of(new WilyGoblin()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Treasure")).hasSize(3);
        assertThat(findPermanents(player1, "Clue")).hasSize(3);
        assertThat(findPermanents(player1, "Food")).hasSize(3);
    }

    @Test
    @DisplayName("Does not replace tokens an opponent creates")
    void doesNotReplaceTokensCreatedByOpponent() {
        harness.addToBattlefield(player2, new AcademyManufactor());
        harness.setHand(player1, List.of(new GildedGoose()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Food")).isOne();
        assertThat(countPermanents(player1, "Clue")).isZero();
        assertThat(countPermanents(player1, "Treasure")).isZero();
        assertThat(countPermanents(player2, "Food")).isZero();
        assertThat(countPermanents(player2, "Clue")).isZero();
        assertThat(countPermanents(player2, "Treasure")).isZero();
    }

    @Test
    @DisplayName("Three Manufactors turn one Food into nine of each token")
    void threeManufactorsCreateNineOfEachToken() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.setHand(player1, List.of(new GildedGoose()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Food")).isEqualTo(9);
        assertThat(countPermanents(player1, "Clue")).isEqualTo(9);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(9);
    }

    @Test
    @DisplayName("Creating a token copy of a Food creates one of each token instead")
    void replacesCopyOfFoodTokenWithOneOfEach() {
        harness.setHand(player1, List.of(new GildedGoose(), new SecondHarvest()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0);

        assertThat(countPermanents(player1, "Food")).isEqualTo(2);
        assertThat(countPermanents(player1, "Clue")).isOne();
        assertThat(countPermanents(player1, "Treasure")).isOne();
    }

    @Test
    @DisplayName("Xorn adds one Treasure to the tokens created instead of a Food")
    void xornAddsTreasureToManufactorReplacementOfFood() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new Xorn());
        harness.setHand(player1, List.of(new GildedGoose()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Food")).isOne();
        assertThat(countPermanents(player1, "Clue")).isOne();
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }

    @Test
    @DisplayName("With Doubling Season every order ends in the same tokens, so the player is not asked")
    void doublingSeasonDoublesEachKindWithoutAPrompt() {
        harness.addToBattlefield(player1, new AcademyManufactor());
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.setHand(player1, List.of(new WilyGoblin()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(countPermanents(player1, "Clue")).isEqualTo(2);
        assertThat(countPermanents(player1, "Food")).isEqualTo(2);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(2);
    }
}
