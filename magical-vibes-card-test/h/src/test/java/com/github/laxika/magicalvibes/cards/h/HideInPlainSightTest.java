package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.cards.r.RenataCalledToTheHunt;
import com.github.laxika.magicalvibes.cards.a.AuthorityOfTheConsuls;
import com.github.laxika.magicalvibes.cards.a.ArchelosLagoonMystic;
import com.github.laxika.magicalvibes.cards.f.FranticScapegoat;
import java.util.ArrayList;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.event.GameEventEnvelope;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.r.RubblebeltMaverick;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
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
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HideInPlainSight.class, Forest.class, GrizzlyBears.class, Island.class, LlanowarElves.class, Shock.class,
        RubblebeltMaverick.class, GrafdiggersCage.class, FranticScapegoat.class, ArchelosLagoonMystic.class,
        AuthorityOfTheConsuls.class, RenataCalledToTheHunt.class, CorpsejackMenace.class, HardenedScales.class})
class HideInPlainSightTest extends BaseCardTest {

    @Test
    void cloaksExactlyTwoOfTheTopFiveAndBottomsTheRestRandomly() {
        Card bears = new GrizzlyBears();
        Card forest = new Forest();
        Card shock = new Shock();
        Card island = new Island();
        Card elves = new LlanowarElves();
        harness.setLibrary(player1, List.of(bears, forest, shock, island, elves));
        harness.castFromHand(player1, new HideInPlainSight(), "{3}{G}");
        harness.passBothPriorities();

        PendingInteraction.LibraryRevealChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.minCount()).isEqualTo(2);
        assertThat(choice.maxCount()).isEqualTo(2);

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), forest.getId()));

        List<Permanent> cloaked = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isCloaked)
                .toList();
        assertThat(cloaked).hasSize(2);
        assertThat(cloaked).extracting(Permanent::getCard)
                .containsExactlyInAnyOrder(bears, forest);
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(shock, island, elves);
    }

    @Test
    void leavesCardsBelowTheTopFiveInOrderAboveTheBottomedCards() {
        Card creature = new RubblebeltMaverick();
        Card forest = new Forest();
        Card shock = new Shock();
        Card island = new Island();
        Card otherForest = new Forest();
        Card untouchedFirst = new Island();
        Card untouchedSecond = new Shock();
        harness.setLibrary(player1, List.of(creature, forest, shock, island, otherForest,
                untouchedFirst, untouchedSecond));
        beginResolution();

        harness.handleMultipleCardsChosen(player1, List.of(creature.getId(), forest.getId()));

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(5);
        assertThat(library.subList(0, 2)).containsExactly(untouchedFirst, untouchedSecond);
        assertThat(library.subList(2, 5)).containsExactlyInAnyOrder(shock, island, otherForest);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Hide in Plain Sight");
    }

    @Test
    void mustChooseTwoWhenAtLeastTwoCardsAreAvailable() {
        Card first = new Forest();
        Card second = new Island();
        harness.setLibrary(player1, List.of(first, second, new Shock()));
        beginResolution();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(first.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Cloaks the only card in a short library")
    void cloaksTheOnlyCardInAShortLibrary() {
        Card card = new Shock();
        harness.setLibrary(player1, List.of(card));
        beginResolution();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        Permanent cloaked = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(cloaked.getCard()).isSameAs(card);
        assertThat(cloaked.isCloaked()).isTrue();
        assertThat(gqs.getEffectivePower(gd, cloaked)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, cloaked)).isEqualTo(2);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    void emptyLibraryResolvesWithoutAChoice() {
        harness.setLibrary(player1, List.of());
        beginResolution();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Hide in Plain Sight");
    }

    @Test
    @DisplayName("Creature turns face up for its mana cost without triggering its enter ability")
    void creatureTurnsFaceUpForItsManaCostWithoutTriggeringItsEnterAbility() {
        Card creature = new RubblebeltMaverick();
        Card land = new Forest();
        harness.setLibrary(player1, List.of(creature, land));
        beginResolution();
        Permanent cloaked = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(cloaked.isCloaked()).isTrue();
        assertThat(gqs.getEffectivePower(gd, cloaked)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, cloaked)).isEqualTo(2);
        assertThat(cloaked.isTapped()).isFalse();
        assertThat(cloaked.isSummoningSick()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.turnFaceUp(player1, 0);

        assertThat(cloaked.isFaceDown()).isFalse();
        assertThat(cloaked.isCloaked()).isFalse();
        assertThat(gqs.getEffectivePower(gd, cloaked)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, cloaked)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Creature cannot turn face up without paying its mana cost")
    void creatureCannotTurnFaceUpWithoutPayingItsManaCost() {
        Card creature = new RubblebeltMaverick();
        Card land = new Forest();
        harness.setLibrary(player1, List.of(creature, land));
        beginResolution();

        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().isCloaked()).isTrue();
    }

    @Test
    @DisplayName("Noncreature cards cannot turn face up for mana")
    void noncreatureCardsCannotTurnFaceUpForMana() {
        Card land = new Forest();
        Card instant = new Shock();
        harness.setLibrary(player1, List.of(land, instant));
        beginResolution();
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.turnFaceUp(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.turnFaceUp(player1, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .allMatch(Permanent::isCloaked);
    }

    @Test
    @DisplayName("Ward counters an opponent's spell when payment is declined")
    void wardCountersAnOpponentsSpellWhenPaymentIsDeclined() {
        Card first = new Forest();
        Card second = new Island();
        harness.setLibrary(player1, List.of(first, second));
        beginResolution();
        Permanent cloaked = gd.playerBattlefields.get(player1.getId()).getFirst();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castInstant(player2, 0, cloaked.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(cloaked);
        assertThat(cloaked.isCloaked()).isTrue();
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("Does not reveal the identities of cloaked cards in the public log")
    void doesNotRevealTheIdentitiesOfCloakedCardsInThePublicLog() {
        Card creature = new RubblebeltMaverick();
        Card land = new Island();
        harness.setLibrary(player1, List.of(creature, land));
        beginResolution();

        assertThat(gd.gameLog).noneMatch(entry -> entry.plainText().contains("Rubblebelt Maverick")
                || entry.plainText().contains("Island"));
    }

    @Test
    @DisplayName("With Grafdigger's Cage on the battlefield, no card can be chosen to be cloaked")
    void cagePreventsEvenNoncreatureCardsFromBeingCloaked() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Card first = new Forest();
        Card second = new Shock();
        harness.setLibrary(player1, List.of(first, second));
        beginResolution();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(first, second);
    }

    private void beginResolution() {
        harness.castFromHand(player1, new HideInPlainSight(), "{3}{G}");
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("The looked-at cards stay in the library until they are cloaked, one at a time")
    void cloaksTheChosenCardsOneAtATime() {
        Permanent scapegoat = harness.addToBattlefieldAndReturn(player1, new FranticScapegoat());
        scapegoat.setSuspected(true);
        Card first = new GrizzlyBears();
        Card second = new Forest();
        Card third = new Shock();
        harness.setLibrary(player1, List.of(first, second, third));
        beginResolution();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(first, second, third);

        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));

        // "Whenever one or more other creatures you control enter" sees two events.
        assertThat(gd.stack).hasSize(2)
                .allMatch(entry -> entry.getCard() instanceof FranticScapegoat);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
    }

    @Test
    @DisplayName("Two cards that have to be cloaked are shown to their player alone")
    void cardsCloakedUnaskedAreShownToTheirPlayer() throws Exception {
        Card first = new GrizzlyBears();
        Card second = new Forest();
        harness.setLibrary(player1, List.of(first, second));
        List<GameEventEnvelope> looks = new ArrayList<>();

        try (AutoCloseable ignored = harness.subscribeToGameEvents(batch -> batch.events().stream()
                .filter(event -> event.fact() instanceof GameEventFact.PrivateReveal)
                .forEach(looks::add))) {
            beginResolution();
        }

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2).allMatch(Permanent::isCloaked);
        assertThat(looks).singleElement().satisfies(look -> {
            assertThat(((GameEventFact.PrivateReveal) look.fact()).cards())
                    .extracting(GameEventFact.CardSnapshot::cardId).containsExactly(first.getId(), second.getId());
            assertThat(look.audience().playerIds()).containsExactly(player1.getId());
        });
    }

    @Test
    @DisplayName("The second card is cloaked only after the choice about how the first one enters")
    void secondCardWaitsForTheFirstOnesChoice() {
        harness.addToBattlefield(player1, new ArchelosLagoonMystic());
        harness.addToBattlefield(player2, new AuthorityOfTheConsuls());
        Card first = new GrizzlyBears();
        Card second = new Forest();
        Card third = new Shock();
        harness.setLibrary(player1, List.of(first, second, third));
        beginResolution();
        harness.handleMultipleCardsChosen(player1, List.of(first.getId(), second.getId()));

        harness.handleListChoice(player1, "Untapped");
        assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isCloaked)
                .extracting(Permanent::getCard).containsExactly(first);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(second, third);
        harness.handleListChoice(player1, "Tapped");

        assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isCloaked)
                .extracting(Permanent::getCard, Permanent::isTapped)
                .containsExactly(tuple(first, false), tuple(second, true));
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(third);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The second card is cloaked only after the order of what changes the first one's counters was chosen")
    void secondCardWaitsForTheFirstOnesCounterOrder() {
        harness.addToBattlefield(player1, new RenataCalledToTheHunt());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new CorpsejackMenace());
        Card first = new GrizzlyBears();
        Card second = new Forest();
        harness.setLibrary(player1, List.of(first, second));
        beginResolution();

        for (int answered = 0; answered < 2; answered++) {
            assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isCloaked).hasSize(answered);
            PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(order.context()).isInstanceOf(ChoiceContext.EntryCounterReplacementOrder.class);
            harness.handleListChoice(player1, order.options().getFirst());
        }

        assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(Permanent::isCloaked)
                .extracting(Permanent::getCard).containsExactly(first, second);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
