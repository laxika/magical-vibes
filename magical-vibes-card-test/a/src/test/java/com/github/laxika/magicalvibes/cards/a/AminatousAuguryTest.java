package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BurnishedHart;
import com.github.laxika.magicalvibes.cards.e.ElvishMystic;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.p.PropheticPrism;
import com.github.laxika.magicalvibes.cards.z.ZanarkandAncientMetropolis;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AminatousAugury.class, Forest.class, ElvishMystic.class, PropheticPrism.class, BurnishedHart.class,
        Mulldrifter.class, ZanarkandAncientMetropolis.class})
class AminatousAuguryTest extends BaseCardTest {

    @Test
    @DisplayName("Puts an optional land onto the battlefield and permits one later spell per type")
    void choosesLandAndOneSpellPerType() {
        Forest forest = new Forest();
        ElvishMystic firstMystic = new ElvishMystic();
        ElvishMystic secondMystic = new ElvishMystic();
        PropheticPrism prism = new PropheticPrism();
        cast(List.of(forest, firstMystic, secondMystic, prism));

        assertThat(activeChoice().offeredCardType()).isEqualTo(CardType.LAND);
        harness.handleMultipleCardsChosen(player1, List.of(forest.getId()));
        assertThat(harness.getPermanentId(player1, "Forest")).isNotNull();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.stack).isEmpty();

        harness.castFromExile(player1, firstMystic.getId());
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
        assertThat(harness.getPermanentId(player1, "Elvish Mystic")).isNotNull();
        assertThatThrownBy(() -> harness.castFromExile(player1, secondMystic.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.castFromExile(player1, prism.getId());
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == prism);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(secondMystic);
    }

    @Test
    @DisplayName("Declining the land leaves all cards exiled without requiring spell choices")
    void decliningChoicesLeavesCardsExiled() {
        Forest forest = new Forest();
        ElvishMystic mystic = new ElvishMystic();
        PropheticPrism prism = new PropheticPrism();
        cast(List.of(forest, mystic, prism));

        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrder(forest, mystic, prism);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @DisplayName("Without an exiled land, Augury finishes resolving before any spell is cast")
    void noLandDoesNotPromptForImmediateCasting() {
        ElvishMystic mystic = new ElvishMystic();
        cast(List.of(mystic));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(mystic);

        harness.castFromExile(player1, mystic.getId());
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == mystic);
    }

    @Test
    @DisplayName("Only the top eight cards are exiled, and only one land can be put onto the battlefield")
    void exilesExactlyEightCardsAndPutsOnlyOneLandOntoBattlefield() {
        List<Card> library = IntStream.range(0, 9)
                .mapToObj(i -> (Card) new Forest()).toList();
        cast(library);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(library.get(8));
        assertThat(activeChoice().validCardIds()).containsExactlyInAnyOrderElementsOf(
                library.subList(0, 8).stream().map(Card::getId).toList());
        harness.handleMultipleCardsChosen(player1, List.of(library.getFirst().getId()));

        assertThat(countPermanents(player1, "Forest")).isEqualTo(1);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrderElementsOf(library.subList(1, 8));
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @DisplayName("An empty library produces no choices")
    void emptyLibraryFinishesNormally() {
        cast(List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Putting a land onto the battlefield is allowed after the normal land play")
    void landChoiceDoesNotUseALandPlay() {
        harness.setHand(player1, List.of(new Forest()));
        harness.playLand(player1, 0);
        Forest forest = new Forest();
        cast(List.of(forest));

        harness.handleMultipleCardsChosen(player1, List.of(forest.getId()));

        assertThat(countPermanents(player1, "Forest")).isEqualTo(2);
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.pendingEffectResolutionEntry).isNull();
    }

    @Test
    @DisplayName("Cards already in exile are not included in Augury's choices")
    void doesNotOfferPreviouslyExiledCards() {
        Forest oldForest = new Forest();
        ElvishMystic oldMystic = new ElvishMystic();
        harness.setExile(player1, List.of(oldForest, oldMystic));
        Forest forest = new Forest();
        cast(List.of(forest));

        assertThat(activeChoice().validCardIds()).containsExactly(forest.getId());
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThatThrownBy(() -> harness.castFromExile(player1, oldMystic.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrder(oldForest, oldMystic, forest);
    }

    @Test
    @DisplayName("Two artifact creatures can be cast, one as the artifact and one as the creature, but nothing more")
    void multiTypeCardsUseEitherOfTheirTypes() {
        BurnishedHart firstHart = new BurnishedHart();
        BurnishedHart secondHart = new BurnishedHart();
        BurnishedHart thirdHart = new BurnishedHart();
        ElvishMystic mystic = new ElvishMystic();
        PropheticPrism prism = new PropheticPrism();
        cast(List.of(firstHart, secondHart, thirdHart, mystic, prism));

        castFromExileAndResolve(firstHart);
        castFromExileAndResolve(secondHart);

        assertThat(countPermanents(player1, "Burnished Hart")).isEqualTo(2);
        for (Card card : List.of(thirdHart, mystic, prism)) {
            assertThatThrownBy(() -> harness.castFromExile(player1, card.getId()))
                    .isInstanceOf(IllegalStateException.class);
        }
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrder(thirdHart, mystic, prism);
    }

    @Test
    @DisplayName("An artifact creature cast first counts as the artifact when another creature is cast later")
    void earlierMultiTypeSpellLeavesTheOtherTypeOpen() {
        BurnishedHart hart = new BurnishedHart();
        ElvishMystic mystic = new ElvishMystic();
        PropheticPrism prism = new PropheticPrism();
        cast(List.of(hart, mystic, prism));

        castFromExileAndResolve(hart);
        castFromExileAndResolve(mystic);

        harness.assertOnBattlefield(player1, "Burnished Hart");
        harness.assertOnBattlefield(player1, "Elvish Mystic");
        assertThatThrownBy(() -> harness.castFromExile(player1, prism.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The exiled cards still follow their normal timing")
    void exiledSpellsFollowNormalTiming() {
        ElvishMystic mystic = new ElvishMystic();
        PropheticPrism prism = new PropheticPrism();
        cast(List.of(mystic, prism));

        harness.castFromExile(player1, mystic.getId());
        assertThatThrownBy(() -> harness.castFromExile(player1, prism.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);

        harness.castFromExile(player1, prism.getId());
        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == prism);
    }

    @Test
    @DisplayName("A land that wasn't put onto the battlefield can't be played later in the turn")
    void declinedLandCannotBePlayedLater() {
        Forest forest = new Forest();
        cast(List.of(forest));
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN,
                () -> harness.handleMultipleCardsChosen(player1, List.of()));

        assertThatThrownBy(() -> harness.castFromExile(player1, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(forest);
    }

    @Test
    @DisplayName("The permission to cast the exiled cards ends with the turn")
    void permissionEndsWithTheTurn() {
        ElvishMystic mystic = new ElvishMystic();
        cast(List.of(mystic));

        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromExile(player1, mystic.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No permission");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(mystic);
    }

    @Test
    @DisplayName("A land card with an Adventure can be cast as its Adventure for the sorcery type (CR 716.3a)")
    void adventureOfExiledLandCanBeCast() {
        ZanarkandAncientMetropolis zanarkand = new ZanarkandAncientMetropolis();
        cast(List.of(zanarkand));
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN,
                () -> harness.handleMultipleCardsChosen(player1, List.of()));

        harness.castAdventureFromExile(player1, zanarkand.getId());
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);

        assertThat(countPermanents(player1, "Hero")).isEqualTo(1);
    }

    @Test
    @DisplayName("An exiled card can't be cast for its evoke cost, only without paying its mana cost")
    void exiledCardCannotBeEvoked() {
        Mulldrifter mulldrifter = new Mulldrifter();
        cast(List.of(mulldrifter));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castNaming(HandAlternativeCost.PRINTED_ID,
                () -> harness.castFromExile(player1, mulldrifter.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(mulldrifter);
    }

    @Test
    @DisplayName("After a creature spell is cast, the other exiled creature cards are no longer offered as castable")
    void usedCardTypeIsNoLongerOffered() {
        ElvishMystic firstMystic = new ElvishMystic();
        ElvishMystic secondMystic = new ElvishMystic();
        PropheticPrism prism = new PropheticPrism();
        cast(List.of(firstMystic, secondMystic, prism));

        castFromExileAndResolve(firstMystic);

        assertThat(harness.publishedGameState(player1).playableExileCards())
                .extracting(view -> view.id())
                .containsExactly(prism.getId());
    }

    private void castFromExileAndResolve(Card card) {
        harness.castFromExile(player1, card.getId());
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
    }

    private PendingInteraction.AminatousAuguryChoice activeChoice() {
        return (PendingInteraction.AminatousAuguryChoice) gd.interaction.activeInteraction();
    }

    private void cast(List<Card> library) {
        harness.setLibrary(player1, library);
        harness.castFromHand(player1, new AminatousAugury(), "{6}{U}{U}");
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, harness::passBothPriorities);
    }
}
