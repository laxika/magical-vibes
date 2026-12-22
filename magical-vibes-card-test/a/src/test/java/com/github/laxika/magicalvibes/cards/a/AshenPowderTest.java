package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.g.GatherSpecimens;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VenerableMonk;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AshenPowder.class, Clone.class, GatherSpecimens.class, GrafdiggersCage.class, GrizzlyBears.class,
        Pacifism.class, Shock.class, VenerableMonk.class})
class AshenPowderTest extends BaseCardTest {

    @Test
    @DisplayName("Casting targets a creature card in an opponent's graveyard")
    void castingPutsOnStack() {
        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorcery(player1, 0, target.getId());

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getTargetId()).isEqualTo(target.getId());
        assertThat(entry.getTargetZone()).isEqualTo(Zone.GRAVEYARD);
    }

    @Test
    @DisplayName("Resolving puts the creature onto the battlefield untapped under caster's control")
    void resolvesUnderCasterControl() {
        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, 0, target.getId());

        Permanent creature = findPermanent(player1, "Grizzly Bears");
        assertThat(creature.isTapped()).isFalse();
        assertThat(creature.isSummoningSick()).isTrue();
        // Removed from the opponent's graveyard
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        // Tracked as stolen so it returns to its owner on leaving the battlefield
        assertThat(gd.stolenCreatures).containsKey(creature.getId());
    }

    @Test
    @DisplayName("Stolen creature goes to its owner's graveyard when it dies")
    void diesToOwnerGraveyard() {
        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, 0, target.getId());

        Permanent creature = findPermanent(player1, "Grizzly Bears");
        UUID creatureId = creature.getId();

        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        // Player2 shocks their own former creature (2 damage kills 2-toughness Grizzly Bears)
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, creatureId);

        // Owner (player2) receives the dead creature, not the controller (player1)
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Cannot target a creature card in your own graveyard")
    void cannotTargetOwnGraveyard() {
        Card target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("opponent's graveyard");
    }

    @Test
    @DisplayName("Cannot target a non-creature card in an opponent's graveyard")
    void cannotTargetNonCreature() {
        Card enchantment = new Pacifism();
        harness.setGraveyard(player2, List.of(enchantment));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, enchantment.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature card");
    }

    @Test
    @DisplayName("Fizzles if the target leaves the graveyard before resolution")
    void fizzlesIfTargetLeavesGraveyard() {
        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorcery(player1, 0, target.getId());
        harness.setGraveyard(player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @DisplayName("Returned creature's enters ability belongs to the caster, not its owner")
    void returnedCreatureTriggersForCaster() {
        Card target = new VenerableMonk();
        Card otherCreature = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target, otherCreature));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.setLife(player1, 11);
        harness.setLife(player2, 13);
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castSorcery(player1, 0, target.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Venerable Monk");
        harness.assertNotOnBattlefield(player2, "Venerable Monk");
        harness.assertNotInGraveyard(player2, "Venerable Monk");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertLife(player1, 13);
        harness.assertLife(player2, 13);
        harness.assertInGraveyard(player1, "Ashen Powder");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The caster chooses what a returned Clone copies and gets the copied enters ability")
    void casterChoosesWhatReturnedCloneCopies() {
        Permanent monk = harness.addToBattlefieldAndReturn(player2, new VenerableMonk());
        Card clone = new Clone();
        harness.setGraveyard(player2, List.of(clone));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.setLife(player1, 11);
        harness.setLife(player2, 13);
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, 0, clone.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, monk.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Venerable Monk");
        harness.assertNotInGraveyard(player2, "Clone");
        harness.assertLife(player1, 13);
        harness.assertLife(player2, 13);
    }

    @Test
    @DisplayName("The creature card stays in its graveyard while Grafdigger's Cage is on the battlefield")
    void creatureStaysInGraveyardUnderGrafdiggersCage() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, 0, target.getId());

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Ashen Powder");
    }

    @Test
    @DisplayName("The creature stays under the control of an opponent whose Gather Specimens takes it as it enters")
    void gatherSpecimensControllerKeepsTheCreature() {
        harness.setHand(player2, List.of(new GatherSpecimens()));
        harness.addMana(player2, ManaColor.BLUE, 6);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0);

        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.setHand(player1, List.of(new AshenPowder()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castAndResolveSorcery(player1, 0, 0, target.getId());
        harness.runStateBasedActions();

        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }
}
