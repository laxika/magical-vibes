package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.m.MeddlingMage;
import com.github.laxika.magicalvibes.cards.s.SuddenShock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ThinkTwice.class})
class ThinkTwiceTest extends BaseCardTest {

    @Test
    @DisplayName("Flashback requires more mana than the normal casting cost")
    void flashbackCannotUseNormalCastingCost() {
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Think Twice");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Casting draws one card")
    void castingDrawsOneCard() {
        harness.castFromHand(player1, new ThinkTwice(), "{1}{U}");
        harness.passBothPriorities();

        // Hand had 1 card (Think Twice), cast it (0 cards), drew 1 card from effect
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Goes to caster's graveyard after resolving")
    void goesToGraveyardAfterResolving() {
        harness.castFromHand(player1, new ThinkTwice(), "{1}{U}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Think Twice");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Flashback from graveyard draws one card")
    void flashbackDrawsOneCard() {
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
    }

    @Test
    @DisplayName("Flashback spell is exiled after resolving")
    void flashbackExilesAfterResolving() {
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveFlashback(player1, 0, null);

        harness.assertNotInGraveyard(player1, "Think Twice");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Think Twice"));
    }

    @Test
    @DisplayName("Flashback puts spell on stack as instant spell")
    void flashbackPutsOnStackAsSpell() {
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castFlashback(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Think Twice");
        assertThat(gd.stack.getFirst().isCastWithFlashback()).isTrue();
    }

    @Test
    @DisplayName("Cannot cast flashback without enough mana")
    void flashbackFailsWithoutMana() {
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        // Only 1 blue mana, but flashback costs {2}{U}
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The same card draws once from hand and once with flashback")
    void normalCastThenFlashbackDrawsTwice() {
        ThinkTwice spell = new ThinkTwice();
        ThinkTwice firstDraw = new ThinkTwice();
        ThinkTwice secondDraw = new ThinkTwice();
        harness.setLibrary(player1, List.of(firstDraw, secondDraw));
        int opponentHandSize = gd.playerHands.get(player2.getId()).size();

        harness.castFromHand(player1, spell, "{1}{U}");
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw);
        harness.assertInGraveyard(player1, "Think Twice");
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw, secondDraw);
        assertThat(gd.playerHands.get(player2.getId())).hasSize(opponentHandSize);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.assertNotInGraveyard(player1, "Think Twice");
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(spell);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Flashback still requires blue mana")
    void flashbackCannotBePaidWithOnlyColorlessMana() {
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Think Twice");
        assertThat(gd.stack).isEmpty();
    }

    @Nested
    @DisplayName("Flashback is offered exactly when the cast is allowed")
    @CardUsed({ThinkTwice.class, SuddenShock.class, MeddlingMage.class})
    class FlashbackAvailability {

        @Test
        @DisplayName("Is offered from the graveyard when its flashback cost can be paid")
        void offeredWhenAffordable() {
            harness.setGraveyard(player1, List.of(new ThinkTwice()));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.ensurePriority(player1);

            assertThat(playableFlashbackIndices()).containsExactly(0);
        }

        @Test
        @DisplayName("Is neither offered nor castable while a split second spell is on the stack")
        void notOfferedDuringSplitSecond() {
            harness.setGraveyard(player1, List.of(new ThinkTwice()));
            harness.setHand(player2, List.of(new SuddenShock()));
            harness.addMana(player2, ManaColor.RED, 2);
            harness.castInstant(player2, 0, player1.getId());
            harness.passPriority(player2);
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            assertThat(playableFlashbackIndices()).isEmpty();
            assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                    .isInstanceOf(IllegalStateException.class);
            harness.assertInGraveyard(player1, "Think Twice");
        }

        @Test
        @DisplayName("Is neither offered nor castable while its name can't be cast")
        void notOfferedUnderNameLock() {
            harness.addToBattlefieldAndReturn(player2, new MeddlingMage()).setChosenName("Think Twice");
            harness.setGraveyard(player1, List.of(new ThinkTwice()));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.ensurePriority(player1);

            assertThat(playableFlashbackIndices()).isEmpty();
            assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                    .isInstanceOf(IllegalStateException.class);
            harness.assertInGraveyard(player1, "Think Twice");
        }

        private List<Integer> playableFlashbackIndices() {
            return harness.getGameActionAvailabilityService().getPlayableFlashbackIndices(gd, player1.getId());
        }
    }
}
