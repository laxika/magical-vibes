package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RakdosKeyrune;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AugerSpree.class, GrizzlyBears.class, RakdosKeyrune.class, ShivanDragon.class})
class AugerSpreeTest extends BaseCardTest {

    private void castOn(Permanent target) {
        harness.setHand(player1, List.of(new AugerSpree()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    @Test
    @DisplayName("Gives target creature +4/-4")
    void appliesBoost() {
        Permanent dragon = harness.addToBattlefieldAndReturn(player1, new ShivanDragon()); // 5/5
        castOn(dragon);

        assertThat(PermanentGrants.powerBoostOf(gd, dragon)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, dragon)).isEqualTo(-4);
        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, dragon)).isEqualTo(1);
    }

    @Test
    @DisplayName("-4 toughness kills a small creature")
    void killsSmallCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()); // 2/2
        castOn(bears);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bears);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("+4/-4 wears off at end of turn")
    void wearsOffAtEndOfTurn() {
        Permanent dragon = harness.addToBattlefieldAndReturn(player1, new ShivanDragon());
        castOn(dragon);
        assertThat(PermanentGrants.powerBoostOf(gd, dragon)).isEqualTo(4);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, dragon)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, dragon)).isEqualTo(0);
        assertThat(gqs.getEffectivePower(gd, dragon)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, dragon)).isEqualTo(5);
    }

    @Test
    @DisplayName("Fizzles if target is removed before resolution")
    void fizzlesIfTargetRemoved() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        UUID targetId = bears.getId();
        harness.setHand(player1, List.of(new AugerSpree()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, targetId);

        gd.playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
    }

    @Test
    @DisplayName("Can give an opponent's creature +4/-4 without affecting other creatures")
    void boostsOpponentsCreatureOnly() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ShivanDragon());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new ShivanDragon());

        castOn(target);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, other)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, other)).isZero();
        harness.assertInGraveyard(player1, "Auger Spree");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        Permanent keyrune = harness.addToBattlefieldAndReturn(player2, new RakdosKeyrune());

        assertThatThrownBy(() -> castOn(keyrune))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Auger Spree");
    }

    @Test
    @DisplayName("Reduced toughness makes previously marked damage lethal")
    void killsCreatureWithPreviouslyMarkedDamage() {
        Permanent dragon = harness.addToBattlefieldAndReturn(player2, new ShivanDragon());
        dragon.setMarkedDamage(1);

        castOn(dragon);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(dragon);
        harness.assertInGraveyard(player2, "Shivan Dragon");
    }
}
