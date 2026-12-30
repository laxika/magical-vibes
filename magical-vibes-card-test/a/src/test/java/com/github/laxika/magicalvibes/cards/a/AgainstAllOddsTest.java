package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.Mobilization;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgainstAllOdds.class, GrizzlyBears.class, HolyDay.class, LlanowarElves.class,
        CrucibleOfWorlds.class, HillGiant.class, Mobilization.class})
class AgainstAllOddsTest extends BaseCardTest {

    @Test
    @DisplayName("Flicker mode exiles and returns an artifact or creature you control")
    void flickersControlledArtifactOrCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AgainstAllOdds()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        var bearsId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castSorcery(player1, 0, -1, List.of(bearsId));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(harness.getPermanentId(player1, "Grizzly Bears")).isNotEqualTo(bearsId);
    }

    @Test
    @DisplayName("Graveyard mode returns a qualifying artifact or creature")
    void returnsQualifyingCardFromGraveyard() {
        Card creature = new LlanowarElves();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new AgainstAllOdds()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveSorcery(player1, 0, -2, creature.getId());

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(creature.getId()));
        harness.assertNotInGraveyard(player1, "Llanowar Elves");
    }

    @Test
    @DisplayName("Both modes resolve with their independent targets")
    void resolvesBothModes() {
        Card creature = new LlanowarElves();
        harness.setGraveyard(player1, List.of(creature));
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AgainstAllOdds()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        var bearsId = harness.getPermanentId(player1, "Grizzly Bears");
        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(-3).targetId(creature.getId())
                .targetIds(List.of(bearsId)).build());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(creature.getId()));
        assertThat(harness.getPermanentId(player1, "Grizzly Bears")).isNotEqualTo(bearsId);
    }

    @Test
    @DisplayName("Targets must match the selected mode")
    void rejectsIllegalTargets() {
        Card instant = new HolyDay();
        harness.setGraveyard(player1, List.of(instant));
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AgainstAllOdds()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(-2).targetId(instant.getId()).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(-1)
                .targetIds(List.of(harness.getPermanentId(player2, "Grizzly Bears"))).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Flicker mode can target a noncreature artifact you control")
    void flickersNoncreatureArtifact() {
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        prepareSpell();
        var artifactId = harness.getPermanentId(player1, "Crucible of Worlds");

        harness.castSorcery(player1, 0, -1, List.of(artifactId));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Crucible of Worlds");
        assertThat(harness.getPermanentId(player1, "Crucible of Worlds")).isNotEqualTo(artifactId);
    }

    @Test
    @DisplayName("Graveyard mode returns a noncreature artifact card with mana value 3")
    void returnsNoncreatureArtifactWithManaValueThree() {
        Card artifact = new CrucibleOfWorlds();
        harness.setGraveyard(player1, List.of(artifact));
        prepareSpell();

        harness.castAndResolveSorcery(player1, 0, -2, artifact.getId());

        harness.assertOnBattlefield(player1, "Crucible of Worlds");
        harness.assertNotInGraveyard(player1, "Crucible of Worlds");
    }

    @Test
    @DisplayName("Graveyard mode can't target a creature card with mana value 4")
    void rejectsCreatureWithManaValueFour() {
        Card creature = new HillGiant();
        harness.setGraveyard(player1, List.of(creature));
        prepareSpell();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, -2, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Graveyard mode can't target a card in an opponent's graveyard")
    void rejectsCardInOpponentsGraveyard() {
        Card creature = new LlanowarElves();
        harness.setGraveyard(player2, List.of(creature));
        prepareSpell();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, -2, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Flickering a creature owned by an opponent returns it under that opponent's control")
    void returnsStolenCreatureUnderOwnersControl() {
        var bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        setOwnerAndController(bears, player2, player1);
        prepareSpell();

        harness.castSorcery(player1, 0, -1, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("With both modes, still flickers when the graveyard target left before resolution")
    void stillFlickersWhenGraveyardTargetLeavesBeforeResolution() {
        Card creature = new LlanowarElves();
        harness.setGraveyard(player1, List.of(creature));
        harness.addToBattlefield(player1, new GrizzlyBears());
        prepareSpell();
        var bearsId = harness.getPermanentId(player1, "Grizzly Bears");

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(-3).targetId(creature.getId())
                .targetIds(List.of(bearsId)).build());
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Llanowar Elves");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(harness.getPermanentId(player1, "Grizzly Bears")).isNotEqualTo(bearsId);
    }

    @Test
    @DisplayName("With both modes, still returns the graveyard card when the flicker target left before resolution")
    void stillReturnsCardWhenFlickerTargetLeavesBeforeResolution() {
        Card creature = new LlanowarElves();
        harness.setGraveyard(player1, List.of(creature));
        var bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        prepareSpell();

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(-3).targetId(creature.getId())
                .targetIds(List.of(bears.getId())).build());
        gd.playerBattlefields.get(player1.getId()).remove(bears);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("With both modes, doesn't flicker a creature an opponent gained control of before resolution")
    void doesNotFlickerTargetThatChangedControllers() {
        Card creature = new LlanowarElves();
        harness.setGraveyard(player1, List.of(creature));
        var bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        prepareSpell();

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(-3).targetId(creature.getId())
                .targetIds(List.of(bears.getId())).build());
        setOwnerAndController(bears, player1, player2);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(harness.getPermanentId(player2, "Grizzly Bears")).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("Graveyard mode returns no other card when its target left the graveyard")
    void doesNotReturnAnotherCardWhenTargetLeftGraveyard() {
        Card target = new LlanowarElves();
        Card other = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target, other));
        prepareSpell();

        harness.castSorcery(player1, 0, -2, target.getId());
        harness.setGraveyard(player1, List.of(other));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Against All Odds");
    }

    @Test
    @DisplayName("Choosing both modes requires a target for each of them")
    void bothModesRequireBothTargets() {
        Card creature = new LlanowarElves();
        harness.setGraveyard(player1, List.of(creature));
        var bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        prepareSpell();

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0).xValue(-3)
                .targetId(creature.getId()).build()))
                .isInstanceOf(IllegalStateException.class);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(-3).targetIds(List.of(bears.getId())).build());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .containsExactly(creature.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A flickered token doesn't return")
    void exiledTokenDoesNotReturn() {
        harness.addToBattlefield(player1, new Mobilization());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        var soldierId = harness.getPermanentId(player1, "Soldier");
        prepareSpell();

        harness.castSorcery(player1, 0, -1, List.of(soldierId));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Soldier");
        harness.assertOnBattlefield(player1, "Mobilization");
    }

    private void prepareSpell() {
        harness.setHand(player1, List.of(new AgainstAllOdds()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
