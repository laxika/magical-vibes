package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.IsamaruHoundOfKonda;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AGirlAndHerDogs.class, IsamaruHoundOfKonda.class, ParallelLives.class})
class AGirlAndHerDogsTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a 1/1 white legendary Dog token with the name its controller gives it")
    void entersWithAChosenNameForALegendaryDogToken() {
        harness.enterBattlefieldAndReturn(player1, new AGirlAndHerDogs());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Pax");

        Permanent dog = findPermanents(player1, "Pax").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        assertThat(dog.getCard().getSubtypes()).contains(CardSubtype.DOG);
        assertThat(dog.getCard().getSupertypes()).contains(CardSupertype.LEGENDARY);
        assertThat(dog.getCard().getColor()).isEqualTo(CardColor.WHITE);
        assertThat(gqs.getEffectivePower(gd, dog)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, dog)).isEqualTo(1);
    }

    @Test
    @DisplayName("Its controller's upkeep creates a named Dog token")
    void createsAnotherChosenNameTokenAtUpkeep() {
        harness.addToBattlefieldAndReturn(player1, new AGirlAndHerDogs());

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Rover");

        assertThat(findPermanents(player1, "Rover"))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    @DisplayName("Attacking gives it +1/+1 for a legendary creature its controller controls")
    void getsPlusOneForEachLegendaryCreatureControlledWhenAttacking() {
        Permanent girl = addCreatureReady(player1, new AGirlAndHerDogs());
        addCreatureReady(player1, new IsamaruHoundOfKonda());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, girl)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, girl)).isEqualTo(4);
    }

    @Test
    @DisplayName("An opponent's upkeep creates no Dog")
    void doesNotCreateADogDuringOpponentsUpkeep() {
        harness.addToBattlefieldAndReturn(player1, new AGirlAndHerDogs());

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Successive Dogs can get different names that no card has, and both stay")
    void canGiveSuccessiveDogsDifferentArbitraryNames() {
        harness.enterBattlefieldAndReturn(player1, new AGirlAndHerDogs());
        resolveAllTriggers();
        harness.handleListChoice(player1, "My First Very Good Dog");

        advanceToUpkeep(player1);
        resolveAllTriggers();
        harness.handleListChoice(player1, "My Second Very Good Dog");

        assertThat(findPermanents(player1, "My First Very Good Dog")).hasSize(1);
        assertThat(findPermanents(player1, "My Second Very Good Dog")).hasSize(1);
    }

    @Test
    @DisplayName("The attack bonus counts its Dog but not opposing legends or nonlegendary creatures")
    void attackBonusCountsItsDogButNotOpposingLegendsOrNonlegendaryCreatures() {
        Permanent girl = harness.enterBattlefieldAndReturn(player1, new AGirlAndHerDogs());
        girl.setSummoningSick(false);
        resolveAllTriggers();
        harness.handleListChoice(player1, "Pax");
        harness.addToBattlefieldAndReturn(player1, new AGirlAndHerDogs());
        addCreatureReady(player2, new IsamaruHoundOfKonda());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, girl)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, girl)).isEqualTo(4);
    }

    @Test
    @DisplayName("Attacking without a legendary creature gives no bonus")
    void attackWithoutLegendaryCreaturesDoesNotBoostItself() {
        Permanent girl = addCreatureReady(player1, new AGirlAndHerDogs());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, girl)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, girl)).isEqualTo(3);
    }

    @Test
    @DisplayName("The attack bonus counts each differently named Dog")
    void attackBonusIncludesEachDifferentlyNamedLegendaryDog() {
        Permanent girl = harness.enterBattlefieldAndReturn(player1, new AGirlAndHerDogs());
        resolveAllTriggers();
        harness.handleListChoice(player1, "Pax");
        advanceToUpkeep(player1);
        resolveAllTriggers();
        harness.handleListChoice(player1, "Rover");

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, girl)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, girl)).isEqualTo(5);
    }

    @Test
    @DisplayName("Naming a Dog after a legendary creature you control makes you keep only one of them")
    void dogNamedAfterControlledLegendIsSubjectToLegendRule() {
        Permanent isamaru = addCreatureReady(player1, new IsamaruHoundOfKonda());
        harness.enterBattlefieldAndReturn(player1, new AGirlAndHerDogs());
        resolveAllTriggers();
        harness.handleListChoice(player1, "Isamaru, Hound of Konda");

        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.LegendRule.class);
        Permanent dog = findPermanents(player1, "Isamaru, Hound of Konda").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
        harness.handlePermanentChosen(player1, dog.getId());

        assertThat(findPermanents(player1, "Isamaru, Hound of Konda")).containsExactly(dog);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(isamaru.getCard());
    }

    @Test
    @DisplayName("Two Dogs from one doubled creation share the name, so only one is kept")
    void doubledDogsShareTheirNameAndOnlyOneIsKept() {
        harness.addToBattlefieldAndReturn(player1, new ParallelLives());
        harness.enterBattlefieldAndReturn(player1, new AGirlAndHerDogs());
        resolveAllTriggers();
        harness.handleListChoice(player1, "Pax");

        List<Permanent> dogs = List.copyOf(findPermanents(player1, "Pax"));
        assertThat(dogs).hasSize(2);
        assertThat(gd.interaction.permanentChoiceContext())
                .isInstanceOf(PermanentChoiceContext.LegendRule.class);
        harness.handlePermanentChosen(player1, dogs.getFirst().getId());

        assertThat(findPermanents(player1, "Pax")).containsExactly(dogs.getFirst());
    }

    @Test
    @DisplayName("The attack bonus stays when a counted legend leaves and wears off at end of turn")
    void attackBonusIsLockedInUntilEndOfTurn() {
        Permanent girl = addCreatureReady(player1, new AGirlAndHerDogs());
        Permanent isamaru = addCreatureReady(player1, new IsamaruHoundOfKonda());

        declareAttackers(List.of(0));
        resolveAllTriggers();
        gd.playerBattlefields.get(player1.getId()).remove(isamaru);

        assertThat(gqs.getEffectivePower(gd, girl)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, girl)).isEqualTo(4);

        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gqs.getEffectivePower(gd, girl)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, girl)).isEqualTo(3);
    }
}
