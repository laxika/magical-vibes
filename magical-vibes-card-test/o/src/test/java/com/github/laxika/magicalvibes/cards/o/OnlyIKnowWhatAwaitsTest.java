package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.cards.d.DarksteelIngot;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({OnlyIKnowWhatAwaits.class, DarksteelIngot.class, Forest.class, GrizzlyBears.class})
class OnlyIKnowWhatAwaitsTest extends BaseCardTest {

    @Test
    @DisplayName("One card is chosen for each card type among permanents opponents control, and they enter together")
    void putsOnePermanentOfEachTypeOpponentsControl() {
        harness.addToBattlefield(player2, new DarksteelIngot());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new Forest());
        Card land = new Forest();
        Card creature = new GrizzlyBears();
        Card artifact = new DarksteelIngot();
        harness.setHand(player1, List.of(land, creature, artifact));

        resolveScheme();

        assertThat(harness.offeredHandCardIds()).containsExactly(artifact.getId());
        harness.handleHandCardChosen(player1, artifact);
        assertThat(harness.offeredHandCardIds()).containsExactly(creature.getId());
        harness.handleHandCardChosen(player1, creature);
        harness.assertNotOnBattlefield(player1, "Darksteel Ingot");
        assertThat(harness.offeredHandCardIds()).containsExactly(land.getId());
        harness.handleHandCardChosen(player1, land);

        harness.assertOnBattlefield(player1, "Forest");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Darksteel Ingot");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Card types only among your own permanents offer nothing")
    void onlyOpponentsPermanentTypesMatter() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        resolveScheme();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Each card type's choice may be declined by itself")
    void eachPermanentTypeChoiceMayBeDeclined() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card land = new Forest();
        harness.setHand(player1, List.of(land, new GrizzlyBears()));

        resolveScheme();
        harness.handleCardChosen(player1, -1);
        harness.handleHandCardChosen(player1, land);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Forest");
    }

    private void resolveScheme() {
        Card scheme = new OnlyIKnowWhatAwaits();
        gd.stack.add(TestStackDoor.triggered(scheme,
                player1.getId(),
                scheme.getName(),
                scheme.getCastingCostsAndSpellEffects()));
        harness.passBothPriorities();
    }
}
