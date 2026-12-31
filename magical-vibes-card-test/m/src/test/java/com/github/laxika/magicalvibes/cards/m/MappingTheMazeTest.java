package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.l.LightningHelix;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MappingTheMaze.class, Opt.class, LightningHelix.class})
class MappingTheMazeTest extends BaseCardTest {

    @Test
    @DisplayName("Incorporates a hand card and returns a multicolored spell from the graveyard")
    void incorporatesCardFromHandAndReturnsMulticoloredSpell() {
        MappingTheMaze mapping = new MappingTheMaze();
        Opt chosen = new Opt();
        LightningHelix returned = new LightningHelix();
        harness.setHand(player1, List.of(mapping, chosen));
        harness.setGraveyard(player1, List.of(returned));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice.validCardIds()).containsExactly(chosen.getId(), returned.getId());
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));

        assertThat(gd.perpetual(chosen.getId()).manaCostIncrease()).isNotNull();
        assertThat(PermanentGrants.perpetualTriggerEffects(gd, chosen.getId(), Triggers.youCastThisSpell(), Zone.STACK)).isNotEmpty();
        harness.assertInHand(player1, "Lightning Helix");
        harness.assertNotInGraveyard(player1, "Lightning Helix");
    }

    @Test
    @DisplayName("Can incorporate a card in the graveyard")
    void incorporatesCardFromGraveyard() {
        MappingTheMaze mapping = new MappingTheMaze();
        Opt chosen = new Opt();
        harness.setHand(player1, List.of(mapping));
        harness.setGraveyard(player1, List.of(chosen));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));

        assertThat(gd.perpetual(chosen.getId()).manaCostIncrease()).isNotNull();
        harness.assertInGraveyard(player1, "Opt");
    }

    @Test
    @DisplayName("The incorporated mana counts toward the spell's mana value")
    void incorporatedManaCountsTowardManaValue() {
        MappingTheMaze mapping = new MappingTheMaze();
        Opt chosen = new Opt();
        harness.setHand(player1, List.of(mapping, chosen));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(chosen.getId()));

        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castInstant(player1, 0);

        assertThat(gd.spellManaValueOf(gd.stack.getLast())).isEqualTo(2);
    }
}
