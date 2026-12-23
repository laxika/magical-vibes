package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BatteringCraghorn;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.o.OmnipresentImpostor;
import com.github.laxika.magicalvibes.cards.w.WordsOfWisdom;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@CardUsed({AvenShrine.class, AvenArcher.class, AvenFlock.class, WordsOfWisdom.class,
        BatteringCraghorn.class, Counterspell.class, OmnipresentImpostor.class})
class AvenShrineTest extends BaseCardTest {

    @Test
    @DisplayName("The Shrine controller also gains life when casting a matching spell")
    void shrineControllerGainsLife() {
        harness.addToBattlefield(player1, new AvenShrine());
        harness.setGraveyard(player2, List.of(new AvenArcher()));

        harness.castFromHand(player1, new AvenArcher(), "{3}{W}{W}");
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 20);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Aven Archer");
    }

    @Test
    @DisplayName("Each Shrine independently grants life to the spell's caster")
    void multipleShrinesEachTrigger() {
        harness.addToBattlefield(player1, new AvenShrine());
        harness.addToBattlefield(player2, new AvenShrine());
        harness.setGraveyard(player1, List.of(new AvenArcher()));
        harness.forceActivePlayer(player2);

        harness.castFromHand(player2, new AvenArcher(), "{3}{W}{W}");
        harness.passBothPriorities();
        harness.assertLife(player2, 21);
        harness.passBothPriorities();

        harness.assertLife(player2, 22);
        harness.assertLife(player1, 20);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Aven Archer");
    }

    @Test
    @DisplayName("A Shrine does not trigger for its own casting")
    void shrineDoesNotTriggerForItsOwnCasting() {
        harness.setGraveyard(player1, List.of(new AvenShrine()));

        harness.castFromHand(player1, new AvenShrine(), "{1}{W}{W}");
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertOnBattlefield(player1, "Aven Shrine");
    }

    @Test
    @DisplayName("The spell's caster gains life for same-name cards in all graveyards")
    void casterGainsLifeForSameNameCardsInAllGraveyards() {
        harness.addToBattlefield(player1, new AvenShrine());
        harness.setGraveyard(player1, List.of(new AvenArcher()));
        harness.setGraveyard(player2, List.of(new AvenArcher(), new AvenFlock()));
        harness.forceActivePlayer(player2);

        harness.castFromHand(player2, new AvenArcher(), "{3}{W}{W}");
        harness.passBothPriorities();

        harness.assertLife(player2, 22);
        harness.assertLife(player1, 20);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Aven Archer");
    }

    @Test
    @DisplayName("The life amount is counted as the trigger resolves")
    void lifeAmountIsCountedAsTriggerResolves() {
        harness.addToBattlefield(player1, new AvenShrine());
        harness.setGraveyard(player1, List.of(new AvenArcher()));
        harness.setGraveyard(player2, List.of(new AvenArcher(), new AvenFlock()));
        harness.forceActivePlayer(player2);

        harness.castFromHand(player2, new AvenArcher(), "{3}{W}{W}");
        harness.setGraveyard(player2, List.of(new AvenArcher(), new AvenFlock(), new AvenArcher()));
        harness.passBothPriorities();

        harness.assertLife(player2, 23);
        harness.assertLife(player1, 20);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Aven Archer");
    }

    @Test
    @DisplayName("A spell with no same-name graveyard cards gains no life")
    void noSameNameCardsMeansNoLifeGain() {
        harness.addToBattlefield(player1, new AvenShrine());
        harness.setGraveyard(player1, List.of(new AvenFlock()));
        harness.setGraveyard(player2, List.of(new AvenFlock()));
        harness.forceActivePlayer(player2);

        harness.castFromHand(player2, new AvenArcher(), "{3}{W}{W}");
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        harness.assertLife(player1, 20);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Aven Archer");
    }

    @Test
    @DisplayName("A noncreature spell also triggers life gain for its caster")
    void noncreatureSpellAlsoTriggersLifeGain() {
        harness.addToBattlefield(player1, new AvenShrine());
        harness.setGraveyard(player1, List.of(new WordsOfWisdom()));
        harness.setGraveyard(player2, List.of(new WordsOfWisdom()));
        harness.forceActivePlayer(player2);

        harness.castFromHand(player2, new WordsOfWisdom(), "{1}{U}");
        harness.passBothPriorities();

        harness.assertLife(player2, 22);
        harness.assertLife(player1, 20);

        harness.passBothPriorities();
    }

    @Test
    @DisplayName("A spell countered before the trigger resolves is counted in its owner's graveyard")
    void counteredSpellCountsItself() {
        harness.addToBattlefield(player1, new AvenShrine());
        AvenArcher archer = new AvenArcher();
        harness.castFromHand(player1, archer, "{3}{W}{W}");
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.passPriority(player1);
        harness.castInstant(player2, 0, archer.getId());
        // The Shrine triggers for Counterspell too: that ability resolves before Counterspell does.
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Aven Archer");
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A face-down spell has no name, so its caster gains no life")
    void faceDownSpellHasNoName() {
        harness.addToBattlefield(player1, new AvenShrine());
        harness.setGraveyard(player1, List.of(new BatteringCraghorn()));
        harness.setHand(player1, List.of(new BatteringCraghorn()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A card with all card names in a graveyard has the same name as the spell")
    void graveyardCardWithAllNamesCounts() {
        harness.addToBattlefield(player1, new AvenShrine());
        harness.setGraveyard(player2, List.of(new OmnipresentImpostor()));

        harness.castFromHand(player1, new AvenArcher(), "{3}{W}{W}");
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Casting a spell with all card names counts every card in all graveyards")
    void spellWithAllNamesCountsEveryCard() {
        harness.addToBattlefield(player1, new AvenShrine());
        harness.setGraveyard(player1, List.of(new AvenArcher()));
        harness.setGraveyard(player2, List.of(new AvenFlock(), new WordsOfWisdom()));

        harness.castFromHand(player1, new OmnipresentImpostor(), "{2}");
        harness.passBothPriorities();

        harness.assertLife(player1, 23);
        harness.assertLife(player2, 20);
    }
}
