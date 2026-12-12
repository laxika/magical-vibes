package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.d.DawntreaderElk;
import com.github.laxika.magicalvibes.cards.v.VampireNighthawk;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({IngrisStingerquill.class, DawntreaderElk.class, VampireNighthawk.class})
class IngrisStingerquillTest extends BaseCardTest {

    @Test
    @DisplayName("Each attacking creature you control deals 1 damage to each opponent")
    void eachAttackerDealsOneDamage() {
        addCreatureReady(player1, new IngrisStingerquill());
        addCreatureReady(player1, new DawntreaderElk());

        declareAttackers(player1, List.of(0, 1));

        assertThat(gd.stack).hasSize(2);
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            harness.passBothPriorities();
            harness.passBothPriorities();
        });

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("The attacking creature is the source of the damage")
    void attackerIsDamageSource() {
        addCreatureReady(player1, new IngrisStingerquill());
        addCreatureReady(player1, new VampireNighthawk());

        declareAttackers(player1, List.of(1));

        assertThat(gd.stack).hasSize(1);
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("Does not trigger for an opponent's attacking creature")
    void doesNotTriggerForOpponentAttacker() {
        addCreatureReady(player1, new IngrisStingerquill());
        addCreatureReady(player2, new DawntreaderElk());

        declareAttackers(player2, List.of(0));

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("{4}: creates a 2/2 Cadet token and gives creatures you control haste")
    void activatedAbilityCreatesCadetAndGrantsHaste() {
        harness.addToBattlefield(player1, new IngrisStingerquill());
        Permanent elk = harness.addToBattlefieldAndReturn(player1, new DawntreaderElk());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new DawntreaderElk());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        Permanent cadet = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Cadet"))
                .findFirst().orElseThrow();
        assertThat(cadet.getCard().getPower()).isEqualTo(2);
        assertThat(cadet.getCard().getToughness()).isEqualTo(2);
        assertThat(cadet.getCard().getSubtypes()).contains(CardSubtype.WIZARD, CardSubtype.SOLDIER);
        assertThat(gqs.hasKeyword(gd, cadet, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, elk, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposing, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Haste from the activated ability wears off at end of turn")
    void hasteWearsOff() {
        harness.addToBattlefield(player1, new IngrisStingerquill());
        Permanent elk = harness.addToBattlefieldAndReturn(player1, new DawntreaderElk());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, elk, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, elk, Keyword.HASTE)).isFalse();
    }

}
