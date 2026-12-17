package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.s.SnapcasterMage;
import com.github.laxika.magicalvibes.model.CastCostChoices;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.z.ZiatorasEnvoy;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BurstLightning.class, HillGiant.class, Plains.class})
class BurstLightningTest extends BaseCardTest {

    @Test
    void deals2DamageToAnyTargetWithoutKicker() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 1);

        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        harness.castInstant(player1, 0, giant.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Hill Giant");
        assertThat(giant.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    void deals4DamageToAnyTargetWhenKicked() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 5);

        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        harness.castKickedInstant(player1, 0, giant.getId());
        harness.passBothPriorities();

        assertThat(harness.getGameData().playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(giant.getId()));
    }

    @Test
    void dealsDamageToPlayer() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 5);

        int lifeBefore = gd.getLife(player2.getId());
        harness.castKickedInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 4);
    }

    @Test
    void cannotTargetLand() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 1);
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());

        assertThatThrownBy(() -> harness.castInstant(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature, planeswalker, battle, or player");
    }

    @Test
    void canDeclineKickerEvenWithEnoughMana() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 5);

        int lifeBefore = gd.getLife(player2.getId());
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, lifeBefore - 2);
        harness.assertInGraveyard(player1, "Burst Lightning");
    }

    @Test
    void canTargetItsControllerWhenKicked() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        int lifeBefore = gd.getLife(player1.getId());
        harness.castKickedInstant(player1, 0, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBefore - 4);
    }

    @Test
    void cannotKickWithoutPayingTheAdditionalCost() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 4);

        assertThatThrownBy(() -> harness.castKickedInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        harness.assertInHand(player1, "Burst Lightning");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void doesNotResolveWhenItsOnlyTargetLeavesTheBattlefield() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new BurstLightning(), new BurstLightning()));
        harness.addMana(player1, ManaColor.RED, 6);
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        harness.castInstant(player1, 0, giant.getId());
        harness.castKickedInstant(player1, 0, giant.getId());
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player2, "Hill Giant");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Nested
    @DisplayName("Kicked outside the hand")
    @CardUsed({BurstLightning.class, HillGiant.class, ZiatorasEnvoy.class, FutureSight.class, SnapcasterMage.class})
    class KickedOutsideTheHand {

        @Test
        @DisplayName("A free cast from the top of the library by a may-play trigger offers its kicker before its target")
        void libraryTopMayCastOffersTheKicker() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            harness.setLibrary(player1, List.of(new BurstLightning()));
            addCreatureReady(player1, new ZiatorasEnvoy()).setAttacking(true);
            resolveCombat();
            harness.addMana(player1, ManaColor.COLORLESS, 4);
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Pay the kicker cost ({4})", "Don't pay the kicker cost");
            harness.handleListChoice(player1, "Pay the kicker cost ({4})");
            harness.handlePermanentChosen(player1, giant.getId());
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Hill Giant");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("Cast from the top of the library with Future Sight, it is kicked by paying {4} more")
        void castFromLibraryTopIsKicked() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            prepareLibraryTopCast();
            harness.addMana(player1, ManaColor.RED, 5);

            dispatchKicked(giant.getId(), null);

            assertThat(gd.stack.getLast().isKicked()).isTrue();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            harness.assertNotOnBattlefield(player2, "Hill Giant");
        }

        @Test
        @DisplayName("Cast from the top of the library, a kicker it can't pay is refused before anything is paid")
        void unpayableKickerFromLibraryTopIsRefused() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            prepareLibraryTopCast();
            harness.addMana(player1, ManaColor.RED, 4);

            assertThatThrownBy(() -> dispatchKicked(giant.getId(), null))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isInstanceOf(BurstLightning.class);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Cast from exile with a play permission, it is kicked by paying {4} more")
        void castFromExileIsKicked() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            BurstLightning burstLightning = new BurstLightning();
            harness.setExile(player1, List.of(burstLightning));
            gd.grantExilePlayPermission(burstLightning.getId(), player1.getId(), Duration.PERMANENT);
            harness.forceActivePlayer(player1);
            harness.addMana(player1, ManaColor.RED, 5);

            dispatchKicked(giant.getId(), burstLightning.getId());

            assertThat(gd.stack.getLast().isKicked()).isTrue();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            harness.assertNotOnBattlefield(player2, "Hill Giant");
        }

        @Test
        @DisplayName("Cast from exile by paying life equal to its mana value, its kicker's mana is paid beside the life")
        void castFromExileForLifeIsKicked() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            BurstLightning burstLightning = new BurstLightning();
            harness.setExile(player1, List.of(burstLightning));
            gd.grantExilePlayPermission(burstLightning.getId(),
                    new ExilePlayPermissionEffect(player1.getId()).withForLifeEqualToManaValue(true), null,
                    player1.getId(), Duration.PERMANENT);
            harness.forceActivePlayer(player1);
            harness.addMana(player1, ManaColor.RED, 4);

            dispatchKicked(giant.getId(), burstLightning.getId());

            assertThat(gd.stack.getLast().isKicked()).isTrue();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.assertLife(player1, 19);
            harness.passBothPriorities();
            harness.assertNotOnBattlefield(player2, "Hill Giant");
        }

        @Test
        @DisplayName("Cast with flashback granted by Snapcaster Mage, it is kicked by paying {4} beside the flashback cost")
        void flashbackCastIsKicked() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            BurstLightning burstLightning = grantFlashbackWithSnapcasterMage();
            harness.addMana(player1, ManaColor.RED, 5);

            harness.castFromGraveyardPaying(player1, 0, giant.getId(), CastCostChoices.paying(true, List.of()));

            assertThat(gd.stack.getLast().isKicked()).isTrue();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
            harness.passBothPriorities();
            harness.assertNotOnBattlefield(player2, "Hill Giant");
            assertThat(gd.getPlayerExiledCards(player1.getId())).contains(burstLightning);
        }

        @Test
        @DisplayName("Cast with flashback, a kicker it can't pay is refused before anything is paid")
        void unpayableKickerWithFlashbackIsRefused() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            BurstLightning burstLightning = grantFlashbackWithSnapcasterMage();
            harness.addMana(player1, ManaColor.RED, 4);

            assertThatThrownBy(() -> harness.castFromGraveyardPaying(player1, 0, giant.getId(),
                    CastCostChoices.paying(true, List.of())))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gd.playerGraveyards.get(player1.getId())).contains(burstLightning);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Cast with flashback and not kicked, it deals 2 damage")
        void flashbackCastWithoutKickerDealsTwo() {
            Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
            grantFlashbackWithSnapcasterMage();
            harness.addMana(player1, ManaColor.RED, 5);

            harness.castFromGraveyardPaying(player1, 0, giant.getId(), CastCostChoices.NONE);
            harness.passBothPriorities();

            assertThat(giant.getMarkedDamage()).isEqualTo(2);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(4);
        }

        /** Puts Burst Lightning into player 1's graveyard and gives it flashback with Snapcaster Mage. */
        private BurstLightning grantFlashbackWithSnapcasterMage() {
            BurstLightning burstLightning = new BurstLightning();
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.setGraveyard(player1, List.of(burstLightning));
            harness.castFromHand(player1, new SnapcasterMage(), "{1}{U}");
            harness.passBothPriorities();
            harness.handleMultipleCardsChosen(player1, List.of(burstLightning.getId()));
            harness.passBothPriorities();
            return burstLightning;
        }

        private void prepareLibraryTopCast() {
            harness.addToBattlefield(player1, new FutureSight());
            harness.setLibrary(player1, List.of(new BurstLightning()));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
        }

        private void dispatchKicked(UUID targetId, UUID exileCardId) {
            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                    .targetId(targetId).fromExileCardId(exileCardId).kicked(true)
                    .fromLibraryTop(exileCardId == null ? true : null).build());
        }
    }
}
