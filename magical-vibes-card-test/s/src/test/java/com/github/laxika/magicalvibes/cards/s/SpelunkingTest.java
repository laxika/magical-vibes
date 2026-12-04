package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.b.BaskingCapybara;
import com.github.laxika.magicalvibes.cards.b.BloodMoon;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HiddenNursery;
import com.github.laxika.magicalvibes.cards.r.RootMaze;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Spelunking.class, Forest.class, BaskingCapybara.class, HiddenNursery.class, RootMaze.class, BloodMoon.class})
class SpelunkingTest extends BaseCardTest {

    @Test
    @DisplayName("Draws a card and gains 4 life when a Cave is put onto the battlefield")
    void drawsAndGainsLifeWhenPuttingACaveOntoTheBattlefield() {
        HiddenNursery cave = new HiddenNursery();
        harness.setHand(player1, List.of(new Spelunking(), cave));
        harness.setLibrary(player1, List.of(new BaskingCapybara()));
        addManaForSpelunking();

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Untapped");

        harness.assertLife(player1, 24);
        harness.assertOnBattlefield(player1, "Hidden Nursery");
        harness.assertInHand(player1, "Basking Capybara");
    }

    @Test
    @DisplayName("Declining to put a land keeps it in hand and gains no life")
    void decliningTheLandDropDoesNotGainLife() {
        harness.setHand(player1, List.of(new Spelunking(), new Forest()));
        harness.setLibrary(player1, List.of(new BaskingCapybara()));
        addManaForSpelunking();

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player1, 20);
        harness.assertInHand(player1, "Forest");
        harness.assertInHand(player1, "Basking Capybara");
    }

    @Test
    @DisplayName("Putting a land that is not a Cave gains no life")
    void puttingANonCaveLandDoesNotGainLife() {
        harness.setHand(player1, List.of(new Spelunking(), new Forest()));
        harness.setLibrary(player1, List.of(new BaskingCapybara()));
        addManaForSpelunking();

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Lands you control enter untapped")
    void controlledLandsEnterUntapped() {
        harness.addToBattlefield(player1, new RootMaze());
        harness.setHand(player1, List.of(new Spelunking(), new Forest()));
        harness.setLibrary(player1, List.of(new BaskingCapybara()));
        addManaForSpelunking();

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Untapped");

        Permanent forest = findPermanent(player1, "Forest");
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A land put onto the battlefield tapped with a stun counter enters untapped and keeps the counter")
    void landPutOntoTheBattlefieldTappedWithAStunCounterEntersUntappedAndKeepsTheCounter() {
        harness.addToBattlefield(player1, new Spelunking());
        Permanent forest = new Permanent(new Forest());
        forest.tap();
        forest.setCounterCount(CounterType.STUN, 1);

        harness.getBattlefieldEntryService().putPermanentOntoBattlefield(gd, player1.getId(), forest);

        assertThat(forest.isTapped()).isFalse();
        assertThat(forest.getCounterCount(CounterType.STUN)).isEqualTo(1);
    }

    @Test
    @DisplayName("The Cave drawn by the enter ability can be put onto the battlefield")
    void canPutTheCaveDrawnByTheEnterAbilityOntoTheBattlefield() {
        harness.setLibrary(player1, List.of(new HiddenNursery()));
        harness.castFromHand(player1, new Spelunking(), "{2}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Untapped");

        harness.assertOnBattlefield(player1, "Hidden Nursery");
        harness.assertNotInHand(player1, "Hidden Nursery");
        harness.assertLife(player1, 24);
        assertThat(findPermanent(player1, "Hidden Nursery").isTapped()).isFalse();
    }

    @Test
    @DisplayName("A Cave chosen to enter tapped still gains 4 life")
    void choosingTappedCaveEntryStillGainsLife() {
        harness.setHand(player1, List.of(new Spelunking(), new HiddenNursery()));
        harness.setLibrary(player1, List.of(new BaskingCapybara()));
        addManaForSpelunking();

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "Tapped");

        harness.assertLife(player1, 24);
        assertThat(findPermanent(player1, "Hidden Nursery").isTapped()).isTrue();
    }

    @Test
    @DisplayName("An opponent's Cave still enters tapped")
    void opponentsCaveStillEntersTapped() {
        harness.addToBattlefield(player1, new Spelunking());
        harness.setHand(player2, List.of(new HiddenNursery()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.playLand(player2, 0);

        assertThat(findPermanent(player2, "Hidden Nursery").isTapped()).isTrue();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("With no land card in hand nothing is put onto the battlefield and no life is gained")
    void drawingANonlandWithNoLandInHandDoesNotGainLife() {
        harness.setLibrary(player1, List.of(new BaskingCapybara()));
        harness.castFromHand(player1, new Spelunking(), "{2}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertInHand(player1, "Basking Capybara");
        harness.assertLife(player1, 20);
        harness.assertNotOnBattlefield(player1, "Basking Capybara");
    }


    @Test
    @DisplayName("A Cave that enters as a Mountain under Blood Moon gains no life")
    void caveEnteringAsAMountainUnderBloodMoonDoesNotGainLife() {
        harness.addToBattlefield(player2, new BloodMoon());
        harness.setHand(player1, List.of(new Spelunking(), new HiddenNursery()));
        harness.setLibrary(player1, List.of(new BaskingCapybara()));
        addManaForSpelunking();

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Hidden Nursery");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("With several land cards in hand the chosen one is put onto the battlefield")
    void choosesWhichLandToPut() {
        Forest forest = new Forest();
        HiddenNursery cave = new HiddenNursery();
        harness.setHand(player1, List.of(new Spelunking(), forest, cave));
        harness.setLibrary(player1, List.of(new BaskingCapybara()));
        addManaForSpelunking();

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(cave.getId()));
        harness.handleListChoice(player1, "Untapped");

        harness.assertOnBattlefield(player1, "Hidden Nursery");
        harness.assertInHand(player1, "Forest");
        harness.assertLife(player1, 24);
    }

    private void addManaForSpelunking() {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }
}
