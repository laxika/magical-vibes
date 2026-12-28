package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.SkipKind;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChronatogTotem.class})
class ChronatogTotemTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping Chronatog Totem adds blue mana")
    void tappingAddsBlueMana() {
        Permanent totem = addReadyTotem();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(totem.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Chronatog Totem becomes a blue 1/2 Atog artifact creature")
    void animatesIntoBlueAtog() {
        Permanent totem = addReadyTotem();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, totem)).isTrue();
        assertThat(gqs.isArtifact(gd, totem)).isTrue();
        assertThat(gqs.getEffectivePower(gd, totem)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, totem)).isEqualTo(2);
        assertThat(gqs.getEffectiveColors(gd, totem)).containsExactly(CardColor.BLUE);
        assertThat(gqs.getEffectiveSubtypes(gd, totem)).contains(CardSubtype.ATOG);
    }

    @Test
    @DisplayName("The pump ability boosts the creature, queues a skipped turn, and is once per turn")
    void pumpsAndSkipsNextTurnOncePerTurn() {
        Permanent totem = addReadyTotem();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, totem)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, totem)).isEqualTo(5);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);

        harness.clearPriorityPassed();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The pump ability cannot be activated while Chronatog Totem is not a creature")
    void pumpRequiresCreature() {
        addReadyTotem();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not a creature");
    }

    @Test
    @DisplayName("Animation and pump effects expire at end of turn")
    void temporaryEffectsExpireAtEndOfTurn() {
        Permanent totem = addReadyTotem();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, totem)).isFalse();
        assertThat(gqs.getEffectiveSubtypes(gd, totem)).doesNotContain(CardSubtype.ATOG);
    }

    @Test
    @DisplayName("Reanimating the Totem preserves its pump bonus")
    void reanimationPreservesPump() {
        Permanent totem = addReadyTotem();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, totem)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, totem)).isEqualTo(5);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The next controller turn is skipped and the animation expires")
    void actuallySkipsNextTurn() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        Permanent totem = addReadyTotem();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        harness.passUntilWithNoAttackers(player2, TurnStep.END_STEP);
        assertThat(gqs.isCreature(gd, totem)).isFalse();
        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isZero();
    }

    @Test
    @DisplayName("The pump activation limit applies before the ability resolves")
    void pumpCannotBeActivatedTwiceOnStack() {
        Permanent totem = addReadyTotem();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        harness.activateAbility(player1, 0, 2, null, null);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, totem)).isEqualTo(4);
        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
    }

    @Test
    @DisplayName("The controller still skips a turn if the Totem leaves before its pump resolves")
    void skipStillResolvesWithoutSource() {
        Permanent totem = addReadyTotem();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, 2, null, null);

        gd.playerBattlefields.get(player1.getId()).remove(totem);
        gd.playerGraveyards.get(player1.getId()).add(totem.getCard());
        harness.passBothPriorities();

        assertThat(FloatingCombatRules.skipNextCount(gd, player1.getId(), SkipKind.TURN)).isEqualTo(1);
        assertThat(FloatingCombatRules.skipNextCount(gd, player2.getId(), SkipKind.TURN)).isZero();
    }

    private Permanent addReadyTotem() {
        Permanent totem = harness.addToBattlefieldAndReturn(player1, new ChronatogTotem());
        totem.setSummoningSick(false);
        return totem;
    }
}
