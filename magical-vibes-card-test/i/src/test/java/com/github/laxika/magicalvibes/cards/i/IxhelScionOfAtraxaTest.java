package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({IxhelScionOfAtraxa.class, GrizzlyBears.class})
class IxhelScionOfAtraxaTest extends BaseCardTest {

    @Test
    @DisplayName("Does not exile an opponent's card while they have fewer than three poison counters")
    void requiresThreePoisonCounters() {
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player2, List.of(topCard));
        gd.playerPoisonCounters.put(player2.getId(), 2);
        harness.addToBattlefield(player1, new IxhelScionOfAtraxa());

        resolveEndStepTrigger();

        assertThat(gd.findExiledCard(topCard.getId())).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(topCard);
    }

    @Test
    @DisplayName("Exiles an eligible opponent's top card with persistent any-color play permission")
    void exilesTopCardForCorruptedOpponent() {
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player2, List.of(topCard));
        gd.playerPoisonCounters.put(player2.getId(), 3);
        harness.addToBattlefield(player1, new IxhelScionOfAtraxa());

        resolveEndStepTrigger();

        ExiledCardEntry exiled = gd.findExiledCard(topCard.getId());
        assertThat(exiled).isNotNull();
        assertThat(exiled.ownerId()).isEqualTo(player2.getId());
        assertThat(ExilePlayPermissions.holder(gd, topCard.getId())).isEqualTo(player1.getId());
        assertThat(ExilePlayPermissions.cardsWithDuration(gd, Duration.UNTIL_END_OF_TURN)).doesNotContain(topCard.getId());
        assertThat(ExilePlayPermissions.anyManaTypeCardIds(gd)).contains(topCard.getId());
    }

    @Test
    @DisplayName("The eligible opponent exiles the card face down and Ixhel's controller may look at it")
    void exilesTheCardFaceDownForItsController() {
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player2, List.of(topCard));
        gd.playerPoisonCounters.put(player2.getId(), 3);
        harness.addToBattlefield(player1, new IxhelScionOfAtraxa());

        resolveEndStepTrigger();

        ExiledCardEntry exiled = gd.findExiledCard(topCard.getId());
        assertThat(exiled.faceDown()).isTrue();
        assertThat(exiled.exilerId()).isEqualTo(player1.getId());
    }

    private void resolveEndStepTrigger() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.withAutoStop(TurnStep.END_STEP, () -> {
            gs.advanceStep(gd);
            harness.passBothPriorities();
        });
    }
}
