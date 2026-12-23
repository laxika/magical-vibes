package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.e.ExiledDoomsayer;
import com.github.laxika.magicalvibes.cards.s.SoulSummons;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GathanRaiders.class, ExiledDoomsayer.class, SoulSummons.class})
class GathanRaidersTest extends BaseCardTest {

    @Test
    void getsPlusTwoPlusTwoWithAnEmptyHand() {
        harness.setHand(player1, List.of());
        Permanent raiders = harness.addToBattlefieldAndReturn(player1, new GathanRaiders());

        assertThat(gqs.getEffectivePower(gd, raiders)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, raiders)).isEqualTo(5);
    }

    @Test
    void losesHellbentBoostWhenItsControllerDrawsACard() {
        harness.setHand(player1, List.of());
        Permanent raiders = harness.addToBattlefieldAndReturn(player1, new GathanRaiders());

        harness.setHand(player1, List.of(new GathanRaiders()));

        assertThat(gqs.getEffectivePower(gd, raiders)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, raiders)).isEqualTo(3);
    }

    @Test
    void remainsTwoTwoWhileFaceDown() {
        harness.setHand(player1, List.of(new GathanRaiders()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent raiders = findPermanent(player1, "Gathan Raiders");
        assertThat(raiders.isFaceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, raiders)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, raiders)).isEqualTo(2);
    }

    @Test
    void morphsForThreeAndTurnsFaceUpByDiscardingACard() {
        GathanRaiders discarded = new GathanRaiders();
        harness.setHand(player1, List.of(new GathanRaiders(), discarded));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent raiders = findPermanent(player1, "Gathan Raiders");
        assertThat(raiders.isFaceDown()).isTrue();

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(raiders), 0);
        harness.passBothPriorities();

        assertThat(raiders.isFaceDown()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gqs.getEffectivePower(gd, raiders)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, raiders)).isEqualTo(5);
    }

    @Test
    void cannotTurnFaceUpWithoutACardToDiscard() {
        harness.setHand(player1, List.of(new GathanRaiders()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent raiders = findPermanent(player1, "Gathan Raiders");
        assertThatThrownBy(() -> harness.turnFaceUp(
                player1, gd.playerBattlefields.get(player1.getId()).indexOf(raiders)))
                .isInstanceOf(IllegalStateException.class);
        assertThat(raiders.isFaceDown()).isTrue();
    }

    @Test
    void hellbentDependsOnlyOnItsControllersHand() {
        harness.setHand(player1, List.of(new GathanRaiders()));
        harness.setHand(player2, List.of());
        Permanent raiders = harness.addToBattlefieldAndReturn(player1, new GathanRaiders());

        assertThat(gqs.getEffectivePower(gd, raiders)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, raiders)).isEqualTo(3);

        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new GathanRaiders()));

        assertThat(gqs.getEffectivePower(gd, raiders)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, raiders)).isEqualTo(5);
    }

    @Test
    void discardsTheChosenCardAndRemainsThreeThreeWithAnotherCardInHand() {
        GathanRaiders retained = new GathanRaiders();
        GathanRaiders discarded = new GathanRaiders();
        harness.setHand(player1, List.of(new GathanRaiders(), retained, discarded));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent raiders = findPermanent(player1, "Gathan Raiders");
        assertThat(raiders.isFaceDown()).isTrue();
        assertThat(gqs.getEffectivePower(gd, raiders)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, raiders)).isEqualTo(2);

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(raiders), 1);

        assertThat(raiders.isFaceDown()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(retained);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gqs.getEffectivePower(gd, raiders)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, raiders)).isEqualTo(3);
    }

    @Test
    @DisplayName("Manifested, it pays Exiled Doomsayer's increase with the discard when turned face up for its morph cost")
    void manifestedPaysMorphCostIncreaseWithTheDiscard() {
        harness.addToBattlefield(player2, new ExiledDoomsayer());
        harness.setHand(player1, List.of(new SoulSummons()));
        harness.setLibrary(player1, List.of(new GathanRaiders()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castSorcery(player1, 0, 0);
        resolveAllTriggers();
        Permanent raiders = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(raiders.isManifested()).isTrue();
        GathanRaiders discarded = new GathanRaiders();
        harness.setHand(player1, List.of(discarded));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.turnFaceUp(player1, 0, 0);

        assertThat(raiders.isFaceDown()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
