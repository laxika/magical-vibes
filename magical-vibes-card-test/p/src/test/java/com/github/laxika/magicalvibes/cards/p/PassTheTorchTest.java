package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PassTheTorch.class, GrizzlyBears.class, Shock.class})
class PassTheTorchTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 2 damage and lets you choose a creature card in hand for the perpetual ability")
    void dealsDamageAndChoosesCreatureCard() {
        harness.setHand(player1, List.of(new PassTheTorch(), new GrizzlyBears(), new Shock()));
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        var offered = gd.playerHands.get(player1.getId()).get(0).getId();
        assertThat(choice.validCardIds()).containsExactly(offered);

        harness.handleMultipleCardsChosen(player1, List.of(offered));

        var selected = gd.playerHands.get(player1.getId()).get(0);
        assertThat(PermanentGrants.perpetualTriggerEffects(gd, selected.getId(), Triggers.dealsCombatDamageToPlayer(), Zone.BATTLEFIELD)).isNotEmpty();
        assertThat(PermanentGrants.perpetualTriggerEffects(gd, selected.getId(), Triggers.dealsCombatDamageToPlayer(), Zone.BATTLEFIELD))
                .anyMatch(CastCardEffect.class::isInstance);
    }

    @Test
    @DisplayName("The log doesn't name the card chosen from the hand")
    void logDoesNotNameTheChosenHandCard() {
        harness.setHand(player1, List.of(new PassTheTorch(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.handleMultipleCardsChosen(player1, List.of(gd.playerHands.get(player1.getId()).get(0).getId()));

        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Grizzly Bears"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().contains("perpetually gains"));
    }
}
