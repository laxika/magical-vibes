package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.c.ConcordiaPegasus;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({LyraTolarianArchangel.class, ConcordiaPegasus.class, Island.class})
class LyraTolarianArchangelTest extends BaseCardTest {

    @Nested
    @DisplayName("End step Angel token")
    class EndStepToken {

        @Test
        @DisplayName("Creates a 3/3 blue flying Angel when its controller drew three cards this turn")
        void createsAngelAfterThreeDraws() {
            harness.addToBattlefield(player1, new LyraTolarianArchangel());
            drawCards(player1, 3);

            advanceToEndStep(player1);

            List<Permanent> angels = angelTokens(player1);
            assertThat(angels).hasSize(1);
            Permanent angel = angels.getFirst();
            assertThat(angel.getCard().getColor()).isEqualTo(CardColor.BLUE);
            assertThat(angel.getEffectivePower()).isEqualTo(3);
            assertThat(angel.getEffectiveToughness()).isEqualTo(3);
            assertThat(angel.hasKeyword(Keyword.FLYING)).isTrue();
        }

        @Test
        @DisplayName("Triggers on an opponent's end step too")
        void triggersOnOpponentsEndStep() {
            harness.addToBattlefield(player1, new LyraTolarianArchangel());
            drawCards(player1, 3);

            advanceToEndStep(player2);

            assertThat(angelTokens(player1)).hasSize(1);
        }

        @Test
        @DisplayName("Does nothing when its controller drew only two cards this turn")
        void noTokenAfterTwoDraws() {
            harness.addToBattlefield(player1, new LyraTolarianArchangel());
            drawCards(player1, 2);

            advanceToEndStep(player1);

            assertThat(angelTokens(player1)).isEmpty();
        }

        @Test
        @DisplayName("An opponent's draws do not count")
        void opponentDrawsDoNotCount() {
            harness.addToBattlefield(player1, new LyraTolarianArchangel());
            drawCards(player2, 3);

            advanceToEndStep(player1);

            assertThat(angelTokens(player1)).isEmpty();
            assertThat(angelTokens(player2)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Activated draw ability")
    class ActivatedAbility {

        @Test
        @DisplayName("After activation, Lyra dealing combat damage to a player draws two cards")
        void drawsTwoOnCombatDamage() {
            Permanent lyra = addCreatureReady(player1, new LyraTolarianArchangel());
            activateLyra();
            harness.setHand(player1, new ArrayList<>());
            harness.setLibrary(player1, new ArrayList<>(List.of(new Island(), new Island(), new Island())));

            lyra.setAttacking(true);
            resolveCombat();
            resolveStack();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
            assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        }

        @Test
        @DisplayName("Another creature dealing combat damage does not draw")
        void otherCreatureDoesNotDraw() {
            addCreatureReady(player1, new LyraTolarianArchangel());
            Permanent pegasus = addCreatureReady(player1, new ConcordiaPegasus());
            activateLyra();
            harness.setHand(player1, new ArrayList<>());
            harness.setLibrary(player1, new ArrayList<>(List.of(new Island(), new Island(), new Island())));

            pegasus.setAttacking(true);
            resolveCombat();
            resolveStack();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }

        @Test
        @DisplayName("Without activation, Lyra's combat damage draws nothing")
        void noDrawWithoutActivation() {
            Permanent lyra = addCreatureReady(player1, new LyraTolarianArchangel());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.setHand(player1, new ArrayList<>());
            harness.setLibrary(player1, new ArrayList<>(List.of(new Island(), new Island(), new Island())));

            lyra.setAttacking(true);
            resolveCombat();
            resolveStack();

            assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        }
    }

    private void activateLyra() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
    }

    private void resolveStack() {
        while (!gd.stack.isEmpty() && !gd.interaction.isAwaitingInput()) {
            harness.passBothPriorities();
        }
    }

    private void drawCards(Player player, int count) {
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            library.add(new Island());
        }
        harness.setLibrary(player, library);
        harness.inMutationScope(() -> {
            for (int i = 0; i < count; i++) {
                harness.getDrawService().resolveDrawCard(gd, player.getId());
            }
        });
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }
    }

    private List<Permanent> angelTokens(Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().isToken() && p.getCard().getName().equals("Angel"))
                .toList();
    }
}
