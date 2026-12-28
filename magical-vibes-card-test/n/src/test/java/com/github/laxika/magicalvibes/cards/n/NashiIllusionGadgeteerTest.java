package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({NashiIllusionGadgeteer.class, GrizzlyBears.class, Forest.class, ThayanEvokers.class})
class NashiIllusionGadgeteerTest extends BaseCardTest {

    @Test
    @DisplayName("Conjures a duplicate of the chosen nonland card into hand, leaving the original in the graveyard")
    void conjuresADuplicateOfTheChosenNonland() {
        Card creature = new GrizzlyBears();
        Card land = new Forest();
        harness.setGraveyard(player1, List.of(creature, land));

        castNashi();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards())
                .extracting(Card::getId).containsExactlyInAnyOrder(creature.getId(), land.getId());
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        Card duplicate = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(duplicate.getName()).isEqualTo("Grizzly Bears");
        assertThat(duplicate.isConjured()).isTrue();
        assertThat(duplicate.getId()).isNotEqualTo(creature.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(creature, land);
    }

    @Test
    @DisplayName("A nonland duplicate perpetually gains flash and can be cast at instant speed")
    void nonlandDuplicatePerpetuallyGainsFlash() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature, new Forest()));
        castNashi();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        Card duplicate = gd.playerHands.get(player1.getId()).getFirst();

        assertThat(gd.perpetualCardKeywords.getOrDefault(duplicate.getId(), Set.of())).contains(Keyword.FLASH);
        assertThat(gd.perpetualCardKeywords.getOrDefault(creature.getId(), Set.of())).doesNotContain(Keyword.FLASH);

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("A land duplicate doesn't gain flash, and a lone graveyard card is chosen without a prompt")
    void landDuplicateDoesNotGainFlash() {
        Card land = new Forest();
        harness.setGraveyard(player1, List.of(land));

        castNashi();

        assertThat(gd.interaction.activeInteraction()).isNull();
        Card duplicate = gd.playerHands.get(player1.getId()).getFirst();
        assertThat(duplicate.getName()).isEqualTo("Forest");
        assertThat(duplicate.isConjured()).isTrue();
        assertThat(gd.perpetualCardKeywords.getOrDefault(duplicate.getId(), Set.of())).doesNotContain(Keyword.FLASH);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("Conjures nothing when the graveyard is empty")
    void conjuresNothingFromAnEmptyGraveyard() {
        harness.setGraveyard(player1, List.of());

        castNashi();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The log names neither the secretly chosen card nor its duplicate")
    void logNamesNoSecretlyChosenCard() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature, new Forest()));

        castNashi();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));

        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Grizzly Bears"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                player1.getUsername() + " secretly chooses a card."));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(
                player1.getUsername() + " conjures a card into their hand."));
    }

    @Test
    @DisplayName("The flash line is logged for a land duplicate too, so the log doesn't tell whether it is a land")
    void flashLineDoesNotTellWhetherTheDuplicateIsALand() {
        harness.setGraveyard(player1, List.of(new Forest()));

        castNashi();

        String flashLine = "Each affected card in " + player1.getUsername() + "'s hand perpetually gains flash.";
        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Forest"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals(flashLine));
    }

    @Test
    @DisplayName("Conjuring the duplicate triggers conjure abilities")
    void conjuringTheDuplicateTriggersConjureAbilities() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature, new Forest()));

        castNashi();
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        resolveAllTriggers();

        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private void castNashi() {
        harness.setHand(player1, List.of(new NashiIllusionGadgeteer()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    @Test
    @CardUsed({NashiIllusionGadgeteer.class, Unsummon.class})
    @DisplayName("Ward counters an opponent's spell that targets it when they can't pay {2}")
    void wardCountersAnOpponentsSpell() {
        Permanent warded = harness.addToBattlefieldAndReturn(player1, new NashiIllusionGadgeteer());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castInstant(player2, 0, warded.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(warded);
        harness.assertInGraveyard(player2, "Unsummon");
    }
}
