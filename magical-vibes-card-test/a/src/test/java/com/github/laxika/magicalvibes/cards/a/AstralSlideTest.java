package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Blackmail;
import com.github.laxika.magicalvibes.cards.d.Demystify;
import com.github.laxika.magicalvibes.cards.e.ElvishWarrior;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.f.ForgottenCave;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AstralSlide.class, Blackmail.class, Demystify.class, ElvishWarrior.class, ExaltedAngel.class,
        ForgottenCave.class})
class AstralSlideTest extends BaseCardTest {

    @Test
    @DisplayName("Cycling a card offers to exile a target creature and returns it at the next end step")
    void cyclingExilesAndReturnsTargetCreature() {
        harness.addToBattlefield(player1, new AstralSlide());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.setHand(player1, List.of(new ForgottenCave()));
        harness.setLibrary(player1, List.of(new ElvishWarrior()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID targetId = harness.getPermanentId(player2, "Elvish Warrior");
        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Elvish Warrior"));
        assertThat(DelayedPermanentMoves.waitingExileReturns(gd)).hasSize(1);

        resolveAllTriggers();
        advanceToEndStep(player1);
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Elvish Warrior");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(card -> card.getName().equals("Elvish Warrior"));
    }

    @Test
    @DisplayName("Cycling by an opponent also triggers Astral Slide")
    void opponentCyclingTriggersSlide() {
        harness.addToBattlefield(player1, new AstralSlide());
        harness.addToBattlefield(player1, new ElvishWarrior());
        harness.setHand(player2, List.of(new ForgottenCave()));
        harness.setLibrary(player2, List.of(new ElvishWarrior()));
        harness.addMana(player2, ManaColor.RED, 1);

        UUID targetId = harness.getPermanentId(player1, "Elvish Warrior");
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.activateHandAbility(player2, 0, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Elvish Warrior"));
    }

    @Test
    @DisplayName("Declining the may ability leaves the target creature on the battlefield")
    void decliningMayAbilityLeavesTargetCreature() {
        harness.addToBattlefield(player1, new AstralSlide());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.setHand(player1, List.of(new ForgottenCave()));
        harness.setLibrary(player1, List.of(new ElvishWarrior()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Elvish Warrior"));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertOnBattlefield(player2, "Elvish Warrior");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .noneMatch(card -> card.getName().equals("Elvish Warrior"));
        assertThat(DelayedPermanentMoves.waitingExileReturns(gd)).isEmpty();
    }

    @Test
    @DisplayName("The trigger cannot target a noncreature permanent")
    void triggerCannotTargetNoncreature() {
        harness.addToBattlefield(player1, new AstralSlide());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.setHand(player1, List.of(new ForgottenCave()));
        harness.setLibrary(player1, List.of(new ElvishWarrior()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID nonCreatureId = harness.getPermanentId(player1, "Astral Slide");
        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, nonCreatureId))
                .isInstanceOf(IllegalStateException.class);

        UUID creatureId = harness.getPermanentId(player2, "Elvish Warrior");
        harness.handlePermanentChosen(player1, creatureId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("An ordinary discard does not trigger Astral Slide")
    void ordinaryDiscardDoesNotTriggerSlide() {
        harness.addToBattlefield(player1, new AstralSlide());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.setHand(player1, List.of(new Blackmail()));
        harness.setHand(player2, List.of(new ElvishWarrior(), new ElvishWarrior(), new ElvishWarrior()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player2, "Elvish Warrior");
    }

    @Test
    @DisplayName("The delayed return uses the stack and allows responses at the end step")
    void delayedReturnUsesStack() {
        harness.addToBattlefield(player1, new AstralSlide());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.setHand(player1, List.of(new ForgottenCave()));
        harness.setLibrary(player1, List.of(new ElvishWarrior()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID targetId = harness.getPermanentId(player2, "Elvish Warrior");
        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, targetId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        advanceToEndStep(player1);

        harness.assertNotOnBattlefield(player2, "Elvish Warrior");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Elvish Warrior"));
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());

        resolveAllTriggers();
        harness.assertOnBattlefield(player2, "Elvish Warrior");
    }

    @Test
    @DisplayName("Cycling during the end step postpones return until the following end step")
    void cyclingDuringEndStepReturnsAtFollowingEndStep() {
        harness.addToBattlefield(player1, new AstralSlide());
        harness.addToBattlefield(player2, new ElvishWarrior());
        harness.setHand(player1, List.of(new ForgottenCave()));
        harness.setLibrary(player1, List.of(new ElvishWarrior()));
        harness.setLibrary(player2, List.of(new ElvishWarrior(), new ElvishWarrior()));
        advanceToEndStep(player1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Elvish Warrior"));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Elvish Warrior");
        harness.passUntil(player2, TurnStep.END_STEP);
        resolveAllTriggers();
        harness.assertOnBattlefield(player2, "Elvish Warrior");
    }

    @Test
    @DisplayName("A creature controlled by another player returns under its owner's control")
    void stolenCreatureReturnsToOwner() {
        harness.addToBattlefield(player1, new AstralSlide());
        Permanent stolen = harness.addToBattlefieldAndReturn(player2, new ElvishWarrior());
        setOwnerAndController(stolen, player2, player1);

        cycleAndTarget(stolen);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player1, "Elvish Warrior");

        advanceToEndStep(player1);
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Elvish Warrior");
        harness.assertNotOnBattlefield(player1, "Elvish Warrior");
    }

    @Test
    @CardUsed({AstralSlide.class, ElvishWarrior.class, ExaltedAngel.class, ForgottenCave.class})
    @DisplayName("A face-down creature returns to the battlefield face up")
    void faceDownCreatureReturnsFaceUp() {
        harness.addToBattlefield(player1, new AstralSlide());
        Permanent hidden = faceDown(player1, new ExaltedAngel());

        cycleAndTarget(hidden);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(hidden);

        advanceToEndStep(player1);
        resolveAllTriggers();

        Permanent returned = findPermanent(player1, "Exalted Angel");
        assertThat(returned.getId()).isNotEqualTo(hidden.getId());
        assertThat(returned.isFaceDown()).isFalse();
    }

    @Test
    @CardUsed({AstralSlide.class, Demystify.class, ElvishWarrior.class, ForgottenCave.class})
    @DisplayName("Destroying Astral Slide in response stops neither the exile nor the return")
    void triggerResolvesAfterSlideIsDestroyed() {
        Permanent slide = harness.addToBattlefieldAndReturn(player1, new AstralSlide());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ElvishWarrior());

        cycleAndTarget(creature);
        harness.setHand(player1, List.of(new Demystify()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.ensurePriority(player1);
        harness.castAndResolveInstant(player1, 0, slide.getId());
        harness.assertInGraveyard(player1, "Astral Slide");

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player2, "Elvish Warrior");

        advanceToEndStep(player1);
        resolveAllTriggers();
        harness.assertOnBattlefield(player2, "Elvish Warrior");
    }

    /** Player 1 cycles Forgotten Cave and targets {@code creature} with the Astral Slide trigger, left on the stack. */
    private void cycleAndTarget(Permanent creature) {
        harness.setHand(player1, List.of(new ForgottenCave()));
        harness.setLibrary(player1, List.of(new ElvishWarrior()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(activePlayer, TurnStep.END_STEP);
    }
}
