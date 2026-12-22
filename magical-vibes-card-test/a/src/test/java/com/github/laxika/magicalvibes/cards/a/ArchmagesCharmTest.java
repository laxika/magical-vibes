package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.PonderingMage;
import com.github.laxika.magicalvibes.cards.s.ShiftingCeratops;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SplicersSkill;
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

@CardUsed({ArchmagesCharm.class, ArcumsAstrolabe.class, GrizzlyBears.class, HillGiant.class, Island.class,
        LlanowarElves.class, PonderingMage.class, ShiftingCeratops.class, Shock.class, SplicersSkill.class})
class ArchmagesCharmTest extends BaseCardTest {

    @Test
    @DisplayName("Counter mode counters a target spell")
    void countersTargetSpell() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new ArchmagesCharm()));
        addBlueMana(player2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, 0, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Draw mode makes the target player draw two cards")
    void targetPlayerDrawsTwoCards() {
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new HillGiant()));
        addBlueMana(player1);

        harness.castInstant(player1, 0, 1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Control mode permanently gains control of an eligible permanent")
    void gainsControlOfLowManaValueNonlandPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana(player1);

        harness.castInstant(player1, 0, 2, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.findPermanentController(gd, target.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Control mode rejects a permanent with mana value greater than one")
    void controlModeRejectsHighManaValuePermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana(player1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 2, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Control mode rejects a land")
    void controlModeRejectsLand() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana(player1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 2, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Draw mode can target the caster")
    void drawModeCanTargetItsController() {
        Island first = new Island();
        Island second = new Island();
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        harness.setLibrary(player1, List.of(first, second));
        addBlueMana(player1);

        harness.castInstant(player1, 0, 1, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(first, second);
        harness.assertInGraveyard(player1, "Archmage's Charm");
    }

    @Test
    @DisplayName("Control mode can target the caster's own permanent and doesn't untap it")
    void controlModeCanTargetOwnPermanentWithoutUntappingIt() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        target.tap();
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana(player1);

        harness.castInstant(player1, 0, 2, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.findPermanentController(gd, target.getId())).isEqualTo(player1.getId());
        assertThat(target.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Control mode can take a noncreature artifact without triggering its enters ability")
    void controlModeCanGainControlOfNoncreatureArtifactWithoutTriggeringEntryAbility() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ArcumsAstrolabe());
        target.tap();
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        harness.setLibrary(player1, List.of(new Island()));
        addBlueMana(player1);

        harness.castInstant(player1, 0, 2, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.findPermanentController(gd, target.getId())).isEqualTo(player1.getId());
        assertThat(target.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Control mode does nothing when its target dies in response")
    void controlModeDoesNothingWhenTargetDiesInResponse() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        harness.setHand(player2, List.of(new Shock()));
        addBlueMana(player1);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player1, 0, 2, target.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, target.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Llanowar Elves");
        harness.assertNotOnBattlefield(player1, "Llanowar Elves");
        harness.assertInGraveyard(player1, "Archmage's Charm");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Control mode can take a creature token, whose mana value is 0")
    void controlModeCanTakeToken() {
        harness.setHand(player1, List.of(new SplicersSkill()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.setHand(player2, List.of(new ArchmagesCharm()));
        addBlueMana(player2);

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        Permanent token = gd.playerBattlefields.get(player1.getId()).getFirst();

        harness.passPriority(player1);
        harness.castInstant(player2, 0, 2, token.getId());
        harness.passBothPriorities();

        assertThat(gqs.findPermanentController(gd, token.getId())).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Control gained by the control mode lasts past the end of the turn")
    void controlLastsPastEndOfTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana(player1);

        harness.castInstant(player1, 0, 2, target.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gqs.findPermanentController(gd, target.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Counter mode can target a spell that can't be countered, which then still resolves")
    void counterModeDoesNotCounterUncounterableSpell() {
        ShiftingCeratops ceratops = new ShiftingCeratops();
        harness.setHand(player1, List.of(ceratops));
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.setHand(player2, List.of(new ArchmagesCharm()));
        addBlueMana(player2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, 0, ceratops.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Archmage's Charm");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Shifting Ceratops");
    }

    @Test
    @DisplayName("Counter mode cannot target a triggered ability")
    void counterModeCannotTargetTriggeredAbility() {
        harness.setHand(player1, List.of(new PonderingMage()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.setHand(player2, List.of(new ArchmagesCharm()));
        addBlueMana(player2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        UUID abilityId = gd.stack.getFirst().getTargetableId();
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, 0, abilityId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("spell");
        assertThat(gd.stack).hasSize(1);
    }

    private void addBlueMana(com.github.laxika.magicalvibes.model.Player player) {
        harness.addMana(player, ManaColor.BLUE, 3);
    }
}

@CardUsed({ArchmagesCharm.class, Shock.class, Island.class, Ornithopter.class, GrizzlyBears.class})
class Mh1ArchmagesCharmTest extends BaseCardTest {

    @Test
    @DisplayName("Counter mode counters an instant before it deals damage")
    void countersTargetSpell() {
        harness.forceActivePlayer(player2);
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana();

        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);
        harness.castInstant(player1, 0, 0, shock.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Shock");
        harness.assertLife(player1, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Draw mode gives the targeted opponent the top two cards of their library")
    void targetPlayerDrawsTwoCards() {
        Island first = new Island();
        Island second = new Island();
        harness.setLibrary(player2, List.of(first, second));
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana();

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.castInstant(player1, 0, 1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 2)
                .contains(first, second);
    }

    @Test
    @DisplayName("Control mode moves a permanent with mana value 0 to the caster's battlefield")
    void gainsPermanentControlOfLowManaValueNonland() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana();

        harness.castInstant(player1, 0, 2, target.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Ornithopter");
        harness.assertNotOnBattlefield(player2, "Ornithopter");
    }

    @Test
    @DisplayName("Control mode cannot target a land or a permanent with mana value 2")
    void cannotGainControlOfLandOrHigherManaValuePermanent() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 2, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("nonland");

        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        assertThatThrownBy(() -> harness.castInstant(player1, 0, 2, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("mana value");
    }

    @Test
    @DisplayName("Draw mode cannot target a permanent")
    void drawModeCannotTargetAPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        harness.setHand(player1, List.of(new ArchmagesCharm()));
        addBlueMana();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 1, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void addBlueMana() {
        harness.addMana(player1, ManaColor.BLUE, 3);
    }
}
