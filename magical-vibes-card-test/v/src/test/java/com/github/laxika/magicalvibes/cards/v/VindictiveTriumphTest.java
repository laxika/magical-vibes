package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.TestamentBearer;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VindictiveTriumph.class, Forest.class, GrizzlyBears.class, TestamentBearer.class})
class VindictiveTriumphTest extends BaseCardTest {

    @Test
    @DisplayName("Returns a mana value 3 or less creature tapped under your control")
    void returnsLowManaValueCreatureTappedUnderYourControl() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castOn(harness.getPermanentId(player2, "Grizzly Bears"));

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        Permanent stolen = findPermanent(player1, "Grizzly Bears");
        assertThat(stolen.isTapped()).isTrue();
        assertThat(gd.exiledCards).noneMatch(entry -> entry.card().getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Exiles the returned creature at the beginning of the next end step")
    void exilesReturnedCreatureAtNextEndStep() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castOn(harness.getPermanentId(player2, "Grizzly Bears"));

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card().getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("A creature with mana value greater than 3 stays exiled")
    void highManaValueCreatureStaysExiled() {
        harness.addToBattlefield(player2, new TestamentBearer());
        castOn(harness.getPermanentId(player2, "Testament Bearer"));

        harness.assertNotOnBattlefield(player1, "Testament Bearer");
        harness.assertNotOnBattlefield(player2, "Testament Bearer");
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card().getName().equals("Testament Bearer"));
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new VindictiveTriumph()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, harness.getPermanentId(player2, "Forest")))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castOn(UUID targetId) {
        harness.setHand(player1, List.of(new VindictiveTriumph()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();
    }
}
