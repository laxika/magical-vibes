package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.c.CookingCampsite;
import com.github.laxika.magicalvibes.cards.d.DwarvenCastleGuard;
import com.github.laxika.magicalvibes.cards.e.EsperTerra;
import com.github.laxika.magicalvibes.cards.f.FireMagic;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.s.SidequestCatchAFish;
import com.github.laxika.magicalvibes.cards.s.SummonGFIfrit;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Island.class, TerraMagicalAdept.class, EsperTerra.class, SidequestCatchAFish.class,
        CookingCampsite.class, Forest.class, DwarvenCastleGuard.class, SummonGFIfrit.class, FireMagic.class})
class TerraMagicalAdeptTest extends BaseCardTest {

    @Test
    @DisplayName("Entering mills five cards and offers an enchantment card milled this way")
    void entersByMillingFiveAndOffersAnEnchantmentFromThoseCards() {
        SidequestCatchAFish enchantment = new SidequestCatchAFish();
        harness.setLibrary(player1, List.of(
                enchantment, new FireMagic(), new DwarvenCastleGuard(), new Forest(), new FireMagic()));
        harness.castFromHand(player1, new TerraMagicalAdept(), "{1}{R}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(enchantment);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(enchantment.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Trance returns Terra transformed with its first lore counter")
    void tranceTransformsTerraIntoEsperTerraWithItsFirstLoreCounter() {
        Permanent terra = addReadyTerra();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(terra), null, null);
        harness.passBothPriorities();

        Permanent transformed = findPermanent(player1, EsperTerra.class);
        assertThat(transformed.isTransformed()).isTrue();
        assertThat(transformed.getCounterCount(CounterType.LORE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A copy chapter's non-Saga token gains haste, asks no number and is sacrificed at the next end step")
    void chaptersCopyAnEnchantmentWithHasteAndSacrificeItAtTheNextEndStep() {
        Permanent terra = addEsperTerraWithLore(0);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SidequestCatchAFish());

        advanceToNextChapter();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(gqs.hasKeyword(gd, token, Keyword.HASTE)).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(token.getCounterCount(CounterType.LORE)).isZero();
        assertThat(terra.getCounterCount(CounterType.LORE)).isEqualTo(1);
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(token);
    }

    @Test
    @DisplayName("A copied Saga asks for up to three more lore counters")
    void copiedSagaCanChooseUpToThreeAdditionalLoreCounters() {
        addEsperTerraWithLore(0);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SummonGFIfrit());

        advanceToNextChapter();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(token.getCounterCount(CounterType.LORE)).isEqualTo(1);
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.context()).isEqualTo(new ChoiceContext.SpellNumberChoice(player1.getId()));
        assertThat(choice.options()).containsExactly("0", "1", "2", "3");

        harness.handleListChoice(player1, "0");
        assertThat(token.getCounterCount(CounterType.LORE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The fourth chapter adds two mana of each color and returns Terra front face up")
    void fourthChapterAddsTwoOfEachColorAndReturnsToTheFrontFace() {
        addEsperTerraWithLore(3);

        advanceToNextChapter();
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(2);
        Permanent returned = findPermanent(player1, TerraMagicalAdept.class);
        assertThat(returned.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("The enchantment from a short library's mill can be declined")
    void canDeclineAnEnchantmentFromAShortLibrary() {
        SidequestCatchAFish enchantment = new SidequestCatchAFish();
        harness.setLibrary(player1, List.of(enchantment, new Forest()));
        harness.castFromHand(player1, new TerraMagicalAdept(), "{1}{R}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        chooseOfferedCards(player1);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(enchantment);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(enchantment);
    }

    @Test
    @DisplayName("An enchantment already in the graveyard is not offered")
    void cannotReturnAnEnchantmentAlreadyInTheGraveyard() {
        SidequestCatchAFish oldEnchantment = new SidequestCatchAFish();
        harness.setGraveyard(player1, List.of(oldEnchantment));
        harness.setLibrary(player1, List.of(new Forest(), new FireMagic()));
        harness.castFromHand(player1, new TerraMagicalAdept(), "{1}{R}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(oldEnchantment);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(oldEnchantment);
    }

    @Test
    @DisplayName("Only one of several milled enchantments is returned")
    void canReturnOnlyOneOfMultipleMilledEnchantments() {
        SidequestCatchAFish first = new SidequestCatchAFish();
        SummonGFIfrit second = new SummonGFIfrit();
        harness.setLibrary(player1, List.of(first, second, new Forest()));
        harness.castFromHand(player1, new TerraMagicalAdept(), "{1}{R}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId()).stream()
                .filter(card -> card == first || card == second)).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Trance can be activated only as a sorcery")
    void tranceCannotBeActivatedOutsideAMainPhase() {
        Permanent terra = addReadyTerra();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(terra), null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The second and third chapters also copy an enchantment")
    void secondAndThirdChaptersAlsoCopyEnchantments() {
        for (int startingLore = 1; startingLore <= 2; startingLore++) {
            gd.playerBattlefields.get(player1.getId()).clear();
            gd.stack.clear();
            addEsperTerraWithLore(startingLore);
            Permanent target = harness.addToBattlefieldAndReturn(player1, new SidequestCatchAFish());
            advanceToNextChapter();
            harness.handlePermanentChosen(player1, target.getId());
            harness.passBothPriorities();

            assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                    .filter(permanent -> permanent.getCard().isToken())).hasSize(1);
        }
    }

    @Test
    @DisplayName("The chosen lore counters are put on the copied Saga as the chapter resolves")
    void sagaCountersAreChosenDuringTheCopyChapterResolution() {
        addEsperTerraWithLore(0);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SummonGFIfrit());
        advanceToNextChapter();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "3");
        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).findFirst().orElseThrow();
        assertThat(token.getCounterCount(CounterType.LORE)).isEqualTo(4);
    }

    @Test
    @DisplayName("A chapter can't target an opponent's or a legendary enchantment")
    void chapterCannotCopyAnOpponentsEnchantmentOrLegendaryEnchantment() {
        Permanent terra = addEsperTerraWithLore(0);
        Permanent opponentEnchantment = harness.addToBattlefieldAndReturn(player2, new SidequestCatchAFish());
        Permanent legalTarget = harness.addToBattlefieldAndReturn(player1, new SidequestCatchAFish());
        advanceToNextChapter();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, opponentEnchantment.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, terra.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, legalTarget.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())).hasSize(1);
    }

    @Test
    @DisplayName("Returning front face up mills again")
    void returningFrontFaceTriggersMillingAgain() {
        addEsperTerraWithLore(3);
        SidequestCatchAFish enchantment = new SidequestCatchAFish();
        harness.setLibrary(player1, List.of(enchantment, new Forest(), new FireMagic(),
                new DwarvenCastleGuard(), new Forest()));
        advanceToNextChapter();
        harness.passBothPriorities();
        harness.passBothPriorities();
        chooseOfferedCards(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(enchantment);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("Trance returns a stolen Terra under its owner's control")
    void tranceReturnsStolenTerraUnderItsOwnersControl() {
        TerraMagicalAdept card = new TerraMagicalAdept();
        card.setOwnerId(player2.getId());
        Permanent terra = harness.addToBattlefieldAndReturn(player1, card);
        terra.setSummoningSick(false);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(terra), null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(terra);
        Permanent returned = findPermanent(player2, EsperTerra.class);
        assertThat(returned.getCounterCount(CounterType.LORE)).isEqualTo(1);
        assertThat(returned.isSummoningSick()).isTrue();
    }

    @Test
    @DisplayName("The copy is sacrificed at your next end step, not an opponent's")
    void copiedEnchantmentSurvivesOpponentsEndStepUntilYourNextEndStep() {
        // The copied Sidequest asks at each upkeep only when the top card is an artifact or creature; keep the random
        // opening hand and library out of these step-driven passes.
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        harness.setLibrary(player2, List.of(new Island(), new Island(), new Island()));
        addEsperTerraWithLore(0);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SidequestCatchAFish());
        advanceToNextChapter();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        Permanent token = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).findFirst().orElseThrow();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.END_STEP);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(token);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(token);
    }

    private Permanent addReadyTerra() {
        Permanent terra = harness.addToBattlefieldAndReturn(player1, new TerraMagicalAdept());
        terra.setSummoningSick(false);
        return terra;
    }

    private Permanent addEsperTerraWithLore(int loreCounters) {
        TerraMagicalAdept front = new TerraMagicalAdept();
        Permanent terra = new Permanent(front);
        terra.setCard(front.getBackFaceCard());
        terra.setTransformed(true);
        terra.setSummoningSick(false);
        terra.setCounterCount(CounterType.LORE, loreCounters);
        gd.playerBattlefields.get(player1.getId()).add(terra);
        return terra;
    }

    private void advanceToNextChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    private Permanent findPermanent(com.github.laxika.magicalvibes.model.Player player, Class<?> cardClass) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> cardClass.isInstance(permanent.getCard()))
                .findFirst()
                .orElseThrow();
    }
}
