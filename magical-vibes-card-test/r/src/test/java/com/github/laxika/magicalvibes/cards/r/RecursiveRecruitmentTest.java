package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(RecursiveRecruitment.class)
class RecursiveRecruitmentTest extends BaseCardTest {

    @Test
    @DisplayName("A cast from hand creates two 2/2 Wizard Soldier Cadets without counters")
    void castFromHandCreatesPlainCadets() {
        harness.setHand(player1, List.of(new RecursiveRecruitment()));
        harness.setGraveyard(player1, fillers(9));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, 0);

        List<Permanent> cadets = cadets();
        assertThat(cadets).hasSize(2).allSatisfy(cadet -> {
            assertThat(cadet.getCard().isToken()).isTrue();
            assertThat(cadet.getCard().getSubtypes()).contains(CardSubtype.WIZARD, CardSubtype.SOLDIER);
            assertThat(gqs.getEffectivePower(gd, cadet)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, cadet)).isEqualTo(2);
            assertThat(cadet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        });
    }

    @Test
    @DisplayName("Flashback puts a +1/+1 counter on each Cadet for every three cards in your graveyard, rounded down")
    void flashbackAddsCountersPerThreeGraveyardCards() {
        Card spell = new RecursiveRecruitment();
        List<Card> graveyard = new ArrayList<>();
        graveyard.add(spell);
        graveyard.addAll(fillers(7));
        harness.setGraveyard(player1, graveyard);
        harness.setGraveyard(player2, fillers(6));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(cadets()).hasSize(2).allSatisfy(cadet -> {
            assertThat(cadet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(gqs.getEffectivePower(gd, cadet)).isEqualTo(4);
        });
        assertThat(gd.findExiledCard(spell.getId())).isNotNull();
    }

    @Test
    @DisplayName("Flashback with fewer than three cards in your graveyard adds no counters")
    void flashbackWithSmallGraveyardAddsNoCounters() {
        Card spell = new RecursiveRecruitment();
        List<Card> graveyard = new ArrayList<>();
        graveyard.add(spell);
        graveyard.addAll(fillers(2));
        harness.setGraveyard(player1, graveyard);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(cadets()).hasSize(2)
                .allSatisfy(cadet -> assertThat(cadet.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero());
    }

    private List<Permanent> cadets() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Cadet"))
                .toList();
    }

    private static List<Card> fillers(int count) {
        return new ArrayList<>(IntStream.range(0, count).<Card>mapToObj(i -> new RecursiveRecruitment()).toList());
    }
}
