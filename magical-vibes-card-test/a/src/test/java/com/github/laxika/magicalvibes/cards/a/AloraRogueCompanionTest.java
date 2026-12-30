package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InfiniteReflection;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AloraRogueCompanion.class, Forest.class, GrizzlyBears.class, InfiniteReflection.class, Island.class,
        Mountain.class, Plains.class, Swamp.class, Unsummon.class})
class AloraRogueCompanionTest extends BaseCardTest {

    @Test
    @DisplayName("The chosen attacker can't be blocked and returns to its owner's hand at the next end step")
    void attackingMakesTheChosenAttackerUnblockableAndReturnsItAtNextEndStep() {
        addAloraReady();
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        attackWithAlora(attacker);

        assertThat(gqs.hasCantBeBlocked(gd, attacker)).isTrue();
        returnAttackerAtEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(attacker);
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(attacker.getCard().getId());
    }

    @Test
    @DisplayName("Cheerful Mastermind creates a Soldier when the attacker returns")
    void whiteFaceCreatesASoldierAfterTheAttackerReturns() {
        specialize(0, new Plains());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        attackWithAlora(attacker);
        returnAttackerAtEndStep();

        assertThat(countPermanents(player1, "Soldier")).isEqualTo(1);
    }

    @Test
    @DisplayName("Cheerful Assassin makes each opponent lose 2 life when the attacker returns")
    void blackFaceMakesEachOpponentLoseTwoLifeAfterTheAttackerReturns() {
        specialize(2, new Swamp());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        attackWithAlora(attacker);
        returnAttackerAtEndStep();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Cheerful Swashbuckler creates a Treasure when the attacker returns")
    void redFaceCreatesATreasureAfterTheAttackerReturns() {
        specialize(3, new Mountain());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        attackWithAlora(attacker);
        returnAttackerAtEndStep();

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    @DisplayName("Cheerful Scout gives the returned card a perpetual +1/+1")
    void greenFaceReturnsTheAttackerWithAPerpetualBoost() {
        specialize(4, new Forest());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        attackWithAlora(attacker);
        returnAttackerAtEndStep();

        assertThat(gd.perpetualCardPowerToughnessModifiers)
                .containsEntry(attacker.getCard().getId(),
                        new com.github.laxika.magicalvibes.model.CardPowerToughnessModifier(1, 1));
    }

    @Test
    @DisplayName("Cheerful Thief's controller chooses an opponent's creature to perpetually get -1/-0")
    void blueFaceLetsTheControllerChooseAnOpponentCreatureForAPerpetualMinusOnePower() {
        specialize(1, new Island());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent firstOpponentCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent secondOpponentCreature = addCreatureReady(player2, new GrizzlyBears());

        attackWithAlora(attacker);
        returnAttackerAtEndStep();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(
                firstOpponentCreature.getId(), secondOpponentCreature.getId());
        harness.handlePermanentChosen(player1, secondOpponentCreature.getId());

        assertThat(gqs.getEffectivePower(gd, secondOpponentCreature)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, firstOpponentCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("With no target chosen, nothing returns and no Soldier is created")
    void choosingNoAttackerDoesNotReturnAloraOrCreateAToken() {
        Permanent alora = specialize(0, new Plains());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(1));
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validPlayerIds()).isEmpty();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();
        returnAttackerAtEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(alora, attacker);
        assertThat(countPermanents(player1, "Soldier")).isZero();
    }

    @Test
    @DisplayName("The attacker still returns at the end step after Alora leaves the battlefield")
    void delayedReturnStillHappensAfterAloraLeavesTheBattlefield() {
        Permanent alora = addAloraReady();
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attackWithAlora(attacker);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, alora.getId());
        returnAttackerAtEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(alora, attacker);
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(alora.getCard().getId(), attacker.getCard().getId());
    }

    @Test
    @DisplayName("Cheerful Assassin causes no life loss when the attacker already left the battlefield")
    void blackFaceDoesNotCauseLifeLossWhenTheAttackerAlreadyLeft() {
        specialize(2, new Swamp());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attackWithAlora(attacker);
        int lifeAfterCombat = gd.getLife(player2.getId());

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, attacker.getId());
        returnAttackerAtEndStep();

        harness.assertLife(player2, lifeAfterCombat);
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(attacker.getCard().getId());
    }

    @Test
    @DisplayName("Alora stays specialized after returning to hand and being recast")
    void specializedAloraKeepsItsTokenAbilityAfterReturningToHandAndBeingRecast() {
        Permanent alora = specialize(0, new Plains());
        alora.setSummoningSick(false);
        attackWithAlora(alora);
        returnAttackerAtEndStep();
        assertThat(countPermanents(player1, "Soldier")).isEqualTo(1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .anyMatch(permanent -> permanent.getCard().getId().equals(alora.getCard().getId()))).isTrue();
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attackWithAlora(attacker);
        returnAttackerAtEndStep();

        assertThat(countPermanents(player1, "Soldier")).isEqualTo(2);
    }

    @Test
    @DisplayName("Returning a token still counts as returning it, so Cheerful Mastermind creates another Soldier")
    void returningATokenStillCreatesASoldier() {
        specialize(0, new Plains());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        attackWithAlora(bears);
        returnAttackerAtEndStep();
        Permanent firstSoldier = findPermanent(player1, "Soldier");
        firstSoldier.setSummoningSick(false);

        attackWithAlora(firstSoldier);
        returnAttackerAtEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(firstSoldier);
        assertThat(countPermanents(player1, "Soldier")).isEqualTo(1);
        harness.assertNotInHand(player1, "Soldier");
    }

    @Test
    @DisplayName("Cheerful Thief returns the attacker without a choice when no opponent controls a creature")
    void blueFaceWithNoOpposingCreatureOnlyReturnsTheAttacker() {
        specialize(1, new Island());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        attackWithAlora(attacker);
        returnAttackerAtEndStep();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A nonland card of the chosen color can be discarded to specialize")
    void specializesByDiscardingACardOfTheChosenColor() {
        specialize(1, new Unsummon());

        harness.assertOnBattlefield(player1, "Alora, Cheerful Thief");
        harness.assertInGraveyard(player1, "Unsummon");
    }

    @Test
    @DisplayName("A card of another color can't be discarded to specialize")
    void specializeRejectsACardOfAnotherColor() {
        addAloraReady();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Unsummon");
    }

    @Test
    @DisplayName("Specialize can't be activated outside a main phase")
    void specializeRequiresSorceryTiming() {
        addAloraReady();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Island()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Island");
    }

    @Test
    @DisplayName("A creature that became a copy of Alora and specialized stays the same card, specialized, in hand")
    void specializedCopyReturnsToHandAsItsOwnPhysicalCard() {
        Permanent alora = addCreatureReady(player2, new AloraRogueCompanion());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Card bearsCard = bears.getOriginalCard();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new InfiniteReflection(), new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.castEnchantment(player1, 0, alora.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(bears.getCard().getName()).isEqualTo("Alora, Rogue Companion");

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(bears), 4, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        assertThat(bears.getCard().getName()).isEqualTo("Alora, Cheerful Scout");

        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, bears.getId());

        assertThat(gd.playerHands.get(player1.getId())).singleElement().satisfies(card -> {
            assertThat(card.getId()).isEqualTo(bearsCard.getId());
            assertThat(card.getName()).isEqualTo("Alora, Cheerful Scout");
        });
    }

    private Permanent addAloraReady() {
        return addCreatureReady(player1, new AloraRogueCompanion());
    }

    private Permanent specialize(int abilityIndex, Card discard) {
        harness.setHand(player1, List.of(new AloraRogueCompanion(), discard));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, abilityIndex, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        return gd.playerBattlefields.get(player1.getId()).getFirst();
    }

    private void attackWithAlora(Permanent attacker) {
        declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(attacker)));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(attacker.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(attacker.getId()));
        resolveAllTriggers();
    }

    private void returnAttackerAtEndStep() {
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();
    }
}
