package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.i.IntrepidTenderfoot;
import com.github.laxika.magicalvibes.cards.h.HaliyaGuidedByLight;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TheSeriema.class, IntrepidTenderfoot.class, HaliyaGuidedByLight.class, Humility.class})
class TheSeriemaTest extends BaseCardTest {

    @Test
    void entersAndSearchesForLegendaryCreature() {
        Card legendaryCreature = new HaliyaGuidedByLight();
        Card nonlegendaryCreature = new IntrepidTenderfoot();
        Card legendaryArtifact = new TheSeriema();
        harness.setLibrary(player1, List.of(nonlegendaryCreature, legendaryArtifact, legendaryCreature));
        harness.setHand(player1, List.of(new TheSeriema()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        GameData gameData = harness.getGameData();
        PendingInteraction.LibrarySearch search =
                gameData.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search).isNotNull();
        assertThat(search.params().cards()).containsExactly(legendaryCreature);
        assertThat(search.params().reveals()).isTrue();
        assertThat(search.params().canFailToFind()).isTrue();

        harness.handleCardChosen(player1, 0);

        assertThat(gameData.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(legendaryCreature.getId()));
        assertThat(gameData.playerDecks.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(legendaryCreature.getId()));
    }

    @Test
    void stationUsesTappedCreaturePowerAndUnlocksTheSeriemaAtSevenCounters() {
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());
        Permanent bears = addCreatureReady(player1, new IntrepidTenderfoot());

        harness.activateAbility(player1, battlefieldIndex(seriema), null, null);
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(seriema.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
        assertThat(gqs.isCreature(gd, seriema)).isFalse();

        seriema.setCounterCount(CounterType.CHARGE, 7);

        assertThat(gqs.isCreature(gd, seriema)).isTrue();
        assertThat(gqs.getEffectivePower(gd, seriema)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, seriema)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, seriema, Keyword.FLYING)).isTrue();
    }

    @Test
    void grantsIndestructibleOnlyToOtherTappedLegendaryCreaturesYouControl() {
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());
        seriema.setCounterCount(CounterType.CHARGE, 7);
        Permanent tappedLegendary = addCreatureReady(player1, new HaliyaGuidedByLight());
        tappedLegendary.tap();
        Permanent untappedLegendary = addCreatureReady(player1, new HaliyaGuidedByLight());
        Permanent tappedNonlegendary = addCreatureReady(player1, new IntrepidTenderfoot());
        tappedNonlegendary.tap();
        Permanent opponentLegendary = addCreatureReady(player2, new HaliyaGuidedByLight());
        opponentLegendary.tap();

        assertThat(gqs.hasKeyword(gd, tappedLegendary, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, untappedLegendary, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, tappedNonlegendary, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentLegendary, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    void stationRequiresAnotherUntappedCreature() {
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(seriema), null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void stationCanTapASummoningSickCreatureWhileTheSeriemaIsTapped() {
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());
        seriema.tap();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new IntrepidTenderfoot());

        harness.activateAbility(player1, battlefieldIndex(seriema), null, null);
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isTrue();
        assertThat(seriema.getCounterCount(CounterType.CHARGE)).isEqualTo(2);
    }

    @Test
    void losesCreatureStatusAndFlyingBelowSevenAndDoesNotProtectItself() {
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());
        seriema.setCounterCount(CounterType.CHARGE, 7);
        seriema.tap();

        assertThat(gqs.isCreature(gd, seriema)).isTrue();
        assertThat(gqs.hasKeyword(gd, seriema, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, seriema, Keyword.INDESTRUCTIBLE)).isFalse();

        seriema.setCounterCount(CounterType.CHARGE, 6);

        assertThat(gqs.isCreature(gd, seriema)).isFalse();
        assertThat(gqs.hasKeyword(gd, seriema, Keyword.FLYING)).isFalse();
    }

    @Test
    void stationCannotTapItselfOnceAnimated() {
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());
        seriema.setCounterCount(CounterType.CHARGE, 7);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(seriema), null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(seriema.isTapped()).isFalse();
    }

    @Test
    void stationCannotBeActivatedOutsideMainPhase() {
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());
        Permanent creature = addCreatureReady(player1, new IntrepidTenderfoot());
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(seriema), null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(creature.isTapped()).isFalse();
    }
    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    @Test
    @DisplayName("Gives no indestructible below seven charge counters")
    void grantsNothingBelowSevenCounters() {
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());
        seriema.setCounterCount(CounterType.CHARGE, 6);
        Permanent legendary = addCreatureReady(player1, new HaliyaGuidedByLight());
        legendary.tap();

        assertThat(gqs.hasKeyword(gd, legendary, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Still gives indestructible with an earlier Humility, which its station ability outlives (CR 613.6)")
    void grantsIndestructibleDespiteEarlierHumility() {
        harness.addToBattlefield(player2, new Humility());
        Permanent legendary = addCreatureReady(player1, new HaliyaGuidedByLight());
        legendary.tap();
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());
        seriema.setCounterCount(CounterType.CHARGE, 7);

        assertThat(gqs.hasKeyword(gd, seriema, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, legendary, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Gives no indestructible once it lost all abilities after being stationed")
    void laterAbilityLossEndsTheGrant() {
        Permanent legendary = addCreatureReady(player1, new HaliyaGuidedByLight());
        legendary.tap();
        Permanent seriema = harness.addToBattlefieldAndReturn(player1, new TheSeriema());
        seriema.setCounterCount(CounterType.CHARGE, 7);
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, seriema);

        assertThat(gqs.isCreature(gd, seriema)).isTrue();
        assertThat(gqs.hasKeyword(gd, legendary, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("As a commander it is cast from the command zone, deals commander damage at seven counters, and may go back")
    void worksAsACommander() {
        TheSeriema seriema = new TheSeriema();
        seriema.setOwnerId(player1.getId());
        seriema.freeze();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), seriema);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(seriema)));
        harness.setLibrary(player1, List.of(new IntrepidTenderfoot()));
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        gs.castCommander(gd, player1, seriema.getId(), () -> gs.playCard(gd, player1, 0, null, null, null));
        harness.passBothPriorities();
        assertThat(gd.commanderTaxByCardId).containsEntry(seriema.getId(), 2);

        Permanent permanent = findPermanent(player1, "The Seriema");
        permanent.setCounterCount(CounterType.CHARGE, 7);
        permanent.setSummoningSick(false);
        permanent.setAttacking(true);
        gd.playerLifeTotals.put(player2.getId(), 40);
        gd.stack.clear();
        harness.resolveCombatDamage();
        assertThat(gd.commanderDamageReceived.get(player2.getId())).containsEntry(seriema.getId(), 5);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, permanent));
        harness.runStateBasedActions();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(seriema);
    }
}
