package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.m.MoxDiamond;
import com.github.laxika.magicalvibes.cards.r.Reanimate;
import com.github.laxika.magicalvibes.cards.t.TidalWarrior;
import com.github.laxika.magicalvibes.cards.s.SpittingHydra;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VolrathsShapeshifter.class, Clone.class, MoxDiamond.class, TidalWarrior.class,
        VolrathsStronghold.class, VenerableMonk.class, SpittingHydra.class, Reanimate.class})
class VolrathsShapeshifterTest extends BaseCardTest {

    @Test
    @DisplayName("Its discard ability works when the graveyard top is not a creature")
    void discardAbilityWorksWithNonCreatureOnTop() {
        Permanent shapeshifter = addCreatureReady(player1, new VolrathsShapeshifter());
        Card nonCreatureTop = new MoxDiamond();
        Card discarded = new MoxDiamond();
        harness.setGraveyard(player1, List.of(nonCreatureTop));
        harness.setHand(player1, List.of(discarded));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(nonCreatureTop, discarded);
        assertThat(shapeshifter.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Copies the activated ability of the top creature card")
    void copiesTopCreatureActivatedAbility() {
        addCreatureReady(player1, new VolrathsShapeshifter());
        Permanent stronghold = harness.addToBattlefieldAndReturn(player1, new VolrathsStronghold());
        harness.setGraveyard(player1, List.of(new TidalWarrior()));

        harness.activateAbility(player1, 0, 0, null, stronghold.getId());
        harness.passBothPriorities();

        assertThat(gqs.effectiveBasicLandTypes(gd, stronghold)).containsExactly(CardSubtype.ISLAND);
    }

    @Test
    @DisplayName("Retains its discard ability while copying a creature")
    void retainsDiscardAbilityWhileCopyingCreature() {
        addCreatureReady(player1, new VolrathsShapeshifter());
        Card discarded = new MoxDiamond();
        TidalWarrior topCreature = new TidalWarrior();
        harness.setGraveyard(player1, List.of(topCreature));
        harness.setHand(player1, List.of(discarded));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(topCreature, discarded);
    }

    @Test
    @DisplayName("Stops copying when the graveyard top changes to a noncreature")
    void stopsCopyingWhenTopChangesToNonCreature() {
        Permanent shapeshifter = addCreatureReady(player1, new VolrathsShapeshifter());
        Permanent stronghold = harness.addToBattlefieldAndReturn(player1, new VolrathsStronghold());
        harness.setGraveyard(player1, List.of(new TidalWarrior()));

        harness.activateAbility(player1, 0, 0, null, stronghold.getId());
        harness.passBothPriorities();
        shapeshifter.untap();
        gd.playerGraveyards.get(player1.getId()).add(new MoxDiamond());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, stronghold.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Uses only its controller's graveyard")
    void ignoresCreatureOnOpponentsGraveyardTop() {
        addCreatureReady(player1, new VolrathsShapeshifter());
        Permanent stronghold = harness.addToBattlefieldAndReturn(player1, new VolrathsStronghold());
        harness.setGraveyard(player1, List.of(new MoxDiamond()));
        harness.setGraveyard(player2, List.of(new TidalWarrior()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, stronghold.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A copy of it retains the graveyard-copy ability")
    void copiedShapeshifterStillCopiesTopCreature() {
        Permanent shapeshifter = addCreatureReady(player1, new VolrathsShapeshifter());
        Permanent stronghold = harness.addToBattlefieldAndReturn(player1, new VolrathsStronghold());
        harness.setGraveyard(player1, List.of(new MoxDiamond()));

        Clone clone = new Clone();
        harness.castFromHand(player1, clone, "{3}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, shapeshifter.getId());

        harness.setGraveyard(player1, List.of(new MoxDiamond(), new TidalWarrior()));

        Permanent copiedShapeshifter = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(clone.getId()))
                .findFirst().orElseThrow();
        int copiedShapeshifterIndex = gd.playerBattlefields.get(player1.getId()).indexOf(copiedShapeshifter);
        copiedShapeshifter.setSummoningSick(false);
        harness.activateAbility(player1, copiedShapeshifterIndex, 0, null, stronghold.getId());
        harness.passBothPriorities();

        assertThat(gqs.effectiveBasicLandTypes(gd, stronghold)).containsExactly(CardSubtype.ISLAND);
    }

    @Test
    @DisplayName("Triggers the creature card's enter-the-battlefield ability when it enters")
    void triggersCreatureEnterTheBattlefieldAbilityOnEntry() {
        harness.setLife(player1, 20);
        harness.setGraveyard(player1, List.of(new VenerableMonk()));
        harness.castFromHand(player1, new VolrathsShapeshifter(), "{1}{U}{U}");
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(22);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A copy made while it has creature text reverts when the graveyard top is noncreature")
    void copyDoesNotRetainNoncopiableCreatureText() {
        Permanent shapeshifter = addCreatureReady(player1, new VolrathsShapeshifter());
        Permanent stronghold = harness.addToBattlefieldAndReturn(player1, new VolrathsStronghold());
        harness.setGraveyard(player1, List.of(new TidalWarrior()));
        harness.activateAbility(player1, 0, 0, null, stronghold.getId());
        harness.passBothPriorities();

        Clone clone = new Clone();
        harness.castFromHand(player1, clone, "{3}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, shapeshifter.getId());

        Permanent copiedShapeshifter = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(clone.getId()))
                .findFirst().orElseThrow();
        copiedShapeshifter.setSummoningSick(false);
        harness.setGraveyard(player1, List.of(new MoxDiamond()));
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(copiedShapeshifter);

        assertThatThrownBy(() -> harness.activateAbility(player1, index, 0, null, stronghold.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Inherits the top creature's enters-with-counters replacement")
    void entersWithCountersFromTopCreature() {
        harness.setGraveyard(player1, List.of(new SpittingHydra()));
        VolrathsShapeshifter card = new VolrathsShapeshifter();
        harness.castFromHand(player1, card, "{1}{U}{U}");
        resolveAllTriggers();

        Permanent shapeshifter = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(card.getId()))
                .findFirst().orElseThrow();
        assertThat(shapeshifter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Entering from the graveyard, it has the text of the creature card that was below it")
    void entersFromGraveyardWithCountersFromCreatureBelow() {
        VolrathsShapeshifter card = new VolrathsShapeshifter();
        harness.setGraveyard(player1, List.of(new SpittingHydra(), card));
        harness.setHand(player1, List.of(new Reanimate()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castSorcery(player1, 0, card.getId());
        resolveAllTriggers();

        Permanent shapeshifter = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(card.getId()))
                .findFirst().orElseThrow();
        assertThat(shapeshifter.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("Discarding a creature changes its text without triggering an enters ability")
    void changingFormsDoesNotTriggerEntersAbility() {
        addCreatureReady(player1, new VolrathsShapeshifter());
        harness.setLife(player1, 20);
        harness.setGraveyard(player1, List.of(new MoxDiamond()));
        VenerableMonk discarded = new VenerableMonk();
        harness.setHand(player1, List.of(discarded));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        harness.assertLife(player1, 20);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Its discard ability works with an empty graveyard and an empty hand")
    void discardAbilityWorksWithEmptyZones() {
        Permanent shapeshifter = addCreatureReady(player1, new VolrathsShapeshifter());
        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(shapeshifter.isTapped()).isFalse();
    }
}
