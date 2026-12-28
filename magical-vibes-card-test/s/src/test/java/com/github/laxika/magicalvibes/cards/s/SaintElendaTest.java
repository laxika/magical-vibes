package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.FaithsFetters;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.i.InspiringCleric;
import com.github.laxika.magicalvibes.cards.i.InvokeTheDivine;
import com.github.laxika.magicalvibes.cards.r.RitualOfRejuvenation;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SaintElenda.class, FaithsFetters.class, InvokeTheDivine.class,
        RitualOfRejuvenation.class, InspiringCleric.class, ThayanEvokers.class})
class SaintElendaTest extends BaseCardTest {

    @Test
    void entersAndOffersAFreeCastFromItsSpellbookToItsController() {
        harness.setHand(player1, java.util.List.of(new SaintElenda()));
        harness.addMana(player1, ManaColor.WHITE, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        PendingInteraction.CardPick choice =
                (PendingInteraction.CardPick) gd.interaction.activeInteraction();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.cards()).hasSize(4);

        Card selected = choice.cards().getFirst();
        harness.handleMultipleCardsChosen(player1, java.util.List.of(selected.getId()));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());

        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(card -> card.getId().equals(selected.getId()));
    }

    @Test
    void createsAnAvatarWhosePowerAndToughnessEqualLifeGained() {
        harness.addToBattlefield(player1, new SaintElenda());
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 4);

        advanceToEndStep(player1);
        harness.passBothPriorities();

        var avatars = findPermanents(player1, "Avatar");
        assertThat(avatars).hasSize(1);
        assertThat(avatars.getFirst().getCard().getPower()).isEqualTo(4);
        assertThat(avatars.getFirst().getCard().getToughness()).isEqualTo(4);
        assertThat(avatars.getFirst().getCard().isToken()).isTrue();
    }

    @Test
    void createsNoAvatarWithoutLifeGain() {
        harness.addToBattlefield(player1, new SaintElenda());

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Avatar")).isEmpty();
    }

    private void advanceToEndStep(com.github.laxika.magicalvibes.model.Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    @Test
    void conjuringTheChosenCardTriggersConjureAbilities() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        harness.setHand(player1, java.util.List.of(new SaintElenda()));
        harness.addMana(player1, ManaColor.WHITE, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        PendingInteraction.CardPick choice =
                (PendingInteraction.CardPick) gd.interaction.activeInteraction();
        harness.handleMultipleCardsChosen(player1, java.util.List.of(choice.cards().getFirst().getId()));
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The log doesn't name the card conjured by choice into hand")
    void logNamesNoConjuredCard() {
        harness.setHand(player1, java.util.List.of(new SaintElenda()));
        harness.addMana(player1, ManaColor.WHITE, 7);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        Card selected = ((PendingInteraction.CardPick) gd.interaction.activeInteraction())
                .cards().getFirst();
        harness.handleMultipleCardsChosen(player1, java.util.List.of(selected.getId()));
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains(selected.getName()));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                player1.getUsername() + " conjures a card from a spellbook into their hand."));
    }
}
