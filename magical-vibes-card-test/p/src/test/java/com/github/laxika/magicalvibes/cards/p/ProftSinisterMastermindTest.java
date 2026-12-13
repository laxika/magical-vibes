package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ProftSinisterMastermind.class, GrizzlyBears.class, Swamp.class})
class ProftSinisterMastermindTest extends BaseCardTest {

    private static List<Card> bears(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new GrizzlyBears());
        }
        return cards;
    }

    private void prepareCast(int graveyardSize) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, bears(graveyardSize));
        harness.setHand(player1, List.of(new ProftSinisterMastermind()));
        harness.addMana(player1, ManaColor.BLACK, 3);
    }

    @Nested
    @DisplayName("Threshold cast restriction")
    class Threshold {

        @Test
        @DisplayName("Can be cast with seven cards in your graveyard")
        void castableWithSevenCards() {
            prepareCast(7);

            harness.castCreature(player1, 0);
            harness.passBothPriorities();

            harness.assertOnBattlefield(player1, "Proft, Sinister Mastermind");
        }

        @Test
        @DisplayName("Can't be cast with only six cards in your graveyard")
        void notCastableWithSixCards() {
            prepareCast(6);

            assertThatThrownBy(() -> harness.castCreature(player1, 0))
                    .isInstanceOf(IllegalStateException.class);
            harness.assertInHand(player1, "Proft, Sinister Mastermind");
        }

        @Test
        @DisplayName("Cards in an opponent's graveyard don't count")
        void opponentsGraveyardDoesNotCount() {
            prepareCast(0);
            harness.setGraveyard(player2, bears(7));

            assertThatThrownBy(() -> harness.castCreature(player1, 0))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("Hand ability")
    class HandAbility {

        @Test
        @DisplayName("Discards itself and gives target creature -3/-1 until end of turn")
        void shrinksTargetCreature() {
            harness.setHand(player1, List.of(new ProftSinisterMastermind()));
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLACK, 1);

            harness.activateHandAbility(player1, 0, bears.getId());
            harness.assertInGraveyard(player1, "Proft, Sinister Mastermind");
            harness.passBothPriorities();

            assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(-1);
            assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(1);
        }


        @Test
        @DisplayName("The boost wears off at end of turn")
        void wearsOff() {
            harness.setHand(player1, List.of(new ProftSinisterMastermind()));
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.BLACK, 1);

            harness.activateHandAbility(player1, 0, bears.getId());
            harness.passBothPriorities();
            harness.forceStep(TurnStep.END_STEP);
            harness.clearPriorityPassed();
            harness.passBothPriorities();

            assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(2);
        }

        @Test
        @DisplayName("Can't target a noncreature permanent")
        void rejectsNonCreature() {
            harness.setHand(player1, List.of(new ProftSinisterMastermind()));
            harness.addMana(player1, ManaColor.BLACK, 1);
            Permanent land = harness.addToBattlefieldAndReturn(player1,
                    new Swamp());

            assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, land.getId()))
                    .isInstanceOf(IllegalStateException.class);
            harness.assertInHand(player1, "Proft, Sinister Mastermind");
        }
    }
}
