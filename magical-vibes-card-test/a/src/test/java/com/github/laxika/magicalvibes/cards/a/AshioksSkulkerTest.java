package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(AshioksSkulker.class)
class AshioksSkulkerTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving the ability makes Ashiok's Skulker unblockable this turn")
    void makesSelfUnblockable() {
        Permanent skulker = addCreatureReady(player1, new AshioksSkulker());
        addActivationMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, skulker)).isTrue();
    }

    @Test
    @DisplayName("Unblockable wears off at cleanup")
    void unblockableWearsOffAtCleanup() {
        Permanent skulker = addCreatureReady(player1, new AshioksSkulker());
        addActivationMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, skulker)).isFalse();
    }

    @Test
    @DisplayName("Activating the ability does not tap Ashiok's Skulker")
    void activationDoesNotTap() {
        Permanent skulker = addCreatureReady(player1, new AshioksSkulker());
        addActivationMana();

        harness.activateAbility(player1, 0, null, null);

        assertThat(skulker.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A tapped, summoning-sick Skulker can activate its ability")
    void canActivateWhileTappedAndSummoningSick() {
        Permanent skulker = harness.addToBattlefieldAndReturn(player1, new AshioksSkulker());
        skulker.setSummoningSick(true);
        skulker.tap();
        addActivationMana();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasCantBeBlocked(gd, skulker)).isTrue();
        assertThat(skulker.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Only the activating Skulker becomes unable to be blocked")
    void onlyTheSourceCannotBeBlocked() {
        Permanent source = addCreatureReady(player1, new AshioksSkulker());
        Permanent other = addCreatureReady(player1, new AshioksSkulker());
        Permanent blocker = addCreatureReady(player2, new AshioksSkulker());
        addActivationMana();

        assertThat(bls.canBlockAttacker(gd, blocker, source,
                gd.playerBattlefields.get(player2.getId()))).isTrue();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(bls.canBlockAttacker(gd, blocker, source,
                gd.playerBattlefields.get(player2.getId()))).isFalse();
        assertThat(bls.canBlockAttacker(gd, blocker, other,
                gd.playerBattlefields.get(player2.getId()))).isTrue();
        assertThat(gqs.hasCantBeBlocked(gd, blocker)).isFalse();
    }

    @Test
    @DisplayName("Activating the ability after Skulker is blocked does not undo the block")
    void activationDoesNotUndoAnExistingBlock() {
        Permanent skulker = addCreatureReady(player1, new AshioksSkulker());
        Permanent blocker = addCreatureReady(player2, new AshioksSkulker());
        harness.setLife(player2, 20);

        declareAttackersAndPrepareBlockers(List.of(0));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
            gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
            addActivationMana();
            harness.activateAbility(player1, 0, null, null);
            harness.passBothPriorities();
        });

        assertThat(gqs.hasCantBeBlocked(gd, skulker)).isTrue();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(skulker.getId());

        resolveCombat();

        harness.assertLife(player2, 20);
        assertThat(skulker.getMarkedDamage()).isEqualTo(3);
        assertThat(blocker.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("The ability cannot be activated without blue mana")
    void activationRequiresBlueMana() {
        Permanent skulker = addCreatureReady(player1, new AshioksSkulker());
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.hasCantBeBlocked(gd, skulker)).isFalse();
    }

    private void addActivationMana() {
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
