package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HeartstringPuller.class})
class HeartstringPullerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a 2/2 colorless Wizard Soldier token named Cadet")
    void entersCreatesCadet() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new HeartstringPuller()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Heartstring Puller");
        List<Permanent> cadets = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Cadet".equals(p.getCard().getName()))
                .toList();
        assertThat(cadets).hasSize(1);
        Permanent cadet = cadets.getFirst();
        assertThat(gqs.getEffectivePower(gd, cadet)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, cadet)).isEqualTo(2);
        assertThat(cadet.getCard().getSubtypes()).contains(CardSubtype.WIZARD, CardSubtype.SOLDIER);
        assertThat(cadet.getCard().getColor()).isNull();
    }
}
