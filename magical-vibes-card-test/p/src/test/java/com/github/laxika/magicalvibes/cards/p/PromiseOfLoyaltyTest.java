package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.t.Tatterkite;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FailOnLegacyDepartureFallback;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({PromiseOfLoyalty.class, GrizzlyBears.class, ChandraNalaar.class})
class PromiseOfLoyaltyTest extends BaseCardTest {

    @Test
    @DisplayName("Each player keeps one creature, puts a vow counter on it, and sacrifices the rest")
    void keepsOneCreaturePerPlayer() {
        Permanent ownKept = addCreatureReady(player1, new GrizzlyBears());
        Permanent ownSacrificed = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingKept = addCreatureReady(player2, new GrizzlyBears());
        Permanent opposingSacrificed = addCreatureReady(player2, new GrizzlyBears());

        cast();
        harness.handlePermanentChosen(player1, ownKept.getId());
        harness.handlePermanentChosen(player2, opposingKept.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(ownKept);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(opposingKept);
        assertThat(ownKept.getCounterCount(CounterType.VOW)).isEqualTo(1);
        assertThat(opposingKept.getCounterCount(CounterType.VOW)).isEqualTo(1);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ownSacrificed.getCard());
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(opposingSacrificed.getCard());
    }

    @Test
    @DisplayName("A kept creature cannot attack the spell's controller")
    void keptCreatureCannotAttackController() {
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());

        cast();

        assertThat(opposingCreature.getCounterCount(CounterType.VOW)).isEqualTo(1);
        assertThatThrownBy(() -> declareAttackers(player2, List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A kept creature cannot attack the controller's planeswalker")
    void keptCreatureCannotAttackControllerPlaneswalker() {
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player1, new ChandraNalaar());
        planeswalker.setCounterCount(CounterType.LOYALTY, 6);

        cast();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        assertThatThrownBy(() -> gs.declareAttackers(gd, player2, List.of(0),
                Map.of(0, planeswalker.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(opposingCreature.getCounterCount(CounterType.VOW)).isEqualTo(1);
    }

    @Test
    @DisplayName("Moving a vow counter to an unchosen creature does not restrict it")
    void movedVowCounterDoesNotRestrictNewBearer() {
        Permanent chosen = addCreatureReady(player2, new GrizzlyBears());
        cast();
        Permanent newBearer = addCreatureReady(player2, new GrizzlyBears());

        chosen.setCounterCount(CounterType.VOW, 0);
        newBearer.setCounterCount(CounterType.VOW, 1);

        declareAttackers(player2, List.of(1));
        assertThat(newBearer.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Removing the last vow counter allows the chosen creature to attack")
    void removingVowCounterEndsRestriction() {
        Permanent chosen = addCreatureReady(player2, new GrizzlyBears());
        cast();
        chosen.setCounterCount(CounterType.VOW, 0);

        declareAttackers(player2, List.of(0));
        assertThat(chosen.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An ended restriction does not restart when a vow counter returns")
    void restoringVowCounterDoesNotRestartRestriction() {
        Permanent chosen = addCreatureReady(player2, new GrizzlyBears());
        cast();
        chosen.setCounterCount(CounterType.VOW, 0);
        chosen.setCounterCount(CounterType.VOW, 1);

        declareAttackers(player2, List.of(0));
        assertThat(chosen.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A kept creature still can't attack the caster after another player gains control of it")
    void promiseFollowsTheCreatureAcrossAControlChange() {
        Permanent ownKept = addCreatureReady(player1, new GrizzlyBears());
        cast();

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(CreatureControlService.class)
                .applyControlEffect(gd, player2.getId(), ownKept, new GainControlOfTargetEffect(Duration.PERMANENT),
                        Duration.PERMANENT, null, "Test setup"));
        ownKept.setSummoningSick(false);

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(ownKept);
        assertThatThrownBy(() -> declareAttackers(player2, List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed(Tatterkite.class)
    @DisplayName("A player must put the vow counter on a creature that can have one, so one that can't is sacrificed")
    void creatureThatCantHaveTheCounterIsNotKept() {
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        Permanent tatterkite = addCreatureReady(player2, new Tatterkite());

        cast();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(bears);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(tatterkite.getCard());
        assertThat(bears.getCounterCount(CounterType.VOW)).isEqualTo(1);
    }

    @Test
    @DisplayName("A second caster gains their own protection from chosen creatures")
    void secondCasterAlsoReceivesProtection() {
        addCreatureReady(player1, new GrizzlyBears());
        cast();

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new PromiseOfLoyalty()));
        harness.addMana(player2, ManaColor.WHITE, 5);
        harness.castAndResolveSorcery(player2, 0, 0);

        assertThatThrownBy(() -> declareAttackers(player1, List.of(0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A creature with an old vow counter is sacrificed unless chosen again")
    void oldVowCounterDoesNotSaveUnchosenCreature() {
        Permanent oldBearer = addCreatureReady(player2, new GrizzlyBears());
        oldBearer.setCounterCount(CounterType.VOW, 1);
        Permanent chosen = addCreatureReady(player2, new GrizzlyBears());

        cast();
        harness.handlePermanentChosen(player2, chosen.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(chosen);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(oldBearer.getCard());
        assertThat(chosen.getCounterCount(CounterType.VOW)).isEqualTo(1);
    }

    @Test
    @DisplayName("The spell resolves when neither player controls a creature")
    void resolvesWithEmptyBattlefields() {
        cast();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Promise of Loyalty");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }
    @Test
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class})
    @FailOnLegacyDepartureFallback
    @DisplayName("The sacrificed creature's death replacement is asked after the vow counters and before it leaves")
    void asksTheDeathReplacementAfterTheVowCountersBeforeTheSacrifice() {
        Permanent kalitas = addCreatureReady(player1, new KalitasTraitorOfGhet());
        Permanent kept = addCreatureReady(player2, new GrizzlyBears());
        Permanent zombie = addCreatureReady(player2, new GravebaneZombie());

        cast();
        harness.handlePermanentChosen(player2, kept.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
        assertThat(kalitas.getCounterCount(CounterType.VOW)).isEqualTo(1);
        assertThat(kept.getCounterCount(CounterType.VOW)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(kept, zombie);

        harness.handleListChoice(player2, "Put it into its owner's library");

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(kept);
        assertThat(gd.playerDecks.get(player2.getId()).getFirst().getId()).isEqualTo(zombie.getCard().getId());
        assertThat(kept.getCounterCount(CounterType.VOW)).isEqualTo(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void cast() {
        harness.setHand(player1, List.of(new PromiseOfLoyalty()));
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

}
