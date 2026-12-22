package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clue;
import com.github.laxika.magicalvibes.cards.f.Food;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AstridPeth.class, Atog.class, Clue.class, Food.class, Forest.class, FountainOfYouth.class,
        LightningBolt.class, Shatter.class})
class AstridPethTest extends BaseCardTest {

    @Test
    @DisplayName("Entering and attacking each create one Food token")
    void entersAndAttacksCreateFood() {
        Permanent astrid = harness.enterBattlefieldAndReturn(player1, new AstridPeth());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Food")).hasSize(1);

        astrid.setSummoningSick(false);
        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Food")).hasSize(2);
    }

    @Test
    @DisplayName("Sacrificing a Food makes Astrid explore and puts a revealed land into hand without a counter")
    void sacrificingFoodMakesAstridExplore() {
        Permanent astrid = harness.addToBattlefieldAndReturn(player1, new AstridPeth());
        Permanent food = harness.addToBattlefieldAndReturn(player1, new Food());
        Card land = new Forest();
        gd.playerDecks.get(player1.getId()).addFirst(land);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(food);
        assertThat(gd.playerHands.get(player1.getId())).contains(land);
        assertThat(astrid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Sacrificing a Clue makes Astrid explore")
    void sacrificingClueMakesAstridExplore() {
        harness.addToBattlefield(player1, new AstridPeth());
        Permanent clue = harness.addToBattlefieldAndReturn(player1, new Clue());
        Card land = new Forest();
        gd.playerDecks.get(player1.getId()).addFirst(land);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(clue);
        assertThat(gd.playerHands.get(player1.getId())).contains(land);
    }

    @Test
    @DisplayName("Exploring with an empty library still puts a +1/+1 counter on Astrid")
    void exploringWithEmptyLibraryStillAddsCounter() {
        Permanent astrid = harness.addToBattlefieldAndReturn(player1, new AstridPeth());
        harness.addToBattlefield(player1, new Food());
        harness.setLibrary(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        assertThat(astrid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Exploring a nonland card adds a counter and can leave the card on top of the library")
    void exploringNonlandCanKeepItOnTop() {
        Permanent astrid = harness.addToBattlefieldAndReturn(player1, new AstridPeth());
        harness.addToBattlefield(player1, new Food());
        Card nonland = new AstridPeth();
        harness.setLibrary(player1, List.of(nonland));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(astrid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nonland);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(nonland);
    }

    @Test
    @DisplayName("Exploring a nonland card adds a counter and can put the card into the graveyard")
    void exploringNonlandCanPutItIntoGraveyard() {
        Permanent astrid = harness.addToBattlefieldAndReturn(player1, new AstridPeth());
        harness.addToBattlefield(player1, new Food());
        Card nonland = new AstridPeth();
        harness.setLibrary(player1, List.of(nonland));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(astrid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(nonland);
    }

    @Test
    @DisplayName("An opponent sacrificing a Food does not make Astrid explore")
    void opponentsFoodSacrificeDoesNotMakeAstridExplore() {
        Permanent astrid = harness.addToBattlefieldAndReturn(player1, new AstridPeth());
        harness.addToBattlefield(player2, new Food());
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land));
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.activateAbility(player2, 0, null, null);
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(land);
        assertThat(astrid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The Food token Astrid creates gains 3 life when sacrificed and makes her explore")
    void createdFoodTokenGainsLifeAndMakesAstridExplore() {
        harness.enterBattlefieldAndReturn(player1, new AstridPeth());
        resolveAllTriggers();
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Food")).isEmpty();
        harness.assertLife(player1, 23);
        assertThat(gd.playerHands.get(player1.getId())).contains(land);
    }

    @Test
    @DisplayName("Sacrificing a Food to pay for another permanent's ability makes Astrid explore")
    void sacrificingFoodToAnotherPermanentMakesAstridExplore() {
        harness.addToBattlefield(player1, new AstridPeth());
        harness.addToBattlefield(player1, new Food());
        harness.addToBattlefield(player1, new Atog());
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land));

        harness.activateAbility(player1, 2, null, null);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Food");
        assertThat(gd.playerHands.get(player1.getId())).contains(land);
    }

    @Test
    @DisplayName("Sacrificing an artifact that is neither a Clue nor a Food does not make Astrid explore")
    void sacrificingOtherArtifactDoesNotMakeAstridExplore() {
        harness.addToBattlefield(player1, new AstridPeth());
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.addToBattlefield(player1, new Atog());
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land));

        harness.activateAbility(player1, 2, null, null);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Fountain of Youth");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("A Food being destroyed rather than sacrificed does not make Astrid explore")
    void destroyedFoodDoesNotMakeAstridExplore() {
        harness.addToBattlefield(player1, new AstridPeth());
        Permanent food = harness.addToBattlefieldAndReturn(player1, new Food());
        Card land = new Forest();
        harness.setLibrary(player1, List.of(land));
        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveInstant(player1, 0, food.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(food);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("Astrid still explores after dying in response, and the nonland card may go to the graveyard")
    void departedAstridStillExplores() {
        Permanent astrid = harness.addToBattlefieldAndReturn(player1, new AstridPeth());
        harness.addToBattlefield(player1, new Food());
        Card nonland = new FountainOfYouth();
        harness.setLibrary(player1, List.of(nonland));
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 1, null, null);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, astrid.getId());
        harness.assertInGraveyard(player1, "Astrid Peth");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(astrid.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(nonland);
    }
}
