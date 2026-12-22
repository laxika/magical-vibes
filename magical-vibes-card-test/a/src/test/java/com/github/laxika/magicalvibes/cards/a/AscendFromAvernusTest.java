package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.g.GarrukWildspeaker;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AscendFromAvernus.class, GrizzlyBears.class, GarrukWildspeaker.class,
        ChandraNalaar.class, Plains.class, Ornithopter.class, SoulWarden.class, GrafdiggersCage.class})
class AscendFromAvernusTest extends BaseCardTest {

    @Test
    @DisplayName("Returns own creatures and planeswalkers with mana value X or less and exiles itself")
    void returnsEligibleCardsAndExilesSpell() {
        Card bears = new GrizzlyBears();
        Card garruk = new GarrukWildspeaker();
        Card chandra = new ChandraNalaar();
        Card plains = new Plains();
        Card opponentBears = new GrizzlyBears();
        AscendFromAvernus ascend = new AscendFromAvernus();
        harness.setGraveyard(player1, List.of(bears, garruk, chandra, plains));
        harness.setGraveyard(player2, List.of(opponentBears));
        harness.setHand(player1, List.of(ascend));
        harness.addMana(player1, ManaColor.WHITE, 7);

        harness.castAndResolveSorcery(player1, 0, 4);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard)
                .containsExactlyInAnyOrder(bears, garruk);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .containsExactly(chandra, plains);
        assertThat(gd.exiledCards)
                .anyMatch(entry -> entry.card().getId().equals(ascend.getId()));
    }

    @Test
    @DisplayName("X zero returns zero-mana artifact creatures but not lands or higher-mana creatures")
    void zeroReturnsOnlyEligibleZeroManaCards() {
        Card thopter = new Ornithopter();
        Card bears = new GrizzlyBears();
        Card plains = new Plains();
        AscendFromAvernus ascend = new AscendFromAvernus();
        harness.setGraveyard(player1, List.of(thopter, bears, plains));
        harness.setHand(player1, List.of(ascend));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactly(thopter);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears, plains);
        assertThat(gd.exiledCards)
                .anyMatch(entry -> entry.card().getId().equals(ascend.getId()));
    }

    @Test
    @DisplayName("Returns every eligible card even when their combined mana value exceeds X")
    void returnsAllCopiesWithoutCombinedManaValueLimit() {
        Card firstBears = new GrizzlyBears();
        Card secondBears = new GrizzlyBears();
        AscendFromAvernus ascend = new AscendFromAvernus();
        harness.setGraveyard(player1, List.of(firstBears, secondBears));
        harness.setHand(player1, List.of(ascend));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castAndResolveSorcery(player1, 0, 2);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getCard).containsExactlyInAnyOrder(firstBears, secondBears);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards)
                .anyMatch(entry -> entry.card().getId().equals(ascend.getId()));
    }

    @Test
    @DisplayName("Creatures return simultaneously, so each returned Soul Warden sees the other enter")
    @CardUsed({AscendFromAvernus.class, SoulWarden.class})
    void returnedCreaturesSeeEachOtherEnter() {
        harness.setGraveyard(player1, List.of(new SoulWarden(), new SoulWarden()));
        harness.setHand(player1, List.of(new AscendFromAvernus()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.setLife(player1, 20);

        harness.castAndResolveSorcery(player1, 0, 1);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Grafdigger's Cage keeps creature cards in the graveyard while a planeswalker returns with its loyalty")
    @CardUsed({AscendFromAvernus.class, GrafdiggersCage.class, GrizzlyBears.class, GarrukWildspeaker.class})
    void cageStopsOnlyCreatureCards() {
        Card bears = new GrizzlyBears();
        Card garruk = new GarrukWildspeaker();
        AscendFromAvernus ascend = new AscendFromAvernus();
        harness.addToBattlefield(player2, new GrafdiggersCage());
        harness.setGraveyard(player1, List.of(bears, garruk));
        harness.setHand(player1, List.of(ascend));
        harness.addMana(player1, ManaColor.WHITE, 7);

        harness.castAndResolveSorcery(player1, 0, 4);

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement().satisfies(permanent -> {
            assertThat(permanent.getCard()).isSameAs(garruk);
            assertThat(permanent.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        });
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears);
        assertThat(gd.exiledCards)
                .anyMatch(entry -> entry.card().getId().equals(ascend.getId()));
    }

    @Test
    @DisplayName("Exiles itself even when the controller's graveyard is empty")
    void exilesSpellWithEmptyGraveyard() {
        AscendFromAvernus ascend = new AscendFromAvernus();
        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of(ascend));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards)
                .anyMatch(entry -> entry.card().getId().equals(ascend.getId()));
    }
}
