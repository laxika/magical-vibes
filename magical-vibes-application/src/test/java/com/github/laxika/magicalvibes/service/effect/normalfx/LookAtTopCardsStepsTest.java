package com.github.laxika.magicalvibes.service.effect.normalfx;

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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("A look whose cards are chosen in the search window")
@CardUsed({Forest.class, GrizzlyBears.class, Island.class, LlanowarElves.class, Shock.class})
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
