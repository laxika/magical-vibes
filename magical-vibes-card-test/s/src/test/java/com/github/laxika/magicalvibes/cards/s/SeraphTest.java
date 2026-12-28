package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.d.DarkBanishing;
import com.github.laxika.magicalvibes.cards.f.FolkOfThePines;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.r.RaiseDead;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;

@CardUsed({Seraph.class, BalduvianBears.class, DarkBanishing.class, FolkOfThePines.class,
        GiantGrowth.class, Shyft.class, RaiseDead.class, GrizzlyBears.class, Pacifism.class, SoulSummons.class})
class SeraphTest extends BaseCardTest {

    /** Seraph blocks and kills a Balduvian Bears in combat, leaving the trigger resolved. */
    private void seraphKillsBearsInCombat() {
        addCreatureReady(player1, new Seraph());
        addCreatureReady(player2, new BalduvianBears());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(player2, TurnStep.END_STEP);
        resolveAllTriggers();
    }

    private void seraphAndShyftDieInCombat() {
        addCreatureReady(player1, new Seraph());
        addCreatureReady(player2, new Shyft());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(player2, TurnStep.END_STEP);
        resolveAllTriggers();
    }

    /**
     * Player 1 manifests a Pacifism and attacks with it into player 2's Seraph, which kills it; the Pacifism card goes
     * to player 1's graveyard. Player 1 also controls a Grizzly Bears. Advances to the end step and resolves the
     * delayed return.
     */
    private Permanent seraphKillsManifestedPacifismAndReturnResolves() {
        Permanent seraph = addCreatureReady(player2, new Seraph());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Pacifism()));
        harness.castFromHand(player1, new SoulSummons(), "{1}{W}");
        harness.passBothPriorities();
        Permanent manifested = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(Permanent::isFaceDown).findFirst().orElseThrow();
        manifested.setSummoningSick(false);

        int attackerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(manifested);
        declareAttackersAndPrepareBlockers(player1, List.of(attackerIndex));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(seraph), attackerIndex)));
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.assertInGraveyard(player1, "Pacifism");
        harness.passBothPriorities();
        return bears;
    }

    @Test
    @DisplayName("A returned Aura card is attached to what Seraph's controller chooses as it enters (CR 303.4f)")
    void returnedAuraChoosesWhatItEnchants() {
        Permanent bears = seraphKillsManifestedPacifismAndReturnResolves();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player2, bears.getId());

        Permanent returned = findPermanent(player2, "Pacifism");
        assertThat(returned.getAttachedTo()).isEqualTo(bears.getId());
        harness.assertNotInGraveyard(player1, "Pacifism");
    }

    @Test
    @DisplayName("A returned Aura is sacrificed when its controller loses control of Seraph")
    void returnedAuraIsSacrificedOnControlLoss() {
        Permanent bears = seraphKillsManifestedPacifismAndReturnResolves();
        harness.handlePermanentChosen(player2, bears.getId());
        harness.assertOnBattlefield(player2, "Pacifism");

        Permanent seraph = findPermanent(player2, "Seraph");
        gd.playerBattlefields.get(player2.getId()).remove(seraph);
        gd.playerBattlefields.get(player1.getId()).add(seraph);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Pacifism");
        harness.assertInGraveyard(player1, "Pacifism");
    }

    @Test
    @DisplayName("A creature Seraph kills returns under Seraph's controller at the next end step")
    void returnsDamagedCreatureUnderControlAtEndStep() {
        seraphKillsBearsInCombat();

        harness.assertOnBattlefield(player1, "Balduvian Bears");
        harness.assertNotInGraveyard(player2, "Balduvian Bears");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP)).isEmpty();
    }

    @Test
    @DisplayName("Seraph returns a creature that dies at the same time as Seraph")
    void returnsShyftWhenSeraphDiesAtTheSameTime() {
        seraphAndShyftDieInCombat();

        harness.assertInGraveyard(player1, "Seraph");
        harness.assertOnBattlefield(player1, "Shyft");
    }

    @Test
    @DisplayName("A creature Seraph did not damage does not return when it dies")
    void noReturnForUndamagedCreature() {
        harness.addToBattlefield(player1, new Seraph());
        Permanent bears = addCreatureReady(player2, new BalduvianBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new DarkBanishing()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        harness.assertInGraveyard(player2, "Balduvian Bears");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.END_STEP)).isEmpty();

        harness.passUntil(player1, TurnStep.END_STEP);
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("A creature Seraph damages earlier in the turn returns when it dies later")
    void returnsCreatureDamagedEarlierInTurnWhenItDiesLater() {
        addCreatureReady(player1, new Seraph());
        Permanent folk = addCreatureReady(player2, new FolkOfThePines());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(player2, TurnStep.END_OF_COMBAT);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(folk);

        harness.setHand(player2, List.of(new DarkBanishing()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.castInstant(player2, 0, folk.getId());
        harness.passUntil(player2, TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Folk of the Pines");
        harness.assertNotInGraveyard(player2, "Folk of the Pines");
    }

    @Test
    @DisplayName("Losing control of Seraph makes its controller sacrifice the returned creature")
    void sacrificesReturnedCreatureOnControlLoss() {
        seraphKillsBearsInCombat();

        harness.assertOnBattlefield(player1, "Balduvian Bears");

        Permanent seraph = findPermanent(player1, "Seraph");
        gd.playerBattlefields.get(player1.getId()).remove(seraph);
        gd.playerBattlefields.get(player2.getId()).add(seraph);

        Permanent returnedBears = findPermanent(player1, "Balduvian Bears");
        harness.setHand(player2, List.of(new GiantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player2, 0, returnedBears.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("Changing Seraph's controller before return does not sacrifice the returned creature immediately")
    void changingControlBeforeReturnDoesNotSacrificeReturnedCreatureImmediately() {
        addCreatureReady(player1, new Seraph());
        addCreatureReady(player2, new BalduvianBears());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(player2, TurnStep.END_OF_COMBAT);
        harness.passUntil(player2, TurnStep.POSTCOMBAT_MAIN);

        Permanent seraph = findPermanent(player1, "Seraph");
        gd.playerBattlefields.get(player1.getId()).remove(seraph);
        gd.playerBattlefields.get(player2.getId()).add(seraph);

        harness.passUntil(player2, TurnStep.END_STEP);
        resolveAllTriggers();
        harness.runStateBasedActions();
        harness.assertOnBattlefield(player1, "Balduvian Bears");

        gd.playerBattlefields.get(player2.getId()).remove(seraph);
        gd.playerBattlefields.get(player1.getId()).add(seraph);
        harness.runStateBasedActions();
        harness.assertOnBattlefield(player1, "Balduvian Bears");

        gd.playerBattlefields.get(player1.getId()).remove(seraph);
        gd.playerBattlefields.get(player2.getId()).add(seraph);
        harness.runStateBasedActions();
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("The return waits for the end-step trigger to resolve")
    void returnWaitsForEndStepTriggerToResolve() {
        addCreatureReady(player1, new Seraph());
        addCreatureReady(player2, new BalduvianBears());
        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(player2, TurnStep.POSTCOMBAT_MAIN);
        resolveAllTriggers();

        harness.passUntil(player2, TurnStep.END_STEP);

        harness.assertInGraveyard(player2, "Balduvian Bears");
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        assertThat(gd.stack).isNotEmpty();
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Balduvian Bears");
    }

    @Test
    @DisplayName("The control-loss sacrifice uses the stack")
    void controlLossSacrificeUsesTheStack() {
        seraphKillsBearsInCombat();
        Permanent seraph = findPermanent(player1, "Seraph");
        gd.playerBattlefields.get(player1.getId()).remove(seraph);
        gd.playerBattlefields.get(player2.getId()).add(seraph);

        harness.runStateBasedActions();

        harness.assertOnBattlefield(player1, "Balduvian Bears");
        assertThat(gd.stack).isNotEmpty();
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("Seraph leaving the battlefield after the return sacrifices the returned creature")
    void losingSeraphAfterReturnSacrificesTheReturnedCreature() {
        seraphKillsBearsInCombat();
        Permanent seraph = findPermanent(player1, "Seraph");
        harness.setHand(player2, List.of(new DarkBanishing()));
        harness.addMana(player2, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player2, 0, seraph.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Seraph");
        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("A returned creature another player now controls is not sacrificed")
    void anotherPlayersControlLossDoesNotSacrificeTheReturnedCreature() {
        seraphKillsBearsInCombat();
        Permanent seraph = findPermanent(player1, "Seraph");
        Permanent bears = findPermanent(player1, "Balduvian Bears");
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(CreatureControlService.class)
                .applyControlEffect(gd, player2.getId(), bears,
                        new GainControlOfTargetEffect(Duration.PERMANENT),
                        Duration.PERMANENT, null, "Test setup"));
        gd.playerBattlefields.get(player1.getId()).remove(seraph);
        gd.playerBattlefields.get(player2.getId()).add(seraph);
        harness.runStateBasedActions();
        resolveAllTriggers();
        harness.assertOnBattlefield(player2, "Balduvian Bears");

        gd.playerBattlefields.get(player2.getId()).remove(seraph);
        gd.playerBattlefields.get(player1.getId()).add(seraph);
        harness.runStateBasedActions();
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Balduvian Bears");
    }

    @Test
    @DisplayName("A card that left the graveyard and went back is not returned")
    void doesNotReturnCardThatLeftAndReenteredTheGraveyard() {
        addCreatureReady(player1, new Seraph());
        Permanent bears = addCreatureReady(player2, new BalduvianBears());
        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        harness.passUntil(player2, TurnStep.POSTCOMBAT_MAIN);
        resolveAllTriggers();

        harness.setHand(player2, List.of(new RaiseDead()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.castAndResolveSorcery(player2, 0, bears.getCard().getId());
        harness.assertInHand(player2, "Balduvian Bears");
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castCreature(player2, 0);
        resolveAllTriggers();
        Permanent returned = findPermanent(player2, "Balduvian Bears");
        harness.setHand(player2, List.of(new DarkBanishing()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player2, 0, returned.getId());
        resolveAllTriggers();

        harness.passUntil(player2, TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Balduvian Bears");
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }
}
