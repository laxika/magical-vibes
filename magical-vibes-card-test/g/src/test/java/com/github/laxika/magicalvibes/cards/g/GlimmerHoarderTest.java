package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.a.AngelOfSuffering;
import com.github.laxika.magicalvibes.cards.a.AphemiaTheCacophony;
import com.github.laxika.magicalvibes.cards.b.BalemurkLeech;
import com.github.laxika.magicalvibes.cards.c.ChitinousCrawler;
import com.github.laxika.magicalvibes.cards.d.DefilerOfFlesh;
import com.github.laxika.magicalvibes.cards.m.MindwrackHarpy;
import com.github.laxika.magicalvibes.cards.p.PuppetRaiser;
import com.github.laxika.magicalvibes.cards.s.StarvingRevenant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GlimmerHoarder.class, AngelOfSuffering.class, AphemiaTheCacophony.class,
        BalemurkLeech.class, ChitinousCrawler.class, DefilerOfFlesh.class, GravebreakerLamia.class,
        MindwrackHarpy.class, PuppetRaiser.class, StarvingRevenant.class})
class GlimmerHoarderTest extends BaseCardTest {

    @Test
    void tappedSurvivorLosesLifeAndDraftsAnEnchantmentCard() {
        Permanent hoarder = harness.addToBattlefieldAndReturn(player1, new GlimmerHoarder());
        hoarder.tap();

        advanceToPostcombatMain(player1);
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.CardPick.class);
        PendingInteraction.CardPick choice =
                (PendingInteraction.CardPick) gd.interaction.activeInteraction();
        assertThat(choice.cards()).hasSize(3);

        Card selected = choice.cards().getFirst();
        assertHiddenFrom(player2, choice.cards().toArray(Card[]::new));
        assertThat(connectionOf(player1).getSentMessages()).anyMatch(message -> message.contains(selected.getName()));
        harness.handleMultipleCardsChosen(player1, java.util.List.of(selected.getId()));

        Card drafted = gd.playerHands.get(player1.getId()).stream()
                .filter(card -> card.getId().equals(selected.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(drafted.getAdditionalTypes()).contains(CardType.ENCHANTMENT);
        assertHiddenFrom(player2, selected);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void untappedSurvivorDoesNotTrigger() {
        harness.addToBattlefieldAndReturn(player1, new GlimmerHoarder());

        advanceToPostcombatMain(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void untappingBeforeResolutionPreventsLifeLossAndDraft() {
        int originalHandSize = gd.playerHands.get(player1.getId()).size();
        Permanent hoarder = harness.addToBattlefieldAndReturn(player1, new GlimmerHoarder());
        hoarder.tap();
        advanceToPostcombatMain(player1);
        assertThat(gd.stack).hasSize(1);

        hoarder.untap();
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(originalHandSize);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void tappedSurvivorDoesNotTriggerDuringOpponentsTurn() {
        Permanent hoarder = harness.addToBattlefieldAndReturn(player1, new GlimmerHoarder());
        hoarder.tap();

        advanceToPostcombatMain(player2);

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void tappingAfterMainPhaseBeginsDoesNotCreateATrigger() {
        Permanent hoarder = harness.addToBattlefieldAndReturn(player1, new GlimmerHoarder());

        advanceToPostcombatMain(player1);
        hoarder.tap();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private void advanceToPostcombatMain(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.END_OF_COMBAT);
        harness.passUntil(activePlayer, TurnStep.POSTCOMBAT_MAIN);
    }

    @Test
    @DisplayName("The log doesn't name the drafted card that becomes an enchantment")
    void logNamesNoDraftedCard() {
        Permanent hoarder = harness.addToBattlefieldAndReturn(player1, new GlimmerHoarder());
        hoarder.tap();

        advanceToPostcombatMain(player1);
        harness.passBothPriorities();
        Card selected = ((PendingInteraction.CardPick) gd.interaction.activeInteraction())
                .cards().getFirst();
        harness.handleMultipleCardsChosen(player1, java.util.List.of(selected.getId()));

        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains(selected.getName()));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(player1.getUsername()
                + " drafts a card from a spellbook into their hand. It perpetually becomes an enchantment."));
    }
}
