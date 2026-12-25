package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FlickeringHound.class, GrizzlyBears.class, Shock.class})
class FlickeringHoundTest extends BaseCardTest {

    @Test
    @DisplayName("Casting a creature spell flickers another target creature you control")
    void creatureSpellFlickersTarget() {
        harness.addToBattlefield(player1, new FlickeringHound());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castCreatureSpell();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().getName().equals("Grizzly Bears"))
                .hasSize(1)
                .allSatisfy(p -> assertThat(p.getId()).isNotEqualTo(target.getId()));
        assertThat(gd.stack).singleElement()
                .extracting(entry -> entry.getEntryType())
                .isEqualTo(StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("The trigger can resolve without a target")
    void canChooseNoTarget() {
        harness.addToBattlefield(player1, new FlickeringHound());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castCreatureSpell();

        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(harness.getPermanentId(player1, "Grizzly Bears")).isEqualTo(target.getId());
    }

    @Test
    @DisplayName("The Hound cannot target itself")
    void cannotTargetItself() {
        Permanent hound = harness.addToBattlefieldAndReturn(player1, new FlickeringHound());
        harness.addToBattlefield(player1, new GrizzlyBears());
        castCreatureSpell();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(hound.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The trigger cannot target an opponent's creature")
    void cannotTargetOpponentCreature() {
        harness.addToBattlefield(player1, new FlickeringHound());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castCreatureSpell();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Casting a noncreature spell does not trigger the Hound")
    void noncreatureSpellDoesNotTrigger() {
        harness.addToBattlefield(player1, new FlickeringHound());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).singleElement()
                .extracting(entry -> entry.getEntryType())
                .isEqualTo(StackEntryType.INSTANT_SPELL);
    }

    private void castCreatureSpell() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
    }
}
