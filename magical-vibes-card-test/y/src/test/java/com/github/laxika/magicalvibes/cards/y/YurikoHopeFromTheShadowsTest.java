package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({YurikoHopeFromTheShadows.class, GrizzlyBears.class})
class YurikoHopeFromTheShadowsTest extends BaseCardTest {

    private static final String SHRINK_MODE = "Target creature gets -X/-0";
    private static final String SURVEIL_MODE = "Surveil 2";

    @Test
    @DisplayName("Shrink mode gives target creature -X/-0 where X is cards in your graveyard, until end of turn")
    void shrinkModeUsesYourGraveyardSize() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castYuriko(SHRINK_MODE);
        harness.handlePermanentChosen(player1, bear.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(0);
        assertThat(gqs.getEffectiveToughness(gd, bear)).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, bear)).isEqualTo(2);
    }

    @Test
    @DisplayName("Surveil mode looks at the top two cards and can put them into the graveyard")
    void surveilMode() {
        Card top = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        harness.setLibrary(player1, List.of(top, second, third));

        castYuriko(SURVEIL_MODE);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(1), List.of(0)));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(second, third);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(top);
    }

    private void castYuriko(String mode) {
        harness.setHand(player1, List.of(new YurikoHopeFromTheShadows()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, mode);
    }
}
