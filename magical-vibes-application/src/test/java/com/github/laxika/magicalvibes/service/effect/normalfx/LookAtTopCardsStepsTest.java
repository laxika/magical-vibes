package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.event.GameEventEnvelope;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsBackToBackEffect;
import com.github.laxika.magicalvibes.model.effect.HideawayEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("A look whose cards are chosen in the search window")
@CardUsed({Forest.class, GrizzlyBears.class, Island.class, LlanowarElves.class, Shock.class, GrafdiggersCage.class})
class LookAtTopCardsStepsTest extends BaseCardTest {

    private static final CardPredicate CREATURE = new CardTypePredicate(CardType.CREATURE);

    private final Card bears = new GrizzlyBears();
    private final Card elves = new LlanowarElves();
    private final Card forest = new Forest();
    private final Card shock = new Shock();
    private final Card unseen = new Island();

    @BeforeEach
    void emptyHand() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(forest, bears, elves, shock, unseen));
    }

    @Test
    @DisplayName("Offers only the matching cards and shows the others with them, all still in the library")
    void offersMatchingCardsAndShowsTheRest() {
        resolve(LookAtTopCardsEffect.mayRevealOneToHandRestOnBottom(4, CREATURE));

        assertThat(search().params().cards()).containsExactly(bears, elves);
        assertThat(search().params().sourceCards()).containsExactly(forest, bears, elves, shock);
        assertThat(search().params().canFailToFind()).isTrue();
        assertThat(search().params().prompt()).isEqualTo(
                "You may reveal a creature card from among them and put it into your hand.");
        assertThat(library()).containsExactly(forest, bears, elves, shock, unseen);
    }

    @Test
    @DisplayName("The revealed card goes to the hand and the rest to the bottom in the order the player gives them")
    void revealedCardToHandRestOnBottom() {
        resolve(LookAtTopCardsEffect.mayRevealOneToHandRestOnBottom(4, CREATURE));

        choose(1);

        assertThat(hand()).containsExactly(elves);
        assertThat(log()).anyMatch(line -> line.contains("reveals Llanowar Elves"));
        order(2, 0, 1);
        assertThat(library()).containsExactly(unseen, shock, forest, bears);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Declining puts every looked-at card on the bottom")
    void decliningBottomsEverything() {
        resolve(LookAtTopCardsEffect.mayRevealOneToHandRestOnBottom(4, CREATURE));

        choose(-1);

        order(0, 1, 2, 3);
        assertThat(hand()).isEmpty();
        assertThat(library()).containsExactly(unseen, forest, bears, elves, shock);
    }

    @Test
    @DisplayName("With no card to choose nothing is asked but the order of the rest")
    void nothingToChoose() {
        resolve(LookAtTopCardsEffect.mayRevealOneToHandRestOnBottom(1, CREATURE));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(library()).containsExactly(bears, elves, shock, unseen, forest);
    }

    @Test
    @DisplayName("A publicly revealed look names every card, and the unchosen ones go to the graveyard")
    void publicRevealRestToGraveyard() {
        resolve(LookAtTopCardsEffect.mayRevealOneToHandRestToGraveyard(4, CREATURE));

        assertThat(log()).anyMatch(line -> line.contains("reveals Forest, Grizzly Bears, Llanowar Elves, Shock"));
        choose(0);

        assertThat(hand()).containsExactly(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest, elves, shock);
        assertThat(library()).containsExactly(unseen);
    }

    @Test
    @DisplayName("One card must go into the hand and the rest back on top in the order the player gives them")
    void oneToHandRestOnTop() {
        resolve(LookAtTopCardsEffect.chooseOneToHandRestOnTop(3));

        assertThat(search().params().canFailToFind()).isFalse();
        choose(1);

        assertThat(hand()).containsExactly(bears);
        assertThat(log()).noneMatch(line -> line.contains("Grizzly Bears"));
        order(1, 0);
        assertThat(library()).containsExactly(elves, forest, shock, unseen);
    }

    @Test
    @DisplayName("A chosen permanent card enters the battlefield before the rest go to the bottom")
    void ontoBattlefield() {
        resolve(LookAtTopCardsEffect.mayPutMatchingOntoBattlefield(4, CREATURE));

        assertThat(search().params().prompt()).isEqualTo("You may put one of these cards onto the battlefield.");
        choose(0);

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard).containsExactly(bears);
        order(0, 1, 2);
        assertThat(library()).containsExactly(unseen, forest, elves, shock);
    }

    @Test
    @DisplayName("A mandatory choice for the battlefield can't be declined, and the rest go to the graveyard")
    void mandatoryOntoBattlefieldRestToGraveyard() {
        resolve(LookAtTopCardsEffect.putOneMatchingOntoBattlefieldRestToGraveyard(4, CREATURE));

        assertThatThrownBy(() -> choose(-1)).isInstanceOf(IllegalStateException.class);
        choose(1);

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard).containsExactly(elves);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest, bears, shock);
    }

    @Test
    @DisplayName("The only looked-at card stays on top unasked when one has to be put there")
    void onlyCardStaysOnTopUnasked() {
        harness.setLibrary(player1, List.of(bears));

        resolve(LookAtTopCardsEffect.putOneOnTopRestOnBottom(3));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(library()).containsExactly(bears);
    }

    @Test
    @DisplayName("One card stays on top without being named and the rest go to the bottom")
    void oneOnTopRestOnBottom() {
        resolve(LookAtTopCardsEffect.putOneOnTopRestOnBottomRandom(new Fixed(3)));

        choose(2);

        assertThat(library()).startsWith(elves, shock, unseen).endsWith(library().getLast())
                .containsExactlyInAnyOrder(forest, bears, elves, shock, unseen);
        assertThat(log()).noneMatch(line -> line.contains("Llanowar Elves"));
    }

    @Test
    @DisplayName("Of two cards picked for the top of the library the later one goes on top, without another question")
    void twoOnTopInTheOrderPicked() {
        resolve(new LookAtTopCardsEffect(new Fixed(4), new Fixed(2), null, LookDestination.GRAVEYARD, false,
                LibrarySearchDestination.TOP_OF_LIBRARY, true));

        assertThat(search().params().prompt()).isEqualTo(
                "You may put up to 2 cards on top of your library. The rest go into your graveyard.");
        choose(3);
        assertThat(search().params().prompt()).isEqualTo(
                "You may put another card on top of your library. The rest go into your graveyard.");
        assertThat(search().params().cards()).containsExactly(forest, bears, elves);
        choose(0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(library()).containsExactly(forest, shock, unseen);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(bears, elves);
    }

    @Test
    @DisplayName("One card goes to the graveyard and the rest back on top")
    void oneToGraveyardRestOnTop() {
        resolve(LookAtTopCardsEffect.putOneIntoGraveyardRestOnTop(2));

        choose(0);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest);
        assertThat(library()).containsExactly(bears, elves, shock, unseen);
    }

    @Test
    @DisplayName("One card is exiled face down, seen by the player who looked, and the rest go to the bottom")
    void faceDownExile() {
        resolve(LookAtTopCardsEffect.exileOneFaceDownRestOnBottom(3));

        choose(0);

        assertThat(gd.isExiledFaceDown(forest.getId())).isTrue();
        assertThat(log()).noneMatch(line -> line.contains("Forest"));
        order(1, 0);
        assertThat(library()).containsExactly(shock, unseen, elves, bears);
    }

    @Test
    @DisplayName("A declined exile is no exile step, and the rest go into the hand")
    void declinedExileRestToHand() {
        resolve(LookAtTopCardsEffect.mayExileOneMatchingRestToHand(3, CREATURE),
                new ConditionalEffect(new HappenedThisWay(StepKind.EXILE), new GainLifeEffect(5)));
        choose(-1);

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(hand()).containsExactly(forest, bears, elves);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A look is no search: a step after it finds nothing searched for")
    void aLookIsNoSearch() {
        resolve(LookAtTopCardsEffect.chooseOneToHandRestOnTop(2),
                new ConditionalEffect(new HappenedThisWay(StepKind.SEARCH), new GainLifeEffect(5)),
                new ConditionalEffect(new HappenedThisWay(StepKind.CHOOSE), new GainLifeEffect(1)));
        choose(0);

        assertThat(gd.getLife(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("\"A creature card and/or a land card\": either may be declined, but not the last one with nothing chosen")
    void atLeastOneOfTheQualities() {
        resolve(LookAtTopCardsOfTargetLibraryEffect.lookingAt(4, Subjects.you()), oneOfTheTwoAtLeast());

        assertThat(search().params().cards()).containsExactly(bears, elves);
        assertThat(search().params().canFailToFind()).isTrue();
        choose(-1);
        assertThat(search().params().cards()).containsExactly(forest);
        assertThat(search().params().canFailToFind()).isFalse();
        choose(0);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Once one card is chosen the second quality may be declined")
    void secondQualityMayBeDeclinedAfterAChoice() {
        resolve(LookAtTopCardsOfTargetLibraryEffect.lookingAt(4, Subjects.you()), oneOfTheTwoAtLeast(),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));

        choose(1);
        assertThat(search().params().canFailToFind()).isTrue();
        choose(-1);
        assertThat(hand()).containsExactly(elves);
    }

    @Test
    @DisplayName("The first quality can't be declined when no card has the second")
    void onlyQualityLeftIsMandatory() {
        harness.setLibrary(player1, List.of(bears, shock));

        resolve(LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, Subjects.you()), oneOfTheTwoAtLeast());

        assertThat(search().params().cards()).containsExactly(bears);
        assertThat(search().params().canFailToFind()).isFalse();
    }

    @Test
    @DisplayName("Hideaway exiles one card face down for the player who looked and puts the rest on the bottom unseen")
    void hideaway() {
        resolve(HideawayEffect.exilingWithSource(3));

        assertThat(search().params().cards()).containsExactly(forest, bears, elves);
        assertThat(search().params().canFailToFind()).isFalse();
        assertThat(library()).hasSize(5);
        choose(1);

        assertThat(gd.isExiledFaceDown(bears.getId())).isTrue();
        assertThat(FaceDownVisibility.mayLookAtExiledCard(gd, bears.getId(), player1.getId())).isTrue();
        assertThat(FaceDownVisibility.mayLookAtExiledCard(gd, bears.getId(), player2.getId())).isFalse();
        assertThat(library()).startsWith(shock, unseen).containsExactlyInAnyOrder(shock, unseen, forest, elves);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(log()).noneMatch(line -> line.contains("Grizzly Bears"));
    }

    @Test
    @DisplayName("Two cards put back to back go to the hand as one card with the front's name and the other as its back")
    void backToBack() {
        resolve(LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, Subjects.you()),
                ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                        .pickingInSearchWindow("Which card is in front?"),
                new PutCardsBackToBackEffect(Subjects.cardsThisWay(StepKind.CHOOSE), Subjects.theRest(StepKind.LOOK)));
        choose(1);

        assertThat(hand()).singleElement().satisfies(card -> {
            assertThat(card.getName()).isEqualTo("Grizzly Bears");
            assertThat(card.isModalDoubleFaced()).isTrue();
            assertThat(card.getBackFaceCard().getName()).isEqualTo("Forest");
        });
        assertThat(library()).containsExactly(elves, shock, unseen);
    }

    @Test
    @DisplayName("With a single card to put back to back that card goes to the hand as it is")
    void backToBackWithOneCard() {
        harness.setLibrary(player1, List.of(bears));

        resolve(LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, Subjects.you()),
                ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                        .pickingInSearchWindow("Which card is in front?"),
                new PutCardsBackToBackEffect(Subjects.cardsThisWay(StepKind.CHOOSE), Subjects.theRest(StepKind.LOOK)));
        if (search() != null) {
            choose(0);
        }

        assertThat(hand()).containsExactly(bears);
        assertThat(library()).isEmpty();
    }

    @Test
    @DisplayName("Of several cards looked at one goes to the hand from a list, all of them in the library until then")
    void oneToHandFromAList() {
        resolve(LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(3)));

        assertThat(list().allCards()).containsExactly(forest, bears, elves);
        assertThat(list().validCardIds()).containsExactly(forest.getId(), bears.getId(), elves.getId());
        assertThat(list().minCount()).isEqualTo(1);
        assertThat(list().maxCount()).isEqualTo(1);
        assertThat(library()).containsExactly(forest, bears, elves, shock, unseen);
        assertThatThrownBy(() -> pick()).isInstanceOf(IllegalStateException.class);
        pick(bears);

        assertThat(hand()).containsExactly(bears);
        assertThat(log()).noneMatch(line -> line.contains("Grizzly Bears"));
        order(1, 0);
        assertThat(library()).containsExactly(shock, unseen, elves, forest);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The only looked-at card goes to the hand unasked and unnamed")
    void onlyCardToHandUnasked() {
        harness.setLibrary(player1, List.of(bears));

        resolve(LookAtTopCardsEffect.chooseOneToHandRestOnBottom(new Fixed(2)));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(hand()).containsExactly(bears);
        assertThat(library()).isEmpty();
        assertThat(log()).noneMatch(line -> line.contains("Grizzly Bears"));
    }

    @Test
    @DisplayName("Two cards go to the hand and the rest to the graveyard together")
    void twoToHandRestToGraveyard() {
        resolve(LookAtTopCardsEffect.chooseNToHandRestToGraveyard(4, 2),
                new GainLifeEffect(new AmountThisWay(StepKind.PUT_INTO_GRAVEYARD)));

        assertThat(list().minCount()).isEqualTo(2);
        assertThatThrownBy(() -> pick(bears)).isInstanceOf(IllegalStateException.class);
        pick(shock, bears);

        assertThat(hand()).containsExactlyInAnyOrder(bears, shock);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest, elves);
        assertThat(library()).containsExactly(unseen);
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("Only the matching cards may be chosen, and with no more than are needed nothing is asked")
    void allMatchingUnasked() {
        resolve(LookAtTopCardsEffect.chooseNToHandRestToGraveyard(4, 4, CREATURE, true));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(hand()).containsExactly(bears, elves);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest, shock);
        assertThat(log()).anyMatch(line -> line.contains("reveals Forest, Grizzly Bears, Llanowar Elves, Shock"));
    }

    @Test
    @DisplayName("With no matching card everything goes to the graveyard")
    void noMatchingCardRestToGraveyard() {
        harness.setLibrary(player1, List.of(forest, shock, unseen));

        resolve(LookAtTopCardsEffect.chooseNToHandRestToGraveyard(2, 1, CREATURE, false));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(hand()).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forest, shock);
        assertThat(library()).containsExactly(unseen);
    }

    @Test
    @DisplayName("\"You may reveal any number\": the chosen cards are revealed, no other card is named")
    void anyNumberRevealed() {
        resolve(LookAtTopCardsEffect.mayRevealAnyNumberToHandRestOnBottom(4, CREATURE));

        assertThat(list().validCardIds()).containsExactly(bears.getId(), elves.getId());
        assertThat(list().allCards()).containsExactly(forest, bears, elves, shock);
        assertThat(list().minCount()).isZero();
        assertThat(list().maxCount()).isEqualTo(2);
        assertThatThrownBy(() -> pick(forest)).isInstanceOf(IllegalStateException.class);
        pick(elves);

        assertThat(hand()).containsExactly(elves);
        assertThat(log()).anyMatch(line -> line.contains("reveals Llanowar Elves"))
                .noneMatch(line -> line.contains("Grizzly Bears") || line.contains("Shock"));
        order(0, 1, 2);
        assertThat(library()).containsExactly(unseen, forest, bears, shock);
    }

    @Test
    @DisplayName("\"Up to\" caps how many cards may be chosen, and choosing none is no choice")
    void upToMayChooseNone() {
        resolve(LookAtTopCardsEffect.mayRevealUpToToHandRestOnBottomRandom(4, null, 2),
                new ConditionalEffect(new HappenedThisWay(StepKind.CHOOSE), new GainLifeEffect(1)));

        assertThat(list().maxCount()).isEqualTo(2);
        pick();

        assertThat(hand()).isEmpty();
        assertThat(library()).startsWith(unseen).hasSize(5);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Only cards of at most the mana value may be chosen")
    void manaValueAtMost() {
        resolve(new LookAtTopCardsEffect(new Fixed(4), new Fixed(2), CREATURE,
                LookDestination.BOTTOM_OF_LIBRARY_RANDOM, false, LibrarySearchDestination.HAND, true)
                .withManaValueAtMost(new Fixed(1)));

        assertThat(list().validCardIds()).containsExactly(elves.getId());
    }

    @Test
    @DisplayName("Any number of cards stay on top in the order the player gives them")
    void anyNumberOnTop() {
        resolve(LookAtTopCardsEffect.mayRevealAnyNumberOnTopRestOnBottom(4, CREATURE));

        pick(bears, elves);
        assertThat(log()).anyMatch(line -> line.contains("reveals Grizzly Bears, Llanowar Elves"));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class).cards())
                .containsExactlyInAnyOrder(bears, elves);
        order(1, 0);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class).cards())
                .containsExactlyInAnyOrder(forest, shock);
        order(0, 1);

        assertThat(library()).containsExactly(elves, bears, unseen, forest, shock);
    }

    @Test
    @DisplayName("Each card chosen in a list is paid for, and no more can be chosen than can be paid for")
    void paidForEach() {
        harness.setLife(player1, 5);
        resolve(LookAtTopCardsOfTargetLibraryEffect.lookingAt(4, Subjects.you()),
                ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK), 4, "the cards to pay for")
                        .pickingInWholeList("Pay for one?", "Pay for up to {max}?").payingLifeForEach(2),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));

        assertThat(list().maxCount()).isEqualTo(2);
        assertThat(list().prompt()).isEqualTo("Pay for up to 2?");
        assertThat(list().lifeCostPerSelection()).isEqualTo(2);
        pick(forest, shock);

        assertThat(gd.getLife(player1.getId())).isEqualTo(1);
        assertThat(hand()).containsExactly(forest, shock);
    }

    @Test
    @DisplayName("Cards that must have different powers can't be chosen together when two have the same")
    void differentPowers() {
        Card otherBears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears, otherBears, elves));
        resolve(LookAtTopCardsOfTargetLibraryEffect.lookingAt(3, Subjects.you()),
                ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK), 3, "cards with different powers")
                        .withDifferentPowers().pickingInWholeList("One?", "Up to {max}?"),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));

        assertThat(list().maxCount()).isEqualTo(2);
        assertThat(list().requireDistinctPowers()).isTrue();
        assertThatThrownBy(() -> pick(bears, otherBears)).isInstanceOf(IllegalStateException.class);
        pick(otherBears, elves);

        assertThat(hand()).containsExactly(otherBears, elves);
    }

    @Test
    @DisplayName("Cards put onto the battlefield from a list are in the library with the rest until they enter")
    void severalOntoBattlefield() {
        resolve(LookAtTopCardsEffect.mayPutAnyNumberMatchingOntoBattlefieldRestOnBottomRandom(4, CREATURE),
                new GainLifeEffect(new AmountThisWay(StepKind.RETURN)));

        assertThat(list().allCards()).containsExactly(forest, bears, elves, shock);
        assertThat(list().validCardIds()).containsExactly(bears.getId(), elves.getId());
        assertThat(library()).containsExactly(forest, bears, elves, shock, unseen);
        pick(bears, elves);

        assertThat(battlefield()).containsExactlyInAnyOrder(bears, elves);
        assertThat(library()).startsWith(unseen).containsExactlyInAnyOrder(unseen, forest, shock);
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The chosen cards enter as the look says")
    void enteringWithCounters() {
        resolve(LookAtTopCardsEffect.mayPutMatchingOntoBattlefieldRestOnBottomRandom(4, CREATURE)
                .entering(put -> put.withCounters(CounterType.SHIELD, 1).enteringTapped()));

        pick(elves);

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement().satisfies(permanent -> {
            assertThat(permanent.getCard()).isSameAs(elves);
            assertThat(permanent.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
            assertThat(permanent.isTapped()).isTrue();
        });
    }

    @Test
    @DisplayName("What the text does after the put and before the rest happens while the rest are on top of the library")
    void stepsBeforeTheRest() {
        resolve(LookAtTopCardsEffect.mayPutMatchingOntoBattlefieldRestOnBottomRandom(4, CREATURE)
                .beforeTheRest(new DrawCardEffect(1)));

        pick(bears);

        assertThat(hand()).containsExactly(forest);
        assertThat(library()).startsWith(unseen).containsExactlyInAnyOrder(unseen, elves, shock);
    }

    @Test
    @DisplayName("\"Put all creature cards from among them onto the battlefield\" asks nothing")
    void allOntoBattlefieldUnasked() {
        resolve(allCreaturesOntoBattlefieldRestToHand());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(battlefield()).containsExactlyInAnyOrder(bears, elves);
        assertThat(hand()).containsExactlyInAnyOrder(forest, shock);
        assertThat(library()).containsExactly(unseen);
    }

    @Test
    @DisplayName("A card that can't enter the battlefield goes where the rest go")
    void cardsThatCannotEnterAreAmongTheRest() {
        harness.addToBattlefield(player2, new GrafdiggersCage());

        resolve(allCreaturesOntoBattlefieldRestToHand());

        assertThat(battlefield()).isEmpty();
        assertThat(hand()).containsExactlyInAnyOrder(forest, bears, elves, shock);
    }

    @Test
    @DisplayName("Cards looked at with none to put onto the battlefield are shown before the library is shuffled")
    void noneToPutThenShuffle() throws Exception {
        harness.setLibrary(player1, List.of(forest, shock, unseen));
        List<GameEventEnvelope> looks = new ArrayList<>();

        try (AutoCloseable ignored = harness.subscribeToGameEvents(batch -> batch.events().stream()
                .filter(event -> event.fact() instanceof GameEventFact.PrivateReveal)
                .forEach(looks::add))) {
            resolve(LookAtTopCardsEffect.putAnyNumberMatchingOntoBattlefieldTappedThenShuffle(new Fixed(2), CREATURE));
        }

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(looks).singleElement().satisfies(look -> {
            assertThat(((GameEventFact.PrivateReveal) look.fact()).cards())
                    .extracting(GameEventFact.CardSnapshot::cardId).containsExactly(forest.getId(), shock.getId());
            assertThat(look.audience().playerIds()).containsExactly(player1.getId());
        });
        assertThat(library()).containsExactlyInAnyOrder(forest, shock, unseen);
        assertThat(log()).anyMatch(line -> line.contains("shuffle"));
    }

    @Test
    @DisplayName("Only a look that puts cards onto the battlefield says how they enter")
    void enteringNeedsTheBattlefield() {
        assertThatThrownBy(() -> LookAtTopCardsEffect.chooseOneToHandRestOnTop(3)
                .entering(PutCardsOntoBattlefieldEffect::enteringTapped)).isInstanceOf(IllegalArgumentException.class);
    }

    private static LookAtTopCardsEffect allCreaturesOntoBattlefieldRestToHand() {
        return new LookAtTopCardsEffect(new Fixed(4), new Fixed(4), CREATURE, LookDestination.HAND, true,
                LibrarySearchDestination.BATTLEFIELD, false);
    }

    private List<Card> battlefield() {
        return gd.playerBattlefields.get(player1.getId()).stream().map(Permanent::getCard).toList();
    }

    private static ChooseCardEffect oneOfTheTwoAtLeast() {
        return ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.LOOK),
                        new ChooseCardEffect.Each(CREATURE, "a creature card"),
                        new ChooseCardEffect.Each(new CardTypePredicate(CardType.LAND), "a land card"))
                .choosingAtLeastOne()
                .pickingInSearchWindow("Choose a creature card.", "Choose a land card.");
    }

    private PendingInteraction.LibrarySearch search() {
        return gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
    }

    private PendingInteraction.LibraryRevealChoice list() {
        return gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
    }

    private void pick(Card... cards) {
        harness.handleMultipleCardsChosen(player1, Stream.of(cards).map(Card::getId).toList());
    }

    private void choose(int index) {
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(index));
    }

    private void order(Integer... order) {
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(order)));
    }

    private List<Card> library() {
        return gd.playerDecks.get(player1.getId());
    }

    private List<Card> hand() {
        return gd.playerHands.get(player1.getId());
    }

    private List<String> log() {
        return gd.gameLog.stream().map(entry -> entry.plainText()).toList();
    }

    private void resolve(CardEffect... effects) {
        Card card = new Card();
        card.setName("Source");
        card.setType(CardType.SORCERY);
        gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, card, player1.getId(), "Source",
                List.of(effects)));
        harness.forceActivePlayer(player1);
        harness.passBothPriorities();
    }
}
