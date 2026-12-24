package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HealingSalve;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RonaTolarianObliterator.class, RonaHeraldOfInvasion.class, Forest.class, HealingSalve.class,
        HillGiant.class, Shock.class})
class RonaTolarianObliteratorTest extends BaseCardTest {

    @Test
    @DisplayName("Two creatures dealing combat damage to it at once trigger it once each, though that damage kills it")
    void triggersForEachSourceThatDealsItCombatDamage() {
        Permanent rona = transformedRona();
        Permanent firstBlocker = addCreatureReady(player2, new HillGiant());
        Permanent secondBlocker = addCreatureReady(player2, new HillGiant());
        Forest first = new Forest();
        Forest second = new Forest();
        Forest third = new Forest();
        harness.setHand(player2, List.of(first, second, third));

        declareAttackersAndPrepareBlockers(player1, List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));
        resolveCombat(player1);
        harness.handleCombatDamageAssigned(player1, 0,
                Map.of(firstBlocker.getId(), 3, secondBlocker.getId(), 2));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(rona.getOriginalCard());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).filteredOn(permanent ->
                permanent.getCard() == first || permanent.getCard() == second || permanent.getCard() == third).hasSize(2);
    }

    @Test
    @DisplayName("The controller of the source exiles the card, not Rona's controller")
    void sourcesControllerExilesTheCard() {
        Permanent rona = transformedRona();
        Forest own = new Forest();
        Forest theirs = new Forest();
        harness.setHand(player1, List.of(own));
        harness.setHand(player2, List.of(new Shock(), theirs));
        harness.addMana(player2, ManaColor.RED, 1);
        prepareMainPhase(player2);

        harness.castAndResolveInstant(player2, 0, rona.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(own);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.findExiledCard(theirs.getId())).isNotNull();
    }

    @Test
    @DisplayName("Damage that is all prevented doesn't trigger it")
    void preventedDamageDoesNotTrigger() {
        Permanent rona = transformedRona();
        Forest theirs = new Forest();
        harness.setHand(player1, List.of(new HealingSalve()));
        harness.setHand(player2, List.of(new Shock(), theirs));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, 1, rona.getId());
        harness.passBothPriorities();
        prepareMainPhase(player2);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, rona.getId());

        assertThat(rona.getMarkedDamage()).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(theirs);
    }

    private Permanent transformedRona() {
        Permanent rona = addCreatureReady(player1, new RonaHeraldOfInvasion());
        prepareMainPhase(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        assertThat(rona.isTransformed()).isTrue();
        return rona;
    }

    private void prepareMainPhase(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
