package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CarefulStudy;
import com.github.laxika.magicalvibes.cards.c.CleansingWildfire;
import com.github.laxika.magicalvibes.cards.l.LeoninArbiter;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.cards.s.StoneworkPuma;
import com.github.laxika.magicalvibes.cards.s.SagesOfTheAnima;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.TestCards;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchmageAscension.class, StoneworkPuma.class, Island.class, SagesOfTheAnima.class, LeoninArbiter.class,
        PsychogenicProbe.class})
class ArchmageAscensionTest extends BaseCardTest {

    @Test
    @DisplayName("Two draws before an end step offer a quest counter")
    void twoDrawsOfferQuestCounter() {
        Permanent ascension = addAscension();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new StoneworkPuma(), new Island(), new StoneworkPuma()));

        draw(player1);
        draw(player1);
        advanceToEndStep(player2);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(ascension.getCounterCount(CounterType.QUEST)).isEqualTo(1);
    }

    @Test
    @DisplayName("One draw does not trigger the quest counter ability")
    void oneDrawDoesNotOfferQuestCounter() {
        Permanent ascension = addAscension();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new StoneworkPuma(), new Island()));

        draw(player1);
        advanceToEndStep(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(ascension.getCounterCount(CounterType.QUEST)).isZero();
    }

    @Test
    @DisplayName("Six quest counters offer a library search instead of a draw")
    void sixQuestCountersReplaceDrawWithSearch() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 6);
        harness.setHand(player1, List.of());
        StoneworkPuma puma = new StoneworkPuma();
        Island island = new Island();
        harness.setLibrary(player1, new ArrayList<>(List.of(island, puma)));

        draw(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(island, puma);

        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(puma);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("Fewer than six quest counters allow a normal draw")
    void fewerThanSixQuestCountersDrawNormally() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 5);
        harness.setHand(player1, List.of());
        StoneworkPuma puma = new StoneworkPuma();
        harness.setLibrary(player1, List.of(puma, new Island()));

        draw(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(puma);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The replacement affects only the enchantment's controller")
    void replacementOnlyAffectsController() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 6);
        harness.setHand(player2, List.of());
        StoneworkPuma puma = new StoneworkPuma();
        harness.setLibrary(player2, List.of(puma, new Island()));

        draw(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(puma);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player2.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Two draws by an opponent do not trigger the quest counter ability")
    void opponentDrawsDoNotOfferQuestCounter() {
        Permanent ascension = addAscension();
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Island(), new Island(), new Island()));

        draw(player2);
        draw(player2);
        advanceToEndStep(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(ascension.getCounterCount(CounterType.QUEST)).isZero();
    }

    @Test
    @DisplayName("A card found instead of a draw does not count toward the two cards drawn this turn")
    void replacedDrawDoesNotCountTowardQuestCounter() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 6);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));

        draw(player1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        draw(player1);
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        advanceToEndStep(player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(ascension.getCounterCount(CounterType.QUEST)).isEqualTo(6);
    }

    @Test
    @DisplayName("With two active copies, using one replaces the draw and leaves nothing for the other to replace")
    void secondCopyDoesNotApplyToReplacedDraw() {
        addAscension().setCounterCount(CounterType.QUEST, 6);
        addAscension().setCounterCount(CounterType.QUEST, 6);
        harness.setHand(player1, List.of());
        Island island = new Island();
        StoneworkPuma puma = new StoneworkPuma();
        harness.setLibrary(player1, List.of(island, puma));

        draw(player1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(puma);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(island);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("The controller may decline to put a quest counter on it")
    void mayDeclineQuestCounter() {
        Permanent ascension = addAscension();
        harness.setLibrary(player1, List.of(new Island(), new Island(), new Island()));
        draw(player1);
        draw(player1);
        advanceToEndStep(player1);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(ascension.getCounterCount(CounterType.QUEST)).isZero();
    }

    @Test
    @DisplayName("Declining the search draws the card normally")
    void mayDeclineReplacementAndDrawNormally() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 7);
        Island island = new Island();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(island));
        draw(player1);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(island);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Searching an empty library instead of drawing from it does not lose the game")
    void emptyLibrarySearchReplacesDrawWithoutLosing() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 6);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of());
        draw(player1);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Each draw of a two-card draw can be replaced or declined on its own")
    void eachDrawInMultipleDrawsCanBeReplacedIndependently() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 6);
        Island first = new Island();
        Island second = new Island();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(first, second));
        harness.inMutationScope(() -> {
            harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2);
            harness.getPlayerInputService().processNextMayAbility(gd);
        });

        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first, second);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @CardUsed({ArchmageAscension.class, StoneworkPuma.class, SagesOfTheAnima.class})
    @DisplayName("The controller chooses between it and another draw replacement, and declining it lets the other apply")
    void controllerChoosesBetweenCompetingDrawReplacements() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 6);
        harness.addToBattlefield(player1, new SagesOfTheAnima());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new StoneworkPuma()));

        draw(player1);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder("Archmage Ascension", "Sages of the Anima");
        harness.handleListChoice(player1, "Archmage Ascension");
        harness.handleMayAbilityChosen(player1, false);
        harness.assertInHand(player1, "Stonework Puma");
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    private Permanent addAscension() {
        return harness.addToBattlefieldAndReturn(player1, new ArchmageAscension());
    }

    private void draw(Player player) {
        harness.inMutationScope(() -> {
            harness.getDrawService().resolveDrawCard(gd, player.getId());
            harness.getPlayerInputService().processNextMayAbility(gd);
        });
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.withAutoStop(TurnStep.END_STEP, () -> {
            harness.passBothPriorities();
            if (!gd.interaction.isAwaitingInput() && !gd.stack.isEmpty()) {
                harness.passBothPriorities();
            }
        });
    }

    @Test
    @DisplayName("A face-down Archmage Ascension has no text, so six quest counters offer no search")
    void faceDownAscensionOffersNoSearch() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 6);
        ascension.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        harness.setHand(player1, List.of());
        StoneworkPuma puma = new StoneworkPuma();
        harness.setLibrary(player1, List.of(puma, new Island()));

        draw(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(puma);
    }

    @Test
    @DisplayName("A player who can't search isn't offered the search: the card is drawn and nothing is shuffled")
    void preventedSearchIsNotOfferedAndTheCardIsDrawn() {
        Permanent ascension = addAscension();
        ascension.setCounterCount(CounterType.QUEST, 6);
        harness.addToBattlefield(player2, new LeoninArbiter());
        harness.addToBattlefield(player2, new PsychogenicProbe());
        harness.setHand(player1, List.of());
        StoneworkPuma puma = new StoneworkPuma();
        harness.setLibrary(player1, List.of(puma, new Island()));

        draw(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(puma);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).isEmpty();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("A draw replaced by a search after a battlefield search keeps the two searches apart")
    @CardUsed({CleansingWildfire.class})
    void drawReplacedAfterABattlefieldSearch() {
        addAscension().setCounterCount(CounterType.QUEST, 6);
        Permanent doomed = harness.addToBattlefieldAndReturn(player1, new Island());
        Card fetched = new Island();
        Card puma = new StoneworkPuma();
        harness.setLibrary(player1, new ArrayList<>(List.of(puma, fetched, new StoneworkPuma())));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new CleansingWildfire()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castSorcery(player1, 0, doomed.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        Permanent land = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getId().equals(fetched.getId())).findFirst().orElseThrow();
        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).hasSize(2);
        harness.handleCardChosen(player1, search.params().cards().indexOf(puma));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(puma);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A draw replaced by a battlefield search moves the found land before the drawing spell goes on")
    @CardUsed({CarefulStudy.class})
    void drawReplacedByABattlefieldSearch() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new StoneworkPuma());
        TestCards.mutableCard(source).addStaticEffect(DrawReplacementEffect.instead(new SearchLibraryEffect(
                CardPredicateUtils.basicLand(), LibrarySearchDestination.BATTLEFIELD_TAPPED)));
        harness.setLibrary(player1, new ArrayList<>(List.of(new Island(), new Island(), new StoneworkPuma())));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new CarefulStudy(), new StoneworkPuma(), new StoneworkPuma()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(findPermanents(player1, "Island")).hasSize(1).allMatch(Permanent::isTapped);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);

        harness.handleCardChosen(player1, 0);
        assertThat(findPermanents(player1, "Island")).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);

        harness.handleCardChosen(player1, 0);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
