package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;

import com.github.laxika.magicalvibes.cards.h.HyenaPack;
import com.github.laxika.magicalvibes.cards.l.LayClaim;
import com.github.laxika.magicalvibes.cards.m.MagmaSpray;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AhnCropCrasher.class, HyenaPack.class, LayClaim.class, MagmaSpray.class})
class AhnCropCrasherTest extends BaseCardTest {

    @Test
    @DisplayName("Exert is chosen while declaring attackers, before selecting a trigger target")
    void exertChoicePrecedesTargetSelection() {
        addReadyCrasher(player1);
        addCreatureReady(player2, new HyenaPack());

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Exerting makes the target creature unable to block and skips the crasher's next untap")
    void exertMakesTargetUnableToBlock() {
        Permanent crasher = addReadyCrasher(player1);
        Permanent bears = addCreatureReady(player2, new HyenaPack());

        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(gd.hasFloatingEffectOnPermanent(bears.getId(), CantBlockEffect.class)).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, crasher.getId())).isGreaterThan(0);
    }

    @Test
    @DisplayName("Declining exert leaves the target able to block and does not skip untap")
    void decliningExertDoesNothing() {
        Permanent crasher = addReadyCrasher(player1);
        Permanent bears = addCreatureReady(player2, new HyenaPack());

        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.hasFloatingEffectOnPermanent(bears.getId(), CantBlockEffect.class)).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, crasher.getId())).isZero();
    }

    @Test
    @DisplayName("Exert skips only the next untap step")
    void exertSkipsExactlyOneUntapStep() {
        Permanent crasher = addReadyCrasher(player1);
        Permanent target = addCreatureReady(player2, new HyenaPack());

        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.performUntapStep(player1);
        assertThat(crasher.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(crasher.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An exerted creature can untap during a different controller's untap step")
    void exertDoesNotSkipNewControllersUntapStep() {
        Permanent crasher = addReadyCrasher(player1);
        Permanent target = addCreatureReady(player2, new HyenaPack());

        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new LayClaim()));
        harness.addMana(player2, ManaColor.BLUE, 7);
        harness.castEnchantment(player2, 0, crasher.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(crasher);
        harness.performUntapStep(player2);

        assertThat(crasher.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Exerting puts only the targeted reflexive ability on the stack")
    void exertPutsSingleReflexiveAbilityOnStack() {
        Permanent crasher = addReadyCrasher(player1);
        Permanent target = addCreatureReady(player2, new HyenaPack());

        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);

        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, crasher.getId())).isGreaterThan(0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

        harness.handlePermanentChosen(player1, target.getId());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getTargetId()).isEqualTo(target.getId()));
    }

    @Test
    @DisplayName("The target can't be declared as a blocker, but another creature can")
    void onlyTargetIsUnableToBlock() {
        addReadyCrasher(player1);
        Permanent target = addCreatureReady(player2, new HyenaPack());
        Permanent other = addCreatureReady(player2, new HyenaPack());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMayAbilityChosen(player1, true);
            harness.handlePermanentChosen(player1, target.getId());
            harness.passBothPriorities();
        });
        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))))
                .isInstanceOf(IllegalStateException.class);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(1, 0)));
        assertThat(target.isBlocking()).isFalse();
        assertThat(other.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("The blocking restriction ends with the turn")
    void blockingRestrictionExpires() {
        addReadyCrasher(player1);
        Permanent target = addCreatureReady(player2, new HyenaPack());

        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), CantBlockEffect.class)).isTrue();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), CantBlockEffect.class)).isFalse();
    }

    @Test
    @DisplayName("The ability can target the exerted crasher itself")
    void canTargetItself() {
        Permanent crasher = addReadyCrasher(player1);
        Permanent opposing = addCreatureReady(player2, new HyenaPack());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMayAbilityChosen(player1, true);
            harness.handlePermanentChosen(player1, crasher.getId());
            harness.passBothPriorities();
        });

        assertThat(gd.hasFloatingEffectOnPermanent(crasher.getId(), CantBlockEffect.class)).isTrue();
        assertThat(gd.hasFloatingEffectOnPermanent(opposing.getId(), CantBlockEffect.class)).isFalse();
    }

    @Test
    @DisplayName("Exert expires during the next untap step even if the crasher is already untapped")
    void exertExpiresWhileUntapped() {
        Permanent crasher = addReadyCrasher(player1);
        Permanent target = addCreatureReady(player2, new HyenaPack());

        declareAttackers(List.of(0));
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        crasher.untap();

        harness.performUntapStep(player1);

        assertThat(crasher.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, crasher.getId())).isZero();
    }

    @Test
    @DisplayName("The target still can't block if the crasher leaves the battlefield in response")
    void abilityResolvesWithoutItsSource() {
        Permanent crasher = addReadyCrasher(player1);
        Permanent target = addCreatureReady(player2, new HyenaPack());
        harness.setHand(player1, List.of(new MagmaSpray()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            harness.handleMayAbilityChosen(player1, true);
            harness.handlePermanentChosen(player1, target.getId());
            harness.addMana(player1, ManaColor.RED, 1);
            harness.castInstant(player1, 0, crasher.getId());
            harness.passBothPriorities();
            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(crasher);
            assertThat(gd.stack).hasSize(1);
            harness.passBothPriorities();
        });

        assertThat(gd.hasFloatingEffectOnPermanent(target.getId(), CantBlockEffect.class)).isTrue();
    }

    private Permanent addReadyCrasher(Player player) {
        return addCreatureReady(player, new AhnCropCrasher());
    }
}
