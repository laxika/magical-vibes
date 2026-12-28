package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AceFlockbringer.class, AbominationOfGudul.class, AirElemental.class, GrizzlyBears.class, Counterspell.class,
        ThayanEvokers.class})
class AceFlockbringerTest extends BaseCardTest {

    @Test
    @DisplayName("Conjures one duplicate that perpetually flies, for the first creature spell without flying each turn")
    void conjuresOneFlyingDuplicateOfTheFirstNonFlyingCreatureSpellEachTurn() {
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        castGrizzlyBears();
        castGrizzlyBears();

        List<Card> hand = gd.playerHands.get(player1.getId());
        assertThat(hand).hasSize(1);
        assertThat(hand.getFirst().getName()).isEqualTo("Grizzly Bears");
        assertThat(perpetuallyFlies(hand.getFirst())).isTrue();
    }

    @Test
    @DisplayName("A creature spell with flying doesn't trigger it")
    void doesNotTriggerForACreatureSpellWithFlying() {
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void castGrizzlyBears() {
        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("A countered creature spell is still duplicated as it last existed")
    void stillConjuresTheDuplicateWhenTheCreatureSpellIsCountered() {
        addCreatureReady(player1, new AceFlockbringer());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.castAndResolveInstant(player2, 0, bears.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).singleElement().satisfies(card -> {
            assertThat(card.getName()).isEqualTo("Grizzly Bears");
            assertThat(perpetuallyFlies(card)).isTrue();
        });
    }

    @Test
    @DisplayName("Casting a creature with flying doesn't use up the once-each-turn trigger")
    void castingAFlyingCreatureDoesNotUseTheOncePerTurnTrigger() {
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of(new AirElemental(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        castGrizzlyBears();

        assertThat(gd.playerHands.get(player1.getId())).singleElement().satisfies(card -> {
            assertThat(card.getName()).isEqualTo("Grizzly Bears");
            assertThat(perpetuallyFlies(card)).isTrue();
        });
    }

    @Test
    @DisplayName("An opponent's creature spell doesn't trigger it")
    void anOpponentsCreatureSpellDoesNotTriggerAce() {
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("The cast duplicate has flying and the original doesn't")
    void conjuredDuplicateRetainsFlyingWhenCastButTheOriginalDoesNotGainIt() {
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        castGrizzlyBears();
        castGrizzlyBears();

        assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(2);
        assertThat(gqs.hasKeyword(gd, findPermanents(player1, "Grizzly Bears").getFirst(), Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, findPermanents(player1, "Grizzly Bears").getLast(), Keyword.FLYING)).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Triggers again on a later turn")
    void canTriggerAgainOnALaterTurn() {
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        castGrizzlyBears();

        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        castGrizzlyBears();

        assertThat(gd.playerHands.get(player1.getId())).singleElement().satisfies(card -> {
            assertThat(card.getName()).isEqualTo("Grizzly Bears");
            assertThat(perpetuallyFlies(card)).isTrue();
        });
    }

    @Test
    @DisplayName("Each Ace conjures its own duplicate")
    void eachAceConjuresItsOwnDuplicate() {
        addCreatureReady(player1, new AceFlockbringer());
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        castGrizzlyBears();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2).allSatisfy(card -> {
            assertThat(card.getName()).isEqualTo("Grizzly Bears");
            assertThat(perpetuallyFlies(card)).isTrue();
        });
    }

    @Test
    @DisplayName("Conjuring the duplicate triggers conjure abilities")
    void conjuringTheFlyingDuplicateTriggersConjureAbilities() {
        addCreatureReady(player1, new AceFlockbringer());
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        castGrizzlyBears();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The log names the duplicated creature spell, which is public")
    void logNamesTheDuplicatedSpell() {
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        castGrizzlyBears();

        assertThat(gameLogContains("conjures a duplicate of Grizzly Bears into their hand")).isTrue();
    }

    @Test
    @DisplayName("Casting the duplicate on a later turn doesn't trigger it, because the duplicate has flying")
    void castingTheFlyingDuplicateOnALaterTurnDoesNotTrigger() {
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        castGrizzlyBears();
        Card duplicate = gd.playerHands.get(player1.getId()).getFirst();

        harness.setHand(player2, List.of());
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.forceStep(TurnStep.END_STEP);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(duplicate));
        harness.addMana(player1, ManaColor.GREEN, 2);
        castGrizzlyBears();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(2);
    }

    @Test
    @DisplayName("A card with flying cast face down triggers it, because the face-down spell has no flying")
    void triggersForAFlyingCardCastFaceDown() {
        addCreatureReady(player1, new AceFlockbringer());
        harness.setHand(player1, List.of(new AbominationOfGudul()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).singleElement()
                .satisfies(card -> assertThat(perpetuallyFlies(card)).isTrue());
    }

    @Test
    @DisplayName("A noncreature spell doesn't trigger it")
    void doesNotTriggerForANoncreatureSpell() {
        addCreatureReady(player1, new AceFlockbringer());
        GrizzlyBears bears = new GrizzlyBears();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(bears));
        harness.setHand(player1, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castCreature(player2, 0);
        harness.castAndResolveInstant(player1, 0, bears.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private boolean perpetuallyFlies(Card card) {
        return gd.perpetualCardKeywords.getOrDefault(card.getId(), Set.of()).contains(Keyword.FLYING);
    }
}
