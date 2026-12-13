package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GarrukVeiledButcher.class, GrizzlyBears.class, LlanowarElves.class, Shock.class, Forest.class})
@DisplayName("Garruk, Veiled Butcher")
class GarrukVeiledButcherTest extends BaseCardTest {

    @Nested
    @DisplayName("Static exile replacement")
    class ExileReplacement {

        @Test
        @DisplayName("A creature an opponent controls that would die is exiled instead")
        void opponentCreatureIsExiled() {
            addGarruk(3);
            Card elves = new LlanowarElves();
            Permanent elvesPermanent = harness.addToBattlefieldAndReturn(player2, elves);

            harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(elvesPermanent.getId()));
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Llanowar Elves");
            harness.assertNotInGraveyard(player2, "Llanowar Elves");
            assertThat(gd.findExiledCard(elves.getId())).isNotNull();
        }

        @Test
        @DisplayName("A creature you control that dies still goes to your graveyard")
        void ownCreatureGoesToGraveyard() {
            addGarruk(3);
            Permanent elves = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());

            harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(elves.getId()));
            harness.passBothPriorities();

            harness.assertInGraveyard(player1, "Llanowar Elves");
        }
    }

    @Nested
    @DisplayName("+2")
    class PlusTwo {

        @Test
        @DisplayName("The target gets -4/-1 and keeps it past end-of-turn cleanup")
        void shrinkOutlastsTheTurn() {
            Permanent garruk = addGarruk(3);
            Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(bear.getId()));
            harness.passBothPriorities();

            assertThat(garruk.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
            assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(-2);
            assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(1);

            harness.forceStep(TurnStep.CLEANUP);
            harness.clearPriorityPassed();
            harness.passBothPriorities();

            assertThat(gd.activePlayerId).isEqualTo(player2.getId());
            assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(-2);
            assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(1);
        }

        @Test
        @DisplayName("May be activated with no target")
        void noTarget() {
            Permanent garruk = addGarruk(3);

            harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of());
            harness.passBothPriorities();

            assertThat(garruk.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        }
    }

    @Nested
    @DisplayName("-2")
    class MinusTwo {

        @Test
        @DisplayName("Each player sacrifices a creature; you get a 4/4 trampling Beast and the opponent's creature is exiled")
        void bothSacrificeAndBeastIsCreated() {
            Permanent garruk = addGarruk(5);
            harness.addToBattlefield(player1, new GrizzlyBears());
            Card opponentBear = new GrizzlyBears();
            harness.addToBattlefield(player2, opponentBear);

            harness.activateAbility(player1, 0, 1, null, null);
            harness.passBothPriorities();

            assertThat(garruk.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
            harness.assertInGraveyard(player1, "Grizzly Bears");
            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            assertThat(gd.findExiledCard(opponentBear.getId())).isNotNull();
            Permanent beast = gd.playerBattlefields.get(player1.getId()).stream()
                    .filter(p -> p.getCard().getName().equals("Beast"))
                    .findFirst().orElseThrow();
            assertThat(gqs.getEffectivePower(gd, beast)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, beast)).isEqualTo(4);
            assertThat(gqs.hasKeyword(gd, beast, Keyword.TRAMPLE)).isTrue();
        }

        @Test
        @DisplayName("No Beast is created when you sacrificed no creature")
        void noBeastWithoutOwnSacrifice() {
            addGarruk(5);
            harness.addToBattlefield(player2, new GrizzlyBears());

            harness.activateAbility(player1, 0, 1, null, null);
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            harness.assertNotOnBattlefield(player1, "Beast");
        }
    }

    @Nested
    @DisplayName("-3")
    class MinusThree {

        @Test
        @DisplayName("No card is drawn when the opponent discards two nonland cards")
        void noDrawForTwoNonlandDiscards() {
            addGarruk(5);
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of(new Shock(), new GrizzlyBears()));

            activateMinusThreeAndDiscard();

            assertThat(gd.playerHands.get(player2.getId())).isEmpty();
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("You draw a card when the opponent discards a land among the two cards")
        void drawWhenALandIsDiscarded() {
            addGarruk(5);
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of(new Shock(), new Forest()));

            activateMinusThreeAndDiscard();

            assertThat(gd.playerHands.get(player2.getId())).isEmpty();
            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        }

        @Test
        @DisplayName("You draw a card when the opponent can discard only one nonland card")
        void drawWhenOnlyOneCardIsDiscarded() {
            addGarruk(5);
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of(new Shock()));

            activateMinusThreeAndDiscard();

            harness.assertInGraveyard(player2, "Shock");
            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        }

        @Test
        @DisplayName("You draw a card when the opponent has no cards to discard")
        void drawWhenOpponentHandIsEmpty() {
            addGarruk(5);
            harness.setHand(player1, List.of());
            harness.setHand(player2, List.of());

            activateMinusThreeAndDiscard();

            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        }

        private void activateMinusThreeAndDiscard() {
            harness.activateAbility(player1, 0, 2, null, null);
            harness.passBothPriorities();
            int index = 0;
            while (gd.interaction.activeInteraction() instanceof PendingInteraction.DiscardChoice) {
                harness.handleCardChosen(player2, index++);
            }
            assertThat(gd.interaction.activeInteraction()).isNull();
        }
    }

    private Permanent addGarruk(int loyalty) {
        Permanent garruk = harness.addToBattlefieldAndReturn(player1, new GarrukVeiledButcher());
        garruk.setCounterCount(CounterType.LOYALTY, loyalty);
        garruk.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return garruk;
    }
}
