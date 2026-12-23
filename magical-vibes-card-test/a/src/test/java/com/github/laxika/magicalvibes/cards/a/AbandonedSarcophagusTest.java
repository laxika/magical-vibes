package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CountervailingWinds;
import com.github.laxika.magicalvibes.cards.d.DesertOfTheMindful;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HieroglyphicIllumination;
import com.github.laxika.magicalvibes.cards.i.InfernoJet;
import com.github.laxika.magicalvibes.cards.l.LurchingRotbeast;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.StripedRiverwinder;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbandonedSarcophagus.class, CountervailingWinds.class, DesertOfTheMindful.class, GrizzlyBears.class,
        HieroglyphicIllumination.class, InfernoJet.class, LurchingRotbeast.class, Millstone.class, Shock.class,
        StripedRiverwinder.class, TurnToFrog.class})
class AbandonedSarcophagusTest extends BaseCardTest {

    @Test
    @DisplayName("Cycling spells cast from hand are also exiled on resolution")
    void cyclingSpellFromHandIsExiled() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.setHand(player1, List.of(new InfernoJet()));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castSorcery(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 14);
        harness.assertNotInGraveyard(player1, "Inferno Jet");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Inferno Jet"));
    }

    @Test
    @DisplayName("Graveyard casting still requires the normal mana cost")
    void graveyardCastingRequiresMana() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.setGraveyard(player1, List.of(new StripedRiverwinder()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Striped Riverwinder");
        harness.assertNotOnBattlefield(player1, "Striped Riverwinder");
    }

    @Test
    @DisplayName("Graveyard permission does not grant sorceries instant timing")
    void graveyardSorceryCannotBeCastDuringCombat() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.setGraveyard(player1, List.of(new InfernoJet()));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromGraveyardTargeting(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Inferno Jet");
    }

    @Test
    @DisplayName("Opponents cannot use your graveyard casting permission")
    void opponentCannotUsePermission() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.setGraveyard(player2, List.of(new StripedRiverwinder()));
        harness.addMana(player2, ManaColor.BLUE, 7);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromGraveyard(player2, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot be cast from graveyard");
        harness.assertInGraveyard(player2, "Striped Riverwinder");
    }

    @Test
    @DisplayName("Opponent-owned cycling creatures go to their graveyard normally")
    void opponentCyclingCreatureIsNotExiled() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.addToBattlefield(player2, new LurchingRotbeast());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, harness.getPermanentId(player2, "Lurching Rotbeast"));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Lurching Rotbeast");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(c -> c.getName().equals("Lurching Rotbeast"));
    }

    @Test
    @DisplayName("Can cast a cycling sorcery from graveyard")
    void canCastCyclingSorceryFromGraveyard() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        InfernoJet jet = new InfernoJet();
        harness.setGraveyard(player1, List.of(jet));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromGraveyardTargeting(player1, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Inferno Jet");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Inferno Jet"));
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Can cast a cycling creature from graveyard")
    void canCastCyclingCreatureFromGraveyard() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.setGraveyard(player1, List.of(new StripedRiverwinder()));
        harness.addMana(player1, ManaColor.BLUE, 7);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Striped Riverwinder");
        harness.assertNotInGraveyard(player1, "Striped Riverwinder");
    }

    @Test
    @DisplayName("Cannot cast a non-cycling card from graveyard")
    void cannotCastNonCyclingFromGraveyard() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cannot be cast from graveyard");
    }

    @Test
    @DisplayName("Cycling a card puts it into the graveyard (not exile)")
    void cyclingPutsCardInGraveyard() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        CountervailingWinds winds = new CountervailingWinds();
        harness.setHand(player1, List.of(winds));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setLibrary(player1, List.of(new Shock()));

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Countervailing Winds");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(c -> c.getName().equals("Countervailing Winds"));
        harness.assertInHand(player1, "Shock");
    }

    @Test
    @DisplayName("A cycling creature that dies is exiled instead of going to the graveyard")
    void dyingCyclingCreatureIsExiled() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.addToBattlefield(player1, new LurchingRotbeast());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        var targetId = harness.getPermanentId(player1, "Lurching Rotbeast");
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Lurching Rotbeast");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Lurching Rotbeast"));
    }

    @Test
    @DisplayName("A creature that lost cycling on the battlefield goes to the graveyard when it dies")
    void creatureThatLostCyclingIsNotExiled() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        LurchingRotbeast rotbeast = new LurchingRotbeast();
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, rotbeast);
        harness.setHand(player1, List.of(new TurnToFrog(), new Shock()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, permanent.getId());
        harness.castAndResolveInstant(player1, 0, permanent.getId());

        harness.assertNotOnBattlefield(player1, "Lurching Rotbeast");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(rotbeast);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(rotbeast);
    }

    @Test
    @DisplayName("Milled cycling cards are exiled while other milled cards go to the graveyard")
    void milledCyclingCardIsExiled() {
        harness.addToBattlefield(player1, new Millstone());
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        DesertOfTheMindful desert = new DesertOfTheMindful();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(desert, bears));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(desert);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bears);
    }

    @Test
    @DisplayName("A land with cycling can't be played from the graveyard")
    void cyclingLandCannotBePlayedFromGraveyard() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.setGraveyard(player1, List.of(new DesertOfTheMindful()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.playGraveyardLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Desert of the Mindful");
        harness.assertNotOnBattlefield(player1, "Desert of the Mindful");
    }

    @Test
    @DisplayName("A cycled instant can be cast from the graveyard and resolves before its cycling ability")
    void cycledInstantCanBeCastBeforeCyclingResolves() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        HieroglyphicIllumination illumination = new HieroglyphicIllumination();
        harness.setHand(player1, List.of(illumination));
        harness.setLibrary(player1, List.of(new Shock(), new Shock(), new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.activateHandAbility(player1, 0, null);
        harness.castFromGraveyard(player1, 0);
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(illumination);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Non-cycling cards still go to the graveyard normally")
    void nonCyclingCardsEnterGraveyard() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        var targetId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("A creature with cycling that keeps its abilities is exiled when it dies")
    void creatureWithCyclingIsExiledWhenItDies() {
        harness.addToBattlefield(player1, new AbandonedSarcophagus());
        LurchingRotbeast rotbeast = new LurchingRotbeast();
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, rotbeast);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, permanent));

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(rotbeast);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(rotbeast);
    }
}
