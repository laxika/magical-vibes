package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MatterReshaper;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HurlThroughHell.class, DryadArbor.class, GrizzlyBears.class, Forest.class, MatterReshaper.class})
class HurlThroughHellTest extends BaseCardTest {

    @Test
    void exilesTargetCreatureAndLetsControllerCastItWithAnyColorManaUntilNextTurn() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        UUID bearsId = bears.getOriginalCard().getId();
        harness.setHand(player1, List.of(new HurlThroughHell()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.findExiledCard(bearsId)).isNotNull();
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(bearsId, player1.getId());
        assertThat(ExilePlayPermissions.durationPlayers(gd, Duration.UNTIL_END_OF_YOUR_NEXT_TURN)).containsEntry(bearsId, player1.getId());
        assertThat(ExilePlayPermissions.anyManaTypeCardIds(gd)).contains(bearsId);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castFromExile(player1, bearsId);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A land creature exiled this way can't be played, since only casting is allowed")
    void exiledLandCreatureGetsNoPermission() {
        Permanent arbor = harness.addToBattlefieldAndReturn(player2, new DryadArbor());
        UUID arborId = arbor.getOriginalCard().getId();
        harness.setHand(player1, List.of(new HurlThroughHell()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0, arbor.getId());

        assertThat(gd.findExiledCard(arborId)).isNotNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(arborId);
    }

    @Test
    void canTargetOnlyACreature() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new HurlThroughHell()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, forest.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    void permissionDoesNotAllowCreatureCastingDuringCombatOrByItsOwner() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        UUID bearsId = bears.getOriginalCard().getId();
        harness.setHand(player1, List.of(new HurlThroughHell()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, bears.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.addMana(player1, ManaColor.BLUE, 2);
        assertThatThrownBy(() -> harness.castFromExile(player1, bearsId))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(bearsId)).isNotNull();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player2, ManaColor.GREEN, 2);
        assertThatThrownBy(() -> harness.castFromExile(player2, bearsId))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(bearsId)).isNotNull();
    }

    @Test
    @DisplayName("Mana spent as though it were any color pays the colored symbols but not the {C} symbol")
    void anyColorManaDoesNotPayColorlessSymbol() {
        Permanent reshaper = harness.addToBattlefieldAndReturn(player2, new MatterReshaper());
        UUID reshaperId = reshaper.getOriginalCard().getId();
        harness.setHand(player1, List.of(new HurlThroughHell()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveInstant(player1, 0, reshaper.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.RED, 3);
        assertThatThrownBy(() -> harness.castFromExile(player1, reshaperId))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(reshaperId)).isNotNull();

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, reshaperId);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Matter Reshaper");
    }
}
