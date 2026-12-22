package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AzoriusCharm.class, GrizzlyBears.class})
class AzoriusCharmTest extends BaseCardTest {

    private void addWU() {
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
    }

    @Nested
    @CardUsed({AzoriusCharm.class, GrizzlyBears.class})
    @DisplayName("Mode 0: Creatures you control gain lifelink until end of turn")
    class LifelinkMode {

        @Test
        @DisplayName("Two charms on the same attacker gain life only once for its combat damage")
        void multipleLifelinkGrantsAreRedundant() {
            Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
            harness.setLife(player1, 20);
            harness.setLife(player2, 20);
            harness.setHand(player1, List.of(new AzoriusCharm(), new AzoriusCharm()));
            addWU();
            addWU();

            harness.castInstant(player1, 0, 0, null);
            harness.passBothPriorities();
            harness.castInstant(player1, 0, 0, null);
            harness.passBothPriorities();

            attacker.setAttacking(true);
            attacker.setAttackTarget(player2.getId());
            resolveCombat();

            harness.assertLife(player1, 22);
            harness.assertLife(player2, 18);
        }

        @Test
        @DisplayName("Affects only the creatures you control as it resolves")
        void affectsCreaturesPresentAtResolutionOnly() {
            Permanent original = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AzoriusCharm()));
            addWU();

            harness.castInstant(player1, 0, 0, null);
            Permanent beforeResolution = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.passBothPriorities();
            Permanent afterResolution = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            assertThat(gqs.hasKeyword(gd, original, Keyword.LIFELINK)).isTrue();
            assertThat(gqs.hasKeyword(gd, beforeResolution, Keyword.LIFELINK)).isTrue();
            assertThat(gqs.hasKeyword(gd, afterResolution, Keyword.LIFELINK)).isFalse();
        }

        @Test
        @DisplayName("Grants lifelink to your creatures")
        void grantsLifelink() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AzoriusCharm()));
            addWU();

            harness.castInstant(player1, 0, 0, null);
            harness.passBothPriorities();

            Permanent bears = findPermanent(player1, "Grizzly Bears");
            assertThat(gqs.hasKeyword(gd, bears, Keyword.LIFELINK)).isTrue();
        }

        @Test
        @DisplayName("Does not grant lifelink to opponent creatures")
        void doesNotGrantOpponentCreatures() {
            harness.addToBattlefield(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new AzoriusCharm()));
            addWU();

            harness.castInstant(player1, 0, 0, null);
            harness.passBothPriorities();

            Permanent bears = findPermanent(player2, "Grizzly Bears");
            assertThat(gqs.hasKeyword(gd, bears, Keyword.LIFELINK)).isFalse();
        }

        @Test
        @DisplayName("Lifelink wears off at end of turn")
        void wearsOffAtEndOfTurn() {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.setHand(player1, List.of(new AzoriusCharm()));
            addWU();

            harness.castInstant(player1, 0, 0, null);
            harness.passBothPriorities();

            harness.forceStep(TurnStep.END_STEP);
            harness.clearPriorityPassed();
            harness.passBothPriorities();

            Permanent bears = findPermanent(player1, "Grizzly Bears");
            assertThat(gqs.hasKeyword(gd, bears, Keyword.LIFELINK)).isFalse();
        }
    }

    @Nested
    @CardUsed({AzoriusCharm.class, GrizzlyBears.class})
    @DisplayName("Mode 1: Draw a card")
    class DrawMode {

        @Test
        @DisplayName("Draws one card")
        void drawsOneCard() {
            harness.setHand(player1, List.of(new AzoriusCharm()));
            harness.setLibrary(player1, List.of(new GrizzlyBears()));
            addWU();

            harness.castInstant(player1, 0, 1, null);
            harness.passBothPriorities();

            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
            harness.assertInHand(player1, "Grizzly Bears");
            harness.assertInGraveyard(player1, "Azorius Charm");
        }
    }

    @Nested
    @CardUsed({AzoriusCharm.class, GrizzlyBears.class})
    @DisplayName("Mode 2: Put target attacking or blocking creature on top of library")
    class TuckMode {

        @Test
        @DisplayName("Puts your own blocking creature on top of your library")
        void tucksOwnBlockingCreature() {
            Permanent blocker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            blocker.setBlocking(true);
            int librarySize = gd.playerDecks.get(player1.getId()).size();
            harness.setHand(player1, List.of(new AzoriusCharm()));
            addWU();

            harness.castInstant(player1, 0, 2, blocker.getId());
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player1, "Grizzly Bears");
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(librarySize + 1);
            assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(blocker.getCard());
        }

        @Test
        @DisplayName("Does nothing if the target stops attacking before resolution")
        void doesNotTuckCreatureThatStopsAttackingBeforeResolution() {
            Permanent attacker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            attacker.setAttacking(true);
            attacker.setAttackTarget(player1.getId());
            int librarySize = gd.playerDecks.get(player2.getId()).size();
            harness.setHand(player1, List.of(new AzoriusCharm()));
            addWU();

            harness.castInstant(player1, 0, 2, attacker.getId());
            attacker.setAttacking(false);
            attacker.setAttackTarget(null);
            harness.passBothPriorities();

            harness.assertOnBattlefield(player2, "Grizzly Bears");
            assertThat(gd.playerDecks.get(player2.getId())).hasSize(librarySize);
            harness.assertInGraveyard(player1, "Azorius Charm");
        }

        @Test
        @DisplayName("Puts a creature controlled by another player into its owner's library")
        void tucksToOwnersLibraryWhenControlledByOpponent() {
            GrizzlyBears card = new GrizzlyBears();
            card.setOwnerId(player1.getId());
            Permanent attacker = harness.addToBattlefieldAndReturn(player2, card);
            attacker.setAttacking(true);
            attacker.setAttackTarget(player1.getId());
            int ownerLibrarySize = gd.playerDecks.get(player1.getId()).size();
            int controllerLibrarySize = gd.playerDecks.get(player2.getId()).size();
            harness.setHand(player1, List.of(new AzoriusCharm()));
            addWU();

            harness.castInstant(player1, 0, 2, attacker.getId());
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            assertThat(gd.playerDecks.get(player1.getId())).hasSize(ownerLibrarySize + 1);
            assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(card);
            assertThat(gd.playerDecks.get(player2.getId())).hasSize(controllerLibrarySize);
        }

        @Test
        @DisplayName("Puts attacking creature on top of owner's library")
        void tucksAttackingCreature() {
            Permanent attacker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            attacker.setAttackTarget(player1.getId());
            UUID targetId = attacker.getId();
            int deckSizeBefore = gd.playerDecks.get(player2.getId()).size();

            harness.setHand(player1, List.of(new AzoriusCharm()));
            addWU();

            harness.castInstant(player1, 0, 2, targetId);
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            List<Card> deck = gd.playerDecks.get(player2.getId());
            assertThat(deck).hasSize(deckSizeBefore + 1);
            assertThat(deck.getFirst().getName()).isEqualTo("Grizzly Bears");
        }

        @Test
        @DisplayName("Cannot target a non-attacking, non-blocking creature")
        void cannotTargetIdleCreature() {
            harness.addToBattlefield(player2, new GrizzlyBears());
            UUID idleId = harness.getPermanentId(player2, "Grizzly Bears");
            Permanent attacker = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            attacker.setSummoningSick(false);
            attacker.setAttacking(true);
            attacker.setAttackTarget(player1.getId());

            harness.setHand(player1, List.of(new AzoriusCharm()));
            addWU();

            assertThatThrownBy(() -> harness.castInstant(player1, 0, 2, idleId))
                    .isInstanceOf(IllegalStateException.class);
        }
    }
}
