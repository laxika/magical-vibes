package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.cards.f.ForcefulCultivator;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MasumaroFirstToLive;
import com.github.laxika.magicalvibes.cards.t.TheSkullsporeNexus;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A spell is priced as though it had left the hand it is cast from (CR 601.2a, 601.2f), and pricing it changes nothing:
 * the hand and the cached layered board are the same objects before and after.
 */
@CardUsed({ForcefulCultivator.class, Forest.class, GrizzlyBears.class, MasumaroFirstToLive.class,
        TheSkullsporeNexus.class})
@DisplayName("A spell priced as though it had left its hand")
class SpellPricedOffHandTest extends BaseCardTest {

    private CastingCostService costs;
    private Card nexus;
    private Permanent masumaro;

    @BeforeEach
    void masumaroAndThreeCardsInHand() {
        costs = GameTestEngineContext.get().getBean(CastingCostService.class);
        nexus = new TheSkullsporeNexus();
        masumaro = harness.addToBattlefieldAndReturn(player1, new MasumaroFirstToLive());
        harness.setHand(player1, List.of(new GrizzlyBears(), nexus, new GrizzlyBears()));
    }

    @Test
    @DisplayName("Pricing leaves the hand and the cached board as they are, with and without its zone named")
    void changesNothing() {
        assertThat(gqs.getEffectivePower(gd, masumaro)).isEqualTo(6);
        List<Card> hand = gd.playerHands.get(player1.getId());
        List<Card> cards = List.copyOf(hand);
        Object board = gd.layeredBoardCache;

        // Masumaro is 4/4 with the spell gone.
        assertThat(costs.getCastCostModifier(gd, player1.getId(), nexus, 0, Zone.HAND)).isEqualTo(-4);
        assertThat(costs.getCastCostModifier(gd, player1.getId(), nexus)).isEqualTo(-4);

        assertThat(gd.playerHands.get(player1.getId())).isSameAs(hand).containsExactlyElementsOf(cards);
        assertThat(gd.layeredBoardCache).isSameAs(board);
        assertThat(gqs.getEffectivePower(gd, masumaro)).isEqualTo(6);
    }

    @Test
    @DisplayName("A scope whose board was built with the card in hand neither prices it nor is changed by its price")
    void insideAnOpenScope() {
        gqs.withQueryScope(gd, () -> {
            LayerSystemService.Pass scope = LayerSystemService.activePass();
            LayerSystemService.LayeredBoardState board = scope.board();
            assertThat(gqs.getEffectivePower(gd, masumaro)).isEqualTo(6);

            assertThat(costs.getCastCostModifier(gd, player1.getId(), nexus, 0, Zone.HAND)).isEqualTo(-4);

            assertThat(LayerSystemService.activePass()).isSameAs(scope);
            assertThat(scope.board()).isSameAs(board);
            assertThat(gqs.getEffectivePower(gd, masumaro)).isEqualTo(6);
            return null;
        });
    }

    @Test
    @DisplayName("A price that fails in the middle leaves the hand, the board and the enclosing scope as they were")
    void failingInTheMiddle() {
        gqs.withQueryScope(gd, () -> {
            LayerSystemService.Pass scope = LayerSystemService.activePass();
            List<Card> hand = gd.playerHands.get(player1.getId());
            Object board = gd.layeredBoardCache;

            assertThatThrownBy(() -> costs.getCastCostModifier(gd, player1.getId(), nexus,
                    (CastingCostService.CostModifierSnapshot) null, Zone.HAND))
                    .isInstanceOf(NullPointerException.class);

            assertThat(LayerSystemService.activePass()).isSameAs(scope);
            assertThat(LayerSystemService.handOf(gd, player1.getId())).isSameAs(hand);
            assertThat(gd.playerHands.get(player1.getId())).isSameAs(hand);
            assertThat(gd.layeredBoardCache).isSameAs(board);
            return null;
        });
        assertThat(LayerSystemService.activePass()).isNull();
    }

    @Test
    @DisplayName("A card priced for a cast from another zone leaves the hand counted as it is")
    void fromAnotherZone() {
        assertThat(costs.getCastCostModifier(gd, player1.getId(), new TheSkullsporeNexus(), 0, Zone.EXILE))
                .isEqualTo(-6);
    }

    @Test
    @DisplayName("A reduction that looks at the cards in hand sees the hand the spell left")
    void reductionByCardsInHand() {
        Card cultivator = new ForcefulCultivator();
        harness.setHand(player1, List.of(cultivator, new GrizzlyBears()));
        assertThat(costs.getCastCostModifier(gd, player1.getId(), cultivator, 0, Zone.HAND)).isEqualTo(-2);

        harness.setHand(player1, List.of(cultivator, new Forest()));
        assertThat(costs.getCastCostModifier(gd, player1.getId(), cultivator, 0, Zone.HAND)).isZero();
    }
}
