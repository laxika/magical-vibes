package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.g.GatherSpecimens;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.t.ToothAndNail;
import com.github.laxika.magicalvibes.cards.z.Zombify;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({ArsenalThresher.class, DarksteelRelic.class, Ornithopter.class, GrizzlyBears.class, Clone.class,
        ToothAndNail.class, Humility.class, GatherSpecimens.class, Zombify.class})
class ArsenalThresherTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with no counters when no other artifact cards are in hand")
    void entersWithNoCountersWhenNoArtifacts() {
        harness.setHand(player1, List.of(new ArsenalThresher()));
        payMana(player1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent thresher = findPermanent(player1, "Arsenal Thresher");
        assertThat(thresher).isNotNull();
        assertThat(thresher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enters with a +1/+1 counter for each other artifact card in hand")
    void entersWithCounterPerArtifactCard() {
        harness.setHand(player1, List.of(
                new ArsenalThresher(), new DarksteelRelic(), new Ornithopter()));
        payMana(player1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, gd.playerHands.get(player1.getId()).stream()
                .filter(card -> card.hasType(com.github.laxika.magicalvibes.model.CardType.ARTIFACT))
                .map(com.github.laxika.magicalvibes.model.Card::getId).toList());

        Permanent thresher = findPermanent(player1, "Arsenal Thresher");
        assertThat(thresher).isNotNull();
        assertThat(thresher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Non-artifact cards in hand are not counted")
    void doesNotCountNonArtifactCards() {
        harness.setHand(player1, List.of(
                new ArsenalThresher(), new DarksteelRelic(), new GrizzlyBears()));
        payMana(player1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, gd.playerHands.get(player1.getId()).stream()
                .filter(card -> card.hasType(com.github.laxika.magicalvibes.model.CardType.ARTIFACT))
                .map(com.github.laxika.magicalvibes.model.Card::getId).toList());

        Permanent thresher = findPermanent(player1, "Arsenal Thresher");
        assertThat(thresher).isNotNull();
        assertThat(thresher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Only the controller's hand is counted, not the opponent's artifact cards")
    void doesNotCountOpponentArtifactCards() {
        harness.setHand(player1, List.of(new ArsenalThresher()));
        harness.setHand(player2, List.of(new DarksteelRelic(), new Ornithopter()));
        payMana(player1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent thresher = findPermanent(player1, "Arsenal Thresher");
        assertThat(thresher).isNotNull();
        assertThat(thresher.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    // {2}{W/B}{U}: blue covers {U} and the two generic, white pays the {W/B} hybrid.
    private void payMana(com.github.laxika.magicalvibes.model.Player player) {
        harness.addMana(player, ManaColor.BLUE, 3);
        harness.addMana(player, ManaColor.WHITE, 1);
    }

    @Test
    @DisplayName("Controller chooses which other artifact cards to reveal as it enters")
    void offersRevealChoiceInsteadOfAutomaticallyCountingAllArtifacts() {
        harness.setHand(player1, List.of(new ArsenalThresher(), new ArsenalThresher()));
        payMana(player1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("Artifacts on the battlefield do not provide entry counters")
    void doesNotCountBattlefieldArtifacts() {
        harness.addToBattlefield(player1, new ArsenalThresher());
        harness.setHand(player1, List.of(new ArsenalThresher()));
        payMana(player1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Arsenal Thresher")).hasSize(2)
                .allSatisfy(permanent -> assertThat(
                        permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
    }

    @Test
    @DisplayName("Revealing only some of the artifact cards gives a counter only for those, and they stay in hand")
    void mayRevealOnlySomeArtifacts() {
        DarksteelRelic relic = new DarksteelRelic();
        Ornithopter ornithopter = new Ornithopter();
        harness.setHand(player1, List.of(new ArsenalThresher(), relic, ornithopter, new GrizzlyBears()));
        payMana(player1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(revealChoice().validCardIds())
                .containsExactlyInAnyOrder(relic.getId(), ornithopter.getId());
        harness.handleMultipleCardsChosen(player1, List.of(relic.getId()));

        assertThat(findPermanent(player1, "Arsenal Thresher").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
        harness.assertInHand(player1, "Darksteel Relic");
        harness.assertInHand(player1, "Ornithopter");
    }

    @Test
    @DisplayName("May enter without revealing any of the artifact cards in hand")
    void mayRevealNoArtifacts() {
        harness.setHand(player1, List.of(new ArsenalThresher(), new DarksteelRelic()));
        payMana(player1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(findPermanent(player1, "Arsenal Thresher").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isZero();
    }

    @Test
    @CardUsed({ArsenalThresher.class, DarksteelRelic.class, Clone.class})
    @DisplayName("A Clone entering as a copy reveals artifact cards from its own controller's hand")
    void cloneRevealsArtifacts() {
        Permanent original = harness.addToBattlefieldAndReturn(player2, new ArsenalThresher());
        DarksteelRelic relic = new DarksteelRelic();
        harness.setHand(player1, List.of(new Clone(), relic));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());
        harness.handleMultipleCardsChosen(player1, List.of(relic.getId()));

        assertThat(findPermanent(player1, "Arsenal Thresher").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
        assertThat(original.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @CardUsed({ArsenalThresher.class, ToothAndNail.class})
    @DisplayName("Two entering from hand at the same time can each be revealed for the other")
    void simultaneouslyEnteringThreshersRevealEachOther() {
        ArsenalThresher first = new ArsenalThresher();
        ArsenalThresher second = new ArsenalThresher();
        harness.setHand(player1, List.of(new ToothAndNail(), first, second));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{1}, List.of(), null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 1);

        assertThat(revealChoice().validCardIds()).containsExactly(second.getId());
        harness.handleMultipleCardsChosen(player1, List.of(second.getId()));
        assertThat(revealChoice().validCardIds()).containsExactly(first.getId());
        harness.handleMultipleCardsChosen(player1, List.of(first.getId()));

        assertThat(findPermanents(player1, "Arsenal Thresher")).hasSize(2)
                .allSatisfy(permanent -> assertThat(
                        permanent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @CardUsed({ArsenalThresher.class, DarksteelRelic.class, Humility.class})
    @DisplayName("Enters without a reveal choice while Humility removes its abilities")
    void noRevealUnderHumility() {
        harness.addToBattlefield(player2, new Humility());
        harness.setHand(player1, List.of(new ArsenalThresher(), new DarksteelRelic()));
        payMana(player1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(revealChoice()).isNull();
        assertThat(findPermanent(player1, "Arsenal Thresher").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isZero();
    }

    @Test
    @CardUsed({ArsenalThresher.class, DarksteelRelic.class, Ornithopter.class, GatherSpecimens.class, Zombify.class})
    @DisplayName("Returned from a graveyard under Gather Specimens, the player it enters under reveals the cards")
    void gatherSpecimensControllerReveals() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new GatherSpecimens(), "{3}{U}{U}{U}");
        harness.passBothPriorities();

        DarksteelRelic relic = new DarksteelRelic();
        harness.setHand(player1, List.of(relic));
        ArsenalThresher card = new ArsenalThresher();
        harness.setGraveyard(player2, List.of(card));
        harness.setHand(player2, List.of(new Zombify(), new Ornithopter()));
        harness.addMana(player2, ManaColor.BLACK, 4);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castAndResolveSorcery(player2, 0, card.getId());

        assertThat(revealChoice().playerId()).isEqualTo(player1.getId());
        assertThat(revealChoice().validCardIds()).containsExactly(relic.getId());
        harness.handleMultipleCardsChosen(player1, List.of(relic.getId()));

        assertThat(findPermanent(player1, "Arsenal Thresher").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
        harness.assertNotOnBattlefield(player2, "Arsenal Thresher");
    }

    private PendingInteraction.RevealAnyNumberOfCardsFromHandChoice revealChoice() {
        return gd.interaction.activeInteraction(PendingInteraction.RevealAnyNumberOfCardsFromHandChoice.class);
    }
}
