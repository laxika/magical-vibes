package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GerminateRecruits.class})
class GerminateRecruitsTest extends BaseCardTest {

    private void castGerminateRecruits() {
        harness.setHand(player1, List.of(new GerminateRecruits()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("Creates one 2/2 colorless Wizard Soldier Cadet for each life gained this turn")
    void createsCadetsEqualToLifeGained() {
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 3);

        castGerminateRecruits();

        List<Permanent> cadets = findPermanents(player1, "Cadet");
        assertThat(cadets).hasSize(3);
        assertThat(cadets).allSatisfy(cadet -> {
            assertThat(cadet.getCard().isToken()).isTrue();
            assertThat(cadet.getCard().getPower()).isEqualTo(2);
            assertThat(cadet.getCard().getToughness()).isEqualTo(2);
            assertThat(cadet.getCard().getColor()).isNull();
            assertThat(cadet.getCard().getSubtypes())
                    .containsExactlyInAnyOrder(CardSubtype.WIZARD, CardSubtype.SOLDIER);
        });
    }

    @Test
    @DisplayName("Creates no tokens when you gained no life this turn")
    void createsNothingWithoutLifeGain() {
        castGerminateRecruits();

        assertThat(findPermanents(player1, "Cadet")).isEmpty();
    }

    @Test
    @DisplayName("Counts only life you gained, not an opponent's")
    void ignoresOpponentLifeGain() {
        LifeHistoryFixtures.gainedLife(gd, player2.getId(), 5);
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 1);

        castGerminateRecruits();

        assertThat(findPermanents(player1, "Cadet")).hasSize(1);
        assertThat(findPermanents(player2, "Cadet")).isEmpty();
    }
}
