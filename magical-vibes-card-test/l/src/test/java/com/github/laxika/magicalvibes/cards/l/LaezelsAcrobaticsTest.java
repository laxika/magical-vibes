package com.github.laxika.magicalvibes.cards.l;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.e.ElvishVisionary;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({LaezelsAcrobatics.class, ElvishVisionary.class, Forest.class, GrizzlyBears.class})
class LaezelsAcrobaticsTest extends BaseCardTest {

    @Test
    @DisplayName("On 1-9, the exiled creatures return at the beginning of the next end step")
    void lowRollReturnsNontokenCreaturesAtNextEndStep() {
        harness.forceDieRolls(1);
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castAcrobatics();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Forest");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        advanceToEndStep();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("On 10-20, the creatures return at once, are exiled again and return at the next end step")
    void highRollReturnsCreaturesThenExilesThemAgainBeforeNextEndStep() {
        harness.forceDieRolls(10);
        harness.addToBattlefield(player1, new ElvishVisionary());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));

        castAcrobatics();

        harness.assertNotOnBattlefield(player1, "Elvish Visionary");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .extracting(card -> card.getName())
                .containsExactly("Elvish Visionary");
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId()))
                .filteredOn(card -> card instanceof Forest)
                .hasSize(1);

        advanceToEndStep();
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId()))
                .filteredOn(card -> card instanceof Forest)
                .hasSize(2);
        harness.assertOnBattlefield(player1, "Elvish Visionary");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 9, 10, 20})
    @DisplayName("The creatures are already exiled when the die is rolled")
    void creaturesAreAlreadyExiledWhenTheDieIsRolled(int result) {
        harness.addToBattlefield(player1, new GrizzlyBears());
        boolean[] rolled = {false};
        gd.random = new GameRandom(1) {
            @Override
            public int rollDie(int sides) {
                rolled[0] = true;
                harness.assertNotOnBattlefield(player1, "Grizzly Bears");
                assertThat(gd.getPlayerExiledCards(player1.getId()))
                        .extracting(card -> card.getName())
                        .containsExactly("Grizzly Bears");
                return result;
            }
        };

        castAcrobatics();

        assertThat(rolled[0]).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {9, 20})
    @DisplayName("Creature tokens are not exiled")
    void creatureTokensRemainOnTheBattlefield(int result) {
        harness.forceDieRolls(result);
        GrizzlyBears tokenCard = new GrizzlyBears();
        tokenCard.setToken(true);
        var token = harness.addToBattlefieldAndReturn(player1, tokenCard);
        var creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castAcrobatics();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(token);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(creature.getCard());
        advanceToEndStep();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(token).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 20})
    @DisplayName("A borrowed creature returns under its owner's control after either roll")
    void borrowedCreaturesReturnToTheirOwnerAfterBothRollOutcomes(int result) {
        harness.forceDieRolls(result);
        var creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        setOwnerAndController(creature, player2, player1);

        castAcrobatics();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).containsExactly(creature.getCard());
        advanceToEndStep();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    private void castAcrobatics() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new LaezelsAcrobatics()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveInstant(player1, 0);
    }

    private void advanceToEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
    }

    @Test
    @DisplayName("The delayed return doesn't return a card that left exile and was exiled again")
    void delayedReturnDoesNotFollowACardExiledAgain() {
        harness.forceDieRolls(1);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castAcrobatics();
        gd.removeFromExile(bears.getCard().getId());
        gd.addToExile(player1.getId(), bears.getCard());
        advanceToEndStep();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.findExiledCard(bears.getCard().getId())).isNotNull();
    }
}
