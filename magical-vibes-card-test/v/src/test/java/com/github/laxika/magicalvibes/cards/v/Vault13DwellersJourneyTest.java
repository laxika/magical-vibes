package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.a.AlmostPerfect;
import com.github.laxika.magicalvibes.cards.i.InfestingRadroach;
import com.github.laxika.magicalvibes.cards.i.IntangibleVirtue;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Vault13DwellersJourney.class, InfestingRadroach.class, IntangibleVirtue.class, AlmostPerfect.class})
class Vault13DwellersJourneyTest extends BaseCardTest {

    @Test
    void chapterIExilesAtMostOneCreaturePerPlayer() {
        Permanent saga = addSagaWithLore(0);
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new InfestingRadroach());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());

        triggerChapter();

        harness.passBothPriorities();
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(ownCreature.getId(), opponentCreature.getId());
        assertThat(choice.validIds()).doesNotContain(saga.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(ownCreature.getId(), opponentCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                .containsExactlyInAnyOrder(ownCreature.getCard().getId(), opponentCreature.getCard().getId());
    }

    @Test
    void chapterIIGainsLifeAndScriesTwo() {
        harness.setLibrary(player1, List.of(new InfestingRadroach(), new InfestingRadroach(), new InfestingRadroach()));
        harness.setLife(player1, 20);
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).hasSize(2);
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
        harness.passBothPriorities();
    }

    @Test
    void chapterIIIReturnsTwoToOwnersAndBottomsTheRest() {
        Permanent saga = addSagaWithLore(2);
        InfestingRadroach ownReturned = new InfestingRadroach();
        InfestingRadroach opponentReturned = new InfestingRadroach();
        InfestingRadroach ownBottom = new InfestingRadroach();
        gd.addToExile(player1.getId(), ownReturned, saga.getId());
        gd.addToExile(player2.getId(), opponentReturned, saga.getId());
        gd.addToExile(player1.getId(), ownBottom, saga.getId());

        triggerChapter();
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.minCount()).isEqualTo(2);
        assertThat(choice.maxCount()).isEqualTo(2);

        harness.handleMultipleCardsChosen(player1,
                List.of(ownReturned.getId(), opponentReturned.getId()));
        harness.passBothPriorities();

        assertThat(findCardOnBattlefield(player1, ownReturned.getId())).isNotNull();
        assertThat(findCardOnBattlefield(player2, opponentReturned.getId())).isNotNull();
        assertThat(findCardOnBattlefield(player1, ownBottom.getId())).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(card -> card.getId())
                .contains(ownBottom.getId());
    }

    @Test
    void chapterITargetsEnchantmentsAndPreventsASecondTargetFromTheSamePlayer() {
        addSagaWithLore(0);
        Permanent enchantment = harness.addToBattlefieldAndReturn(player1, new IntangibleVirtue());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new InfestingRadroach());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());

        triggerChapter();
        harness.passBothPriorities();
        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, 
                List.of(enchantment.getId(), ownCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(enchantment.getId(), opponentCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                .containsExactlyInAnyOrder(enchantment.getCard().getId(), opponentCreature.getCard().getId());
        assertThat(findCardOnBattlefield(player1, ownCreature.getCard().getId())).isNotNull();
    }

    @Test
    void chapterICanChooseNoTargets() {
        addSagaWithLore(0);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.exiledCards).isEmpty();
        assertThat(findCardOnBattlefield(player2, creature.getCard().getId())).isNotNull();
    }

    @Test
    void chapterIDoesNotOfferOpposingHexproofOrShroudPermanents() {
        addSagaWithLore(0);
        Permanent ownHexproof = harness.addToBattlefieldAndReturn(player1, new InfestingRadroach());
        Permanent opponentHexproof = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());
        Permanent shroud = harness.addToBattlefieldAndReturn(player1, new InfestingRadroach());
        PermanentGrants.keywordUntilEndOfTurn(gd, ownHexproof, Keyword.HEXPROOF);
        PermanentGrants.keywordUntilEndOfTurn(gd, opponentHexproof, Keyword.HEXPROOF);
        PermanentGrants.keywordUntilEndOfTurn(gd, shroud, Keyword.SHROUD);

        triggerChapter();
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(ownHexproof.getId());
        assertThat(choice.validIds()).doesNotContain(opponentHexproof.getId(), shroud.getId());
    }

    @Test
    void exiledCreatureReturnsToItsOwnerWhenSagaLeavesEarly() {
        Permanent saga = addSagaWithLore(0);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();
        assertThat(findCardOnBattlefield(player2, creature.getCard().getId())).isNull();

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, saga));

        assertThat(findCardOnBattlefield(player2, creature.getCard().getId())).isNotNull();
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    void chapterIDoesNotExileIfSagaLeavesBeforeResolution() {
        Permanent saga = addSagaWithLore(0);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(creature.getId()));
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, saga));
        harness.passBothPriorities();

        assertThat(findCardOnBattlefield(player2, creature.getCard().getId())).isNotNull();
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    void chapterIIIReturnsTheOnlyExiledCardAndSacrificesSaga() {
        Permanent saga = addSagaWithLore(2);
        InfestingRadroach creature = new InfestingRadroach();
        gd.addToExile(player2.getId(), creature, saga.getId());

        triggerChapter();
        harness.passBothPriorities();

        assertThat(findCardOnBattlefield(player2, creature.getId())).isNotNull();
        assertThat(findCardOnBattlefield(player1, saga.getCard().getId())).isNull();
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    void chapterIIIWithNoExiledCardsStillSacrificesSaga() {
        Permanent saga = addSagaWithLore(2);

        triggerChapter();
        harness.passBothPriorities();

        assertThat(findCardOnBattlefield(player1, saga.getCard().getId())).isNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    void chapterIIILetsTheOwnerOrderMultipleCardsGoingToTheirLibrary() {
        Permanent saga = addSagaWithLore(2);
        InfestingRadroach ownReturned = new InfestingRadroach();
        InfestingRadroach opponentReturned = new InfestingRadroach();
        InfestingRadroach bottomCreature = new InfestingRadroach();
        IntangibleVirtue bottomEnchantment = new IntangibleVirtue();
        gd.addToExile(player1.getId(), ownReturned, saga.getId());
        gd.addToExile(player2.getId(), opponentReturned, saga.getId());
        gd.addToExile(player2.getId(), bottomCreature, saga.getId());
        gd.addToExile(player2.getId(), bottomEnchantment, saga.getId());

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(ownReturned.getId(), opponentReturned.getId()));

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.CardOrder(List.of(1, 0)));

        assertThat(gd.playerDecks.get(player2.getId())).endsWith(bottomEnchantment, bottomCreature);
        assertThat(findCardOnBattlefield(player1, ownReturned.getId())).isNotNull();
        assertThat(findCardOnBattlefield(player2, opponentReturned.getId())).isNotNull();
    }

    @Test
    void chapterIIIReturnsTwoActuallyExiledCreaturesWithoutReturningThemAgainOnSacrifice() {
        Permanent saga = addSagaWithLore(0);
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new InfestingRadroach());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(ownCreature.getId(), opponentCreature.getId()));
        harness.passBothPriorities();
        assertThat(gd.exiledCards).hasSize(2);

        saga.setCounterCount(CounterType.LORE, 2);
        triggerChapter();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(p -> p.getCard().getId())
                .containsExactly(ownCreature.getCard().getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).extracting(p -> p.getCard().getId())
                .containsExactly(opponentCreature.getCard().getId());
        assertThat(gd.exiledCards).isEmpty();
        harness.assertInGraveyard(player1, "Vault 13: Dweller's Journey");
    }

    @Test
    void chapterIIIReturnsAuraAttachedToAChosenExistingCreature() {
        Permanent saga = addSagaWithLore(2);
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());
        // A second host, so that there is something to choose: a lone one is taken unasked.
        harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());
        AlmostPerfect aura = new AlmostPerfect();
        gd.addToExile(player2.getId(), aura, saga.getId());

        triggerChapter();
        harness.passBothPriorities();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validPermanentIds()).contains(creature.getId());
        harness.handlePermanentChosen(player2, creature.getId());
        harness.passBothPriorities();

        assertThat(findCardOnBattlefield(player2, aura.getId()).getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("An exiled Aura with nothing to enchant can't be one of the returned cards and goes to the bottom with the rest (CR 608.2d)")
    void chapterIIIPutsAuraWithNothingToEnchantOnTheBottom() {
        Permanent saga = addSagaWithLore(2);
        AlmostPerfect aura = new AlmostPerfect();
        gd.addToExile(player2.getId(), aura, saga.getId());

        triggerChapter();
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId()).getLast().getId()).isEqualTo(aura.getId());
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId()).doesNotContain(aura.getId());
        assertThat(findCardOnBattlefield(player2, aura.getId())).isNull();
        harness.assertNotInGraveyard(player2, "Almost Perfect");
    }

    @Test
    @DisplayName("Beside an Aura with nothing to enchant, the two other exiled cards return")
    void chapterIIIReturnsTheTwoCardsThatCanEnter() {
        Permanent saga = addSagaWithLore(2);
        AlmostPerfect aura = new AlmostPerfect();
        InfestingRadroach first = new InfestingRadroach();
        InfestingRadroach second = new InfestingRadroach();
        gd.addToExile(player2.getId(), aura, saga.getId());
        gd.addToExile(player2.getId(), first, saga.getId());
        gd.addToExile(player2.getId(), second, saga.getId());

        triggerChapter();
        harness.passBothPriorities();

        assertThat(findCardOnBattlefield(player2, first.getId())).isNotNull();
        assertThat(findCardOnBattlefield(player2, second.getId())).isNotNull();
        assertThat(gd.playerDecks.get(player2.getId()).getLast().getId()).isEqualTo(aura.getId());
    }

    private Permanent addSagaWithLore(int loreCounters) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new Vault13DwellersJourney());
        saga.setCounterCount(CounterType.LORE, loreCounters);
        return saga;
    }

    private void triggerChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    private Permanent findCardOnBattlefield(com.github.laxika.magicalvibes.model.Player player,
                                            java.util.UUID cardId) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(cardId))
                .findFirst()
                .orElse(null);
    }

    @Test
    @DisplayName("Each of two returned Auras is attached as its owner chooses")
    void chapterIIIAsksAHostForEachReturnedAura() {
        Permanent saga = addSagaWithLore(2);
        Permanent first = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new InfestingRadroach());
        AlmostPerfect firstAura = new AlmostPerfect();
        AlmostPerfect secondAura = new AlmostPerfect();
        gd.addToExile(player2.getId(), firstAura, saga.getId());
        gd.addToExile(player2.getId(), secondAura, saga.getId());

        triggerChapter();
        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, first.getId());
        harness.handlePermanentChosen(player2, second.getId());

        assertThat(findCardOnBattlefield(player2, firstAura.getId()).getAttachedTo()).isEqualTo(first.getId());
        assertThat(findCardOnBattlefield(player2, secondAura.getId()).getAttachedTo()).isEqualTo(second.getId());
    }
}
