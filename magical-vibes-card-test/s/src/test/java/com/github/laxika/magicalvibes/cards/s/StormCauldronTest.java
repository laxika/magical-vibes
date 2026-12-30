package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.AshayaSoulOfTheWild;
import com.github.laxika.magicalvibes.cards.c.CrystalVein;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.RazorGolem;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshayaSoulOfTheWild.class, CrystalVein.class, Forest.class, GrizzlyBears.class, Plains.class, RazorGolem.class, StormCauldron.class})
class StormCauldronTest extends BaseCardTest {

    @Test
    @DisplayName("Each player may play one additional land per turn")
    void raisesLandPlayLimitForEachPlayer() {
        harness.addToBattlefield(player1, new StormCauldron());

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(2);
        assertThat(gqs.getMaxLandsThisTurn(gd, player2.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Two Storm Cauldrons grant two additional land plays")
    void twoStormCauldronsStack() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.addToBattlefield(player2, new StormCauldron());

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(3);
        assertThat(gqs.getMaxLandsThisTurn(gd, player2.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("The return trigger waits on the stack before returning the tapped land")
    void returnTriggerWaitsBeforeReturningLand() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 1);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Forest");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("The mana produced by the tapped land remains in the pool")
    void manaRemainsAfterLandReturns() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 1);
        resolveAllTriggers();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Returning a tapped land waits for the triggered ability to resolve")
    void landReturnWaitsForTriggerResolution() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 1);

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Symmetric — an opponent's tapped land also returns to their hand")
    void symmetricReturnsOpponentsTappedLand() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.addToBattlefield(player2, new Forest());

        harness.tapPermanent(player2, 0);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Forest");
        harness.assertInHand(player2, "Forest");
    }

    @Test
    @DisplayName("A creature that becomes a Forest land also returns after producing mana")
    void effectiveLandReturnsToHandAfterProducingMana() {
        harness.addToBattlefield(player1, new StormCauldron());
        addCreatureReady(player1, new AshayaSoulOfTheWild());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        assertThat(gqs.isLand(gd, bears)).isTrue();

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bears), null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Affinity remains locked in while Plains are tapped to cast Razor Golem")
    void affinitySpellUsesPlainsBeforeReturnTriggersResolve() {
        harness.addToBattlefield(player1, new StormCauldron());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Plains());
        }
        harness.setHand(player1, List.of(new RazorGolem()));

        ManaPaymentIntent payForGolem = new ManaPaymentIntent(0, 0, null, null);
        harness.tapPermanentToPayFor(player1, 1, payForGolem);
        harness.tapPermanentToPayFor(player1, 2, payForGolem);
        harness.tapPermanentToPayFor(player1, 3, payForGolem);
        harness.castCreature(player1, 0);

        assertThat(gd.stack).anySatisfy(entry ->
                assertThat(entry.getCard().getName()).isEqualTo("Razor Golem"));

        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Razor Golem");
        assertThat(gd.playerHands.get(player1.getId()))
                .filteredOn(card -> card.getName().equals("Plains"))
                .hasSize(3);
    }

    @Test
    @DisplayName("Without Storm Cauldron a tapped land stays on the battlefield")
    void noReturnWithoutStormCauldron() {
        harness.addToBattlefield(player1, new Forest());

        harness.tapPermanent(player1, 0);

        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Each player can actually play the additional land")
    void allowsAdditionalLandPlay() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest()));

        harness.playLand(player1, 0);
        harness.playLand(player1, 0);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("A tapped land returns to its owner's hand even when another player controls it")
    void returnsTappedLandToItsOwnerHand() {
        harness.addToBattlefield(player1, new StormCauldron());

        Forest forest = new Forest();
        forest.setOwnerId(player1.getId());
        Permanent stolenForest = harness.addToBattlefieldAndReturn(player2, forest);
        setOwnerAndController(stolenForest, player1, player2);

        harness.tapPermanent(player2, 0);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).contains(forest);
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(forest);
    }

    @Test
    @DisplayName("Two return triggers do not return the same land twice")
    void twoCauldronsReturnLandOnlyOnce() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.addToBattlefield(player2, new StormCauldron());
        Forest forest = new Forest();
        harness.addToBattlefield(player1, forest);
        harness.setHand(player1, List.of());

        harness.tapPermanent(player1, 1);

        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A returned land can use the additional land play but does not reset the turn's count")
    void returnedLandCanBeReplayedOnlyWithinAllowance() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.tapPermanent(player1, 1);
        resolveAllTriggers();
        harness.playLand(player1, 0);
        harness.tapPermanent(player1, 1);
        resolveAllTriggers();

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Forest");
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("The opponent can use the additional land play on their own turn")
    void opponentCanUseAdditionalLandPlay() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Forest(), new Forest(), new Forest()));

        harness.playLand(player2, 0);
        harness.playLand(player2, 0);

        assertThatThrownBy(() -> harness.playLand(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(countPermanents(player2, "Forest")).isEqualTo(2);
    }

    @Test
    @DisplayName("A land sacrificed as it is tapped for mana still triggers the return, which returns nothing")
    void landSacrificedForManaTriggersButReturnsNothing() {
        harness.addToBattlefield(player1, new StormCauldron());
        harness.addToBattlefield(player1, new CrystalVein());
        harness.setHand(player1, List.of());

        harness.activateAbility(player1, 1, 1, null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Storm Cauldron");
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Crystal Vein");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }
}
