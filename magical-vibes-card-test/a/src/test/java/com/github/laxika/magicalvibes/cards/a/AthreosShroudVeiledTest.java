package com.github.laxika.magicalvibes.cards.a;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.t.TheForetoldSoldier;
import com.github.laxika.magicalvibes.cards.b.BurnishedHart;
import com.github.laxika.magicalvibes.cards.i.InfernalGrasp;
import com.github.laxika.magicalvibes.cards.f.FlickerOfFate;
import com.github.laxika.magicalvibes.cards.k.KederektParasite;
import com.github.laxika.magicalvibes.cards.o.OmenOfTheSun;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AthreosShroudVeiled.class, Auramancer.class, BurnishedHart.class, FlickerOfFate.class, InfernalGrasp.class,
        KederektParasite.class, OmenOfTheSun.class, TheForetoldSoldier.class})
class AthreosShroudVeiledTest extends BaseCardTest {

    @Test
    @DisplayName("Isn't a creature while devotion to white and black is six")
    void isNotCreatureBelowDevotionThreshold() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        addBlackPermanents(4);

        assertThat(gqs.isCreature(gd, athreos)).isFalse();
    }

    @Test
    @DisplayName("Is a creature while devotion to white and black is seven")
    void becomesCreatureAtDevotionThreshold() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        addBlackPermanents(5);

        assertThat(gqs.isCreature(gd, athreos)).isTrue();
    }

    @Test
    @DisplayName("Puts a coin counter on another target creature at its controller's end step")
    void putsACoinCounterOnAnotherTargetCreatureAtEndStep() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, hart.getId());
        harness.passBothPriorities();

        assertThat(hart.getCounterCount(CounterType.COIN)).isEqualTo(1);
    }

    @Test
    @DisplayName("An opponent's creature with a coin counter that dies returns under Athreos's controller's control")
    void returnsCounteredCreatureFromGraveyardUnderItsControllersControl() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        hart.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, hart));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Burnished Hart");
        harness.assertNotInGraveyard(player2, "Burnished Hart");
    }

    @Test
    @DisplayName("An opponent's creature with a coin counter that is exiled returns under Athreos's controller's control")
    void returnsCounteredCreatureFromExileUnderItsControllersControl() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        hart.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, hart));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Burnished Hart");
        assertThat(gd.findExiledCard(hart.getCard().getId())).isNull();
    }

    @Test
    @DisplayName("A creature without a coin counter that dies stays in the graveyard")
    void doesNotReturnCreatureWithoutACoinCounter() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, hart));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Burnished Hart");
    }

    @Test
    @DisplayName("Athreos returns itself when it dies as a creature with a coin counter")
    void returnsItselfWhenACreatureWithACoinCounterDies() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        addBlackPermanents(5);
        athreos.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, athreos));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Athreos, Shroud-Veiled");
        harness.assertNotInGraveyard(player1, "Athreos, Shroud-Veiled");
    }

    @Test
    @DisplayName("Athreos returns itself when it is exiled as a creature with a coin counter")
    void returnsItselfWhenACreatureWithACoinCounterIsExiled() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        addBlackPermanents(5);
        athreos.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, athreos));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Athreos, Shroud-Veiled");
        assertThat(gd.findExiledCard(athreos.getCard().getId())).isNull();
    }

    @Test
    @DisplayName("A card that left exile and was exiled again before the ability resolves isn't returned")
    void doesNotReturnACardThatLeftExileAndWasExiledAgain() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        BurnishedHart card = new BurnishedHart();
        Permanent hart = harness.addToBattlefieldAndReturn(player2, card);
        hart.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, hart));
        harness.inMutationScope(() -> gd.removeFromExile(card.getId()));
        Permanent returned = harness.addToBattlefieldAndReturn(player2, card);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, returned));
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        harness.assertNotOnBattlefield(player1, "Burnished Hart");
        harness.assertNotOnBattlefield(player2, "Burnished Hart");
    }

    @Test
    @DisplayName("A returned creature has no coin counter and isn't returned when it dies again")
    void returnedCreatureHasNoCoinCounterAndDoesNotReturnASecondTime() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        hart.setCounterCount(CounterType.COIN, 2);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, hart));
        harness.passBothPriorities();
        Permanent returned = gqs.findPermanentById(gd, harness.getPermanentId(player1, "Burnished Hart"));
        assertThat(returned.getCounterCount(CounterType.COIN)).isZero();

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, returned));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Burnished Hart");
        harness.assertNotOnBattlefield(player1, "Burnished Hart");
    }

    @Test
    @DisplayName("A return ability on the stack still resolves after Athreos leaves the battlefield")
    void pendingReturnStillResolvesAfterAthreosLeavesTheBattlefield() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        hart.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, hart));
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, athreos));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Burnished Hart");
        harness.assertNotInGraveyard(player2, "Burnished Hart");
    }

    @Test
    @DisplayName("Athreos with a coin counter stays in exile when it wasn't a creature as it was exiled")
    void doesNotReturnCounteredAthreosWhenItIsNotACreature() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        athreos.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, athreos));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Athreos, Shroud-Veiled");
        assertThat(gd.findExiledCard(athreos.getCard().getId())).isNotNull();
    }

    @Test
    @DisplayName("Stops being a creature when devotion falls below seven")
    void losesCreatureTypeWhenDevotionFallsBelowSeven() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        addBlackPermanents(5);
        Permanent parasite = gqs.findPermanentById(gd, harness.getPermanentId(player1, "Kederekt Parasite"));

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, parasite));

        assertThat(gqs.isCreature(gd, athreos)).isFalse();
    }

    @Test
    @DisplayName("Doesn't trigger at an opponent's end step")
    void doesNotPutACoinCounterDuringOpponentsEndStep() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(hart.getCounterCount(CounterType.COIN)).isZero();
    }

    @Test
    @DisplayName("A destroy effect doesn't destroy Athreos while it is a creature")
    void indestructiblePreventsDestructionWhileAthreosIsACreature() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        addBlackPermanents(5);
        harness.setHand(player2, List.of(new InfernalGrasp()));
        harness.addMana(player2, ManaColor.BLACK, 2);

        harness.castAndResolveInstant(player2, 0, athreos.getId());

        harness.assertOnBattlefield(player1, "Athreos, Shroud-Veiled");
        harness.assertNotInGraveyard(player1, "Athreos, Shroud-Veiled");
    }

    @Test
    @DisplayName("White and black mana symbols both count toward devotion")
    void countsWhiteAndBlackDevotionTogether() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        addBlackPermanents(2);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Auramancer());
        }

        assertThat(gqs.isCreature(gd, athreos)).isTrue();
    }

    @Test
    @DisplayName("An opponent's permanents don't count toward devotion")
    void doesNotCountOpponentsPermanentsForDevotion() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        addBlackPermanents(4);
        harness.addToBattlefield(player2, new KederektParasite());

        assertThat(gqs.isCreature(gd, athreos)).isFalse();
    }

    @Test
    @DisplayName("The end step ability can't target Athreos even while it is a creature")
    void endStepTargetChoicesExcludeAthreosEvenWhenItIsACreature() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        addBlackPermanents(5);
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        PendingInteraction.PermanentChoice choice = (PendingInteraction.PermanentChoice) gd.interaction.activeInteraction();
        assertThat(choice.validPermanentIds()).contains(hart.getId()).doesNotContain(athreos.getId());
        harness.handlePermanentChosen(player1, hart.getId());
        harness.passBothPriorities();
        assertThat(hart.getCounterCount(CounterType.COIN)).isEqualTo(1);
        assertThat(athreos.getCounterCount(CounterType.COIN)).isZero();
    }

    @Test
    @DisplayName("A target that dies before the end step ability resolves gets no coin counter and isn't returned")
    void doesNotPutCoinCounterOnTargetThatLeftBeforeResolution() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
        harness.handlePermanentChosen(player1, hart.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, hart));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Burnished Hart");
        harness.assertNotOnBattlefield(player1, "Burnished Hart");
        assertThat(hart.getCounterCount(CounterType.COIN)).isZero();
    }

    @Test
    @DisplayName("A token with a coin counter that dies triggers the ability but doesn't return")
    void tokenWithACoinCounterTriggersButDoesNotReturn() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        harness.setHand(player1, List.of(new OmenOfTheSun(), new InfernalGrasp()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castEnchantment(player1, 0);
        resolveAllTriggers();
        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).toList();
        assertThat(tokens).hasSize(2);
        tokens.getFirst().setCounterCount(CounterType.COIN, 1);

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player1, 0, tokens.getFirst().getId());
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()).toList()).containsExactly(tokens.getLast());
    }

    @Test
    @DisplayName("A creature with a coin counter that is exiled and immediately returned stays with its owner")
    void doesNotMoveACreatureThatAlreadyReturnedFromExile() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        hart.setCounterCount(CounterType.COIN, 1);
        harness.setHand(player1, List.of(new FlickerOfFate()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, hart.getId());
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Burnished Hart");
        Permanent returned = findPermanent(player2, "Burnished Hart");
        assertThat(returned.getId()).isNotEqualTo(hart.getId());
        assertThat(returned.getCounterCount(CounterType.COIN)).isZero();
    }

    @Test
    @DisplayName("A creature with a coin counter exiled at the same time as Athreos is returned")
    void returnsACreatureExiledAtTheSameTimeAsAthreos() {
        Permanent athreos = harness.addToBattlefieldAndReturn(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        hart.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removeTogether(gd, List.of(athreos, hart), () -> {
            harness.getPermanentRemovalService().removePermanentToExile(gd, athreos);
            harness.getPermanentRemovalService().removePermanentToExile(gd, hart);
        }));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Burnished Hart");
        assertThat(gd.findExiledCard(hart.getCard().getId())).isNull();
        assertThat(gd.findExiledCard(athreos.getCard().getId())).isNotNull();
    }

    private void addBlackPermanents(int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, new KederektParasite());
        }
    }

    @Test
    @DisplayName("A countered creature exiled face down returns face up under its controller's control")
    void returnsACreatureExiledFaceDownFaceUp() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        TheForetoldSoldier card = new TheForetoldSoldier();
        card.setOwnerId(player2.getId());
        Permanent soldier = addCreatureReady(player2, card);
        soldier.setCounterCount(CounterType.COIN, 1);
        soldier.setAttacking(true);

        resolveCombat(player2);
        resolveAllTriggers();

        assertThat(gd.findExiledCard(card.getId())).isNull();
        Permanent returned = findPermanent(player1, "The Foretold Soldier");
        assertThat(returned.isFaceDown()).isFalse();
    }

    @Test
    @DisplayName("A creature that died and was then exiled from the graveyard in the same event is not followed")
    void doesNotFollowADeadCreatureToItsSecondZone() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent hart = harness.addToBattlefieldAndReturn(player2, new BurnishedHart());
        Card card = hart.getCard();
        hart.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> {
            gd.rulesEvents.beginBatch();
            try {
                harness.getPermanentRemovalService().removePermanentToGraveyard(gd, hart);
                harness.getPermanentRemovalService().removeCardFromGraveyardById(gd, card.getId());
                gd.addToExile(player2.getId(), card);
            } finally {
                gd.rulesEvents.endBatch();
            }
        });
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        harness.assertNotOnBattlefield(player1, "Burnished Hart");
    }

    @Test
    @DisplayName("An instant card that was a face-down creature stays where it went")
    void doesNotReturnAnInstantThatWasAFaceDownCreature() {
        harness.addToBattlefield(player1, new AthreosShroudVeiled());
        Permanent manifested = harness.addToBattlefieldAndReturn(player2, new InfernalGrasp());
        manifested.setFaceDown(2, 2, java.util.Set.of(CardType.CREATURE), java.util.Set.of());
        manifested.setCounterCount(CounterType.COIN, 1);

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, manifested));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Infernal Grasp");
        harness.assertInGraveyard(player2, "Infernal Grasp");
    }
}
