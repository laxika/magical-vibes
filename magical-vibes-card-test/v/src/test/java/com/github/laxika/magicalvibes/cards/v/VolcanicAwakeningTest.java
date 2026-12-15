package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.b.BenalishCavalry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({VolcanicAwakening.class, Forest.class, BenalishCavalry.class})
class VolcanicAwakeningTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys target land")
    void destroysTargetLand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());

        castVolcanicAwakening(forest.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a creature")
    void cannotTargetCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());

        harness.setHand(player1, List.of(new VolcanicAwakening()));
        addManaForVolcanicAwakening();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("land");
    }

    @Test
    @DisplayName("Storm creates one copy for each spell cast before Volcanic Awakening")
    void stormCreatesCopiesForEachPriorSpell() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        castEarlierThisTurn(gd, player1.getId(), new BenalishCavalry());
        castEarlierThisTurn(gd, player2.getId(), new BenalishCavalry());

        castVolcanicAwakening(forest.getId());
        harness.passBothPriorities();

        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(2);
    }

    @Test
    @DisplayName("Storm copy may be retargeted to destroy another land")
    void stormCopyMayBeRetargetedToAnotherLand() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent newTarget = harness.addToBattlefieldAndReturn(player2, new Forest());
        castEarlierThisTurn(gd, player1.getId(), new BenalishCavalry());

        castVolcanicAwakening(originalTarget.getId());
        harness.passBothPriorities();

        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(1);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, newTarget.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Can destroy a land controlled by its caster")
    void destroysCastersLand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        castVolcanicAwakening(forest.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Storm creates no copies when no earlier spells were cast")
    void noPriorSpellsCreatesNoCopies() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());

        castVolcanicAwakening(forest.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.stream().filter(StackEntry::isCopy)).isEmpty();
        resolveAllTriggers();
        harness.assertInGraveyard(player2, "Forest");
    }

    @Test
    @DisplayName("Declining new targets keeps the copy's original land target")
    void stormCopyKeepsOriginalTargetWhenDeclined() {
        Permanent originalTarget = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent otherLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        castEarlierThisTurn(gd, player1.getId(), new BenalishCavalry());

        castVolcanicAwakening(originalTarget.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(otherLand);
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .containsExactly(originalTarget.getCard());
        harness.assertInGraveyard(player1, "Volcanic Awakening");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Spells cast after Volcanic Awakening do not increase its storm count")
    void laterSpellsDoNotIncreaseStormCount() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        castEarlierThisTurn(gd, player2.getId(), new BenalishCavalry());

        castVolcanicAwakening(forest.getId());
        castEarlierThisTurn(gd, player2.getId(), new BenalishCavalry());
        harness.passBothPriorities();

        // The copies wait off the stack until their targets are decided (CR 707.10c).
        assertThat(gd.stagedCopies).hasSize(1);
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();
        harness.assertInGraveyard(player2, "Forest");
    }

    private void castVolcanicAwakening(UUID targetId) {
        harness.setHand(player1, List.of(new VolcanicAwakening()));
        addManaForVolcanicAwakening();
        harness.castSorcery(player1, 0, targetId);
    }

    private void addManaForVolcanicAwakening() {
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
