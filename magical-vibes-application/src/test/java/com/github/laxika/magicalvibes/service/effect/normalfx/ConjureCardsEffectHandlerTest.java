package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.e.EvendoWakingHaven;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({EvendoWakingHaven.class, ThayanEvokers.class, DoublingSeason.class, GrizzlyBears.class})
class ConjureCardsEffectHandlerTest extends BaseCardTest {

    private static final String EVENDO = "Evendo, Waking Haven";

    private static ConjureCardsEffect evendo(ConjureDestination destination) {
        return ConjureCardsEffect.named("EOE", "253", destination);
    }

    @Test
    @DisplayName("A conjured card onto the battlefield is a conjured card and triggers conjure abilities")
    void conjuredCardTriggersConjureAbilities() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());

        resolve(evendo(ConjureDestination.ontoBattlefield()));
        resolveAllTriggers();

        assertThat(findPermanent(player1, EVENDO).getCard().isConjured()).isTrue();
        assertThat(evokers.getPlusOnePlusOneCounters()).isEqualTo(1);
        assertThat(gameLogContains("conjures " + EVENDO + " onto the battlefield.")).isTrue();
    }

    @Test
    @DisplayName("A drafted card enters the battlefield but is not conjured and triggers no conjure ability")
    void draftedCardIsNotConjured() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());

        StackEntry entry = resolve(evendo(ConjureDestination.ontoBattlefield()).drafted());
        resolveAllTriggers();

        Permanent evendo = findPermanent(player1, EVENDO);
        assertThat(evendo.getCard().isConjured()).isFalse();
        assertThat(entry.getCreatedPermanentIds()).contains(evendo.getId());
        assertThat(evokers.getPlusOnePlusOneCounters()).isZero();
        assertThat(gameLogContains("puts " + EVENDO + " onto the battlefield.")).isTrue();
        assertThat(gameLogContains("conjures " + EVENDO)).isFalse();
    }

    @Test
    @DisplayName("A drafted card put into a hand is not conjured and triggers no conjure ability")
    void draftedCardIntoHandIsNotConjured() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        harness.setHand(player1, List.of());

        resolve(evendo(ConjureDestination.intoHand()).drafted());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).singleElement()
                .satisfies(card -> assertThat(card.isConjured()).isFalse());
        assertThat(evokers.getPlusOnePlusOneCounters()).isZero();
    }

    @Test
    @DisplayName("A card conjured onto the battlefield with counters enters with them")
    void entersWithCounters() {
        resolve(evendo(ConjureDestination.ontoBattlefieldTapped()).withCounters(CounterType.CHARGE, 8));

        Permanent evendo = findPermanent(player1, EVENDO);
        assertThat(evendo.isTapped()).isTrue();
        assertThat(evendo.getCounterCount(CounterType.CHARGE)).isEqualTo(8);
    }

    @Test
    @DisplayName("The counters it enters with are put on it, so a counter doubler doubles them")
    void enteringCountersAreDoubled() {
        harness.addToBattlefield(player1, new DoublingSeason());

        resolve(evendo(ConjureDestination.ontoBattlefield()).withCounters(CounterType.CHARGE, 8));

        assertThat(findPermanent(player1, EVENDO).getCounterCount(CounterType.CHARGE)).isEqualTo(16);
    }

    @Test
    @DisplayName("Only cards conjured onto the battlefield can enter with counters")
    void countersOnlyOntoTheBattlefield() {
        assertThatThrownBy(() -> evendo(ConjureDestination.intoHand()).withCounters(CounterType.CHARGE, 8))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A duplicate of a graveyard card conjured into a hand is named, the original being public")
    void duplicateOfAGraveyardCardIsNamed() {
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        resolve(ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(null), "a card in your graveyard"),
                ConjureCardsEffect.duplicateOf(Subjects.cardsThisWay(StepKind.CHOOSE), ConjureDestination.intoHand()));

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Grizzly Bears");
        assertThat(gameLogContains("conjures a duplicate of Grizzly Bears into their hand.")).isTrue();
    }

    @Test
    @DisplayName("A duplicate of a secretly chosen graveyard card conjured into a hand is named in no line")
    void duplicateOfASecretlyChosenCardIsNotNamed() {
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        resolve(ChooseCardEffect.oneOf(Subjects.cardsInYourGraveyard(null), "a card in your graveyard").secretly(),
                ConjureCardsEffect.secretDuplicateOf(Subjects.cardsThisWay(StepKind.CHOOSE),
                        ConjureDestination.intoHand()));

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Grizzly Bears");
        assertThat(gameLogContains("Grizzly Bears")).isFalse();
        assertThat(gameLogContains(player1.getUsername() + " conjures a card into their hand.")).isTrue();
    }

    @Test
    @DisplayName("A secret duplicate goes only into a hand or library, where it stays hidden")
    void secretDuplicateOnlyIntoAHiddenZone() {
        assertThatThrownBy(() -> ConjureCardsEffect.secretDuplicateOf(Subjects.cardsThisWay(StepKind.CHOOSE),
                ConjureDestination.ontoBattlefield())).isInstanceOf(IllegalArgumentException.class);
    }

    private StackEntry resolve(CardEffect... effects) {
        Card card = new Card();
        card.setName("Source");
        card.setType(CardType.SORCERY);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, player1.getId(), "Source",
                List.of(effects), null, (UUID) null);
        gd.stack.add(entry);
        harness.forceActivePlayer(player1);
        harness.passBothPriorities();
        return entry;
    }
}
