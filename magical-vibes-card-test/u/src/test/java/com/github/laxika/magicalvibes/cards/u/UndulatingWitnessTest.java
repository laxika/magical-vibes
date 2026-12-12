package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({UndulatingWitness.class, Forest.class, GrizzlyBears.class})
class UndulatingWitnessTest extends BaseCardTest {

    @Test
    @DisplayName("Activated ability gives +1/-1 until end of turn")
    void pumpWearsOffAtEndOfTurn() {
        Permanent witness = addCreatureReady(player1, new UndulatingWitness());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, witness)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, witness)).isEqualTo(4);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, witness)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, witness)).isEqualTo(5);
    }

    @Test
    @DisplayName("Basic landcycling discards it and puts a basic land from the library into hand")
    void basicLandcyclingFindsBasicLand() {
        harness.setHand(player1, List.of(new UndulatingWitness()));
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.assertInGraveyard(player1, "Undulating Witness");
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Forest");
        harness.handleCardChosen(player1, 0);

        harness.assertInHand(player1, "Forest");
    }
}
