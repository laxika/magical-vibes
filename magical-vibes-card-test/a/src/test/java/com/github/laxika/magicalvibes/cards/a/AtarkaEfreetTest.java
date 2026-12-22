package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ColossodonYearling;
import com.github.laxika.magicalvibes.cards.n.NarsetTranscendent;
import com.github.laxika.magicalvibes.cards.s.SoulSummons;
import com.github.laxika.magicalvibes.cards.u.UltimatePrice;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AtarkaEfreet.class, AtarkaMonument.class, ColossodonYearling.class, NarsetTranscendent.class,
        SoulSummons.class, UltimatePrice.class})
class AtarkaEfreetTest extends BaseCardTest {

    @Test
    @DisplayName("Turned face up, it deals 1 damage to target creature")
    void turningFaceUpDealsOneDamageToTargetCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ColossodonYearling());
        Permanent efreet = castFaceDown();

        turnFaceUp(efreet);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(target.getId());

        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Turned face up, it deals 1 damage to target player")
    void turningFaceUpDealsOneDamageToTargetPlayer() {
        Permanent efreet = castFaceDown();

        turnFaceUp(efreet);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(player2.getId());

        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Turned face up, it can target a planeswalker, which loses 1 loyalty")
    void turningFaceUpDealsOneDamageToTargetPlaneswalker() {
        Permanent narset = harness.addToBattlefieldAndReturn(player2, new NarsetTranscendent());
        narset.setCounterCount(CounterType.LOYALTY, 6);
        Permanent efreet = castFaceDown();

        turnFaceUp(efreet);
        harness.handlePermanentChosen(player1, narset.getId());
        harness.passBothPriorities();

        assertThat(narset.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Any player or creature can be targeted, but not a noncreature artifact")
    void noncreatureArtifactIsNotALegalTarget() {
        Permanent yearling = harness.addToBattlefieldAndReturn(player2, new ColossodonYearling());
        harness.addToBattlefield(player2, new AtarkaMonument());
        Permanent efreet = castFaceDown();

        turnFaceUp(efreet);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(player1.getId(), player2.getId(), efreet.getId(), yearling.getId());
        harness.handlePermanentChosen(player1, yearling.getId());
        harness.passBothPriorities();
        assertThat(yearling.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("The megamorph counter is put on it before the damage ability resolves")
    void payingMegamorphCostPutsCounterOnEfreetBeforeDamageTriggerResolves() {
        Permanent efreet = castFaceDown();

        turnFaceUp(efreet);

        assertThat(efreet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("It can target itself and survives the damage thanks to its megamorph counter")
    void efreetCanTargetItselfAndSurvivesItsOneDamageAfterMegamorph() {
        Permanent efreet = castFaceDown();

        turnFaceUp(efreet);
        harness.handlePermanentChosen(player1, efreet.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Atarka Efreet");
        assertThat(efreet.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Cast face up, it deals no damage and gets no counter")
    void castingFaceUpDoesNotTriggerDamageOrAddMegamorphCounter() {
        harness.setHand(player1, List.of(new AtarkaEfreet()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Atarka Efreet");
        assertThat(findPermanent(player1, "Atarka Efreet")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Turned face up by an effect, it deals damage but gets no megamorph counter")
    void turningFaceUpWithoutPayingDealsDamageButAddsNoCounter() {
        Permanent efreet = castFaceDown();

        harness.inMutationScope(() -> {
            gs.turnPermanentFaceUpWithoutPayingManaCost(gd, efreet);
            harness.beginTriggerChoices();
        });
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(efreet.isFaceDown()).isFalse();
        assertThat(efreet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertLife(player2, 19);
    }

    @ParameterizedTest(name = "{0}: {1} counter(s)")
    @CsvSource({"Mana cost, 0", "Morph cost, 1"})
    @DisplayName("Manifested, it deals damage for either cost but gets a counter only for the megamorph cost")
    void manifestedEfreetGetsCounterOnlyForTheMegamorphCost(String chosenCost, int expectedCounters) {
        harness.setLibrary(player1, List.of(new AtarkaEfreet()));
        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();
        Permanent efreet = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isManifested)
                .findFirst().orElseThrow();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        turnFaceUp(efreet);
        harness.handleListChoice(player1, chosenCost);

        assertThat(efreet.isFaceDown()).isFalse();
        assertThat(efreet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(expectedCounters);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("It still deals the damage when it is destroyed in response to its triggered ability")
    void damageIsDealtAfterEfreetIsDestroyedInResponse() {
        Permanent efreet = castFaceDown();
        turnFaceUp(efreet);
        harness.handlePermanentChosen(player1, player2.getId());

        harness.setHand(player2, List.of(new UltimatePrice()));
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player2, 0, efreet.getId());

        harness.assertInGraveyard(player1, "Atarka Efreet");
        harness.assertLife(player2, 20);

        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new AtarkaEfreet()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        return findPermanent(player1, "Atarka Efreet");
    }

    private void turnFaceUp(Permanent efreet) {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(efreet));
    }
}
