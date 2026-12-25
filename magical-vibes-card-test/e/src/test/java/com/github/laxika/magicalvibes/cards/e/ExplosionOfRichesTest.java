package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.p.PlatinumAngel;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ExplosionOfRiches.class, Forest.class, PlatinumAngel.class})
class ExplosionOfRichesTest extends BaseCardTest {

    @Test
    @DisplayName("Casts without a target, and you draw before the opponent is asked")
    void castsWithoutATarget() {
        Forest controllerDraw = new Forest();
        harness.setLibrary(player1, List.of(controllerDraw));
        harness.setLibrary(player2, List.of(new Forest()));

        cast();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(controllerDraw);
        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Each card drawn, yours and an opponent's, makes its own 5-damage ability at an opponent")
    void opponentAcceptingDrawsAndCausesOneDamageTriggerPerDraw() {
        Forest controllerDraw = new Forest();
        Forest opponentDraw = new Forest();
        harness.setLibrary(player1, List.of(controllerDraw));
        harness.setLibrary(player2, List.of(opponentDraw));

        cast();
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(controllerDraw);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(opponentDraw);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 10);
    }

    @Test
    @DisplayName("An opponent who declines draws nothing, and only your draw makes an ability")
    void opponentDecliningStillLeavesMandatoryDrawAndDamage() {
        Forest controllerDraw = new Forest();
        harness.setLibrary(player1, List.of(controllerDraw));
        harness.setLibrary(player2, List.of(new Forest()));

        cast();
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(controllerDraw);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("A draw from an empty library draws no card and makes no ability")
    void aDrawFromAnEmptyLibraryMakesNoAbility() {
        // Without it, the caster loses before the waiting ability is put on the stack (CR 704.3, 704.5b).
        harness.addToBattlefield(player1, new PlatinumAngel());
        harness.setLibrary(player1, List.of());
        harness.setLibrary(player2, List.of(new Forest()));

        cast();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(player2.getId());
    }

    private void cast() {
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new ExplosionOfRiches()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
    }
}
