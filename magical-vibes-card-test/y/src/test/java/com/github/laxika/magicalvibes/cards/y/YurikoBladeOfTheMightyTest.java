package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.m.MoggFanatic;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({YurikoBladeOfTheMighty.class, GrizzlyBears.class, GiantGrowth.class, MoggFanatic.class})
class YurikoBladeOfTheMightyTest extends BaseCardTest {

    @Test
    @DisplayName("A creature you control attacking a player alone gains double strike")
    void loneAttackerGainsDoubleStrike() {
        harness.addToBattlefield(player1, new YurikoBladeOfTheMighty());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DOUBLE_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Does not trigger when more than one creature attacks")
    void noTriggerWithMultipleAttackers() {
        harness.addToBattlefield(player1, new YurikoBladeOfTheMighty());
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1, 2));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, first, Keyword.DOUBLE_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, second, Keyword.DOUBLE_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Double strike wears off at end of turn")
    void doubleStrikeWearsOff() {
        harness.addToBattlefield(player1, new YurikoBladeOfTheMighty());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1));
        resolveAllTriggers();
        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, attacker, Keyword.DOUBLE_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Opponent can't cast a spell during combat")
    void opponentCantCastDuringCombat() {
        harness.addToBattlefield(player1, new YurikoBladeOfTheMighty());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new GiantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player2, "Giant Growth");
    }

    @Test
    @DisplayName("Non-mana abilities can't be activated during combat")
    void nonManaAbilityBlockedDuringCombat() {
        harness.addToBattlefield(player1, new YurikoBladeOfTheMighty());
        harness.addToBattlefield(player2, new MoggFanatic());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("during combat");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Spells can be cast outside combat")
    void spellsAllowedOutsideCombat() {
        harness.addToBattlefield(player1, new YurikoBladeOfTheMighty());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player2, List.of(new GiantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveInstant(player2, 0, bears.getId());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(5);
    }
}
