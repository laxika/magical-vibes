package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.o.OmenHawker;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.v.VexingShusher;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArtisticRefusal.class, Forest.class, GrizzlyBears.class, Island.class, OmenHawker.class, Shock.class,
        VexingShusher.class})
class ArtisticRefusalTest extends BaseCardTest {

    @Test
    @DisplayName("Counter mode counters the target spell")
    void counterModeCountersTargetSpell() {
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.setHand(player1, List.of(new ArtisticRefusal()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.forceActivePlayer(player2);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);
        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{0}, shock.getId(), List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("Draw mode draws two cards, then discards a card")
    void drawModeDrawsTwoThenRequiresDiscard() {
        GrizzlyBears discard = new GrizzlyBears();
        harness.setHand(player1, List.of(new ArtisticRefusal(), discard));
        harness.setLibrary(player1, List.of(new Island(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{1}, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.assertInHand(player1, "Island");
        harness.assertInHand(player1, "Forest");

        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Both modes counter the spell, draw two cards and discard a card")
    void bothModesCounterAndDrawThenDiscard() {
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.setHand(player1, List.of(new ArtisticRefusal(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new Island(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.forceActivePlayer(player2);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);
        harness.castModalInstantWithModes(player1, 0, 2, new int[]{0, 1}, shock.getId(), List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player2, "Shock");
        harness.assertInHand(player1, "Island");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Counter mode can't target a permanent")
    void counterModeRejectsNonSpellTarget() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ArtisticRefusal()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0}, bears.getId(), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Draw mode can discard one of the cards just drawn")
    void drawModeCanDiscardOneOfTheNewlyDrawnCards() {
        harness.setHand(player1, List.of(new ArtisticRefusal()));
        harness.setLibrary(player1, List.of(new Island(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{1}, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Island");
        harness.assertNotInHand(player1, "Island");
        harness.assertInHand(player1, "Forest");
        harness.assertInGraveyard(player1, "Artistic Refusal");
    }

    @Test
    @DisplayName("With both modes chosen, nothing happens if the target spell left the stack")
    void bothModesDoNotResolveWhenTheOnlyTargetLeavesTheStack() {
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock, new ArtisticRefusal()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.BLUE, 6);
        harness.setHand(player1, List.of(new ArtisticRefusal(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new Island(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.forceActivePlayer(player2);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);
        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{0, 1}, shock.getId(), List.of());
        harness.castModalInstantWithModes(player2, 0, 1, 2, new int[]{0}, shock.getId(), List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Shock");
        harness.assertInGraveyard(player1, "Artistic Refusal");
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInHand(player1, "Island");
        harness.assertNotInHand(player1, "Forest");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Summoning sick creatures can convoke for blue and generic mana")
    void convokePaysColoredAndGenericManaWithSummoningSickCreatures() {
        Permanent blueCreature = harness.addToBattlefieldAndReturn(player1, new OmenHawker());
        Permanent greenCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        blueCreature.setSummoningSick(true);
        greenCreature.setSummoningSick(true);
        harness.setHand(player1, List.of(new ArtisticRefusal()));
        harness.setLibrary(player1, List.of(new Island(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(ChooseOneEffect.encodeModeSelection(1, 2, new int[]{1}))
                .convokeCreatureIds(List.of(blueCreature.getId(), greenCreature.getId())).build());

        assertThat(blueCreature.isTapped()).isTrue();
        assertThat(greenCreature.isTapped()).isTrue();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        harness.handleCardChosen(player1, 0);
        harness.assertInGraveyard(player1, "Island");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Six creatures can pay the whole cost with both modes chosen")
    void convokePaysWholeCostWithBothModes() {
        List<UUID> creatureIds = Stream.of(new OmenHawker(), new OmenHawker(), new GrizzlyBears(),
                        new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears())
                .map(creature -> harness.addToBattlefieldAndReturn(player1, creature).getId())
                .toList();
        Shock shock = new Shock();
        harness.setHand(player2, List.of(shock));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new ArtisticRefusal()));
        harness.setLibrary(player1, List.of(new Island(), new Forest()));

        harness.forceActivePlayer(player2);
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);
        harness.ensurePriority(player1);
        gs.playCard(gd, player1, CastRequest.forCard(0)
                .xValue(ChooseOneEffect.encodeModeSelection(1, 2, new int[]{0, 1}))
                .targetId(shock.getId()).convokeCreatureIds(creatureIds).build());

        assertThat(gd.playerBattlefields.get(player1.getId())).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player2, "Shock");
        harness.assertLife(player1, 20);
        harness.assertInGraveyard(player1, "Island");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Nonblue creatures can't pay the blue mana in the cost")
    void convokeRejectsNonblueCreaturesForBlueMana() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ArtisticRefusal()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.ensurePriority(player1);
        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .xValue(ChooseOneEffect.encodeModeSelection(1, 2, new int[]{1}))
                .convokeCreatureIds(List.of(first.getId(), second.getId())).build()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Artistic Refusal");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Both modes still draw and discard when the target spell can't be countered")
    void bothModesDrawWhenTargetCantBeCountered() {
        VexingShusher shusher = new VexingShusher();
        harness.setHand(player2, List.of(shusher));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.setHand(player1, List.of(new ArtisticRefusal()));
        harness.setLibrary(player1, List.of(new Island(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        harness.forceActivePlayer(player2);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);
        harness.castModalInstantWithModes(player1, 0, 1, 2, new int[]{0, 1}, shusher.getId(), List.of());
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Island");
        harness.assertInHand(player1, "Forest");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Vexing Shusher");
    }

    @Test
    @DisplayName("Choosing both modes requires a target spell")
    void bothModesRequireSpellTarget() {
        harness.setHand(player1, List.of(new ArtisticRefusal()));
        harness.addMana(player1, ManaColor.BLUE, 6);

        assertThatThrownBy(() -> harness.castModalInstantWithModes(
                player1, 0, 1, 2, new int[]{0, 1}, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }
}
