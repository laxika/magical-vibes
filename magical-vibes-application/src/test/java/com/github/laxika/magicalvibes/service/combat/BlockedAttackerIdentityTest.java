package com.github.laxika.magicalvibes.service.combat;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KnightOfDusk;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.model.PermanentView;
import com.github.laxika.magicalvibes.service.DamagePreventionService;
import com.github.laxika.magicalvibes.service.GameViewProjectionFactory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A creature blocks the attacker it was declared to block, wherever that attacker is among its controller's permanents:
 * once it has left the battlefield, another attacker that moved into its place is not blocked (CR 506.4, 509.1h).
 */
@CardUsed({GrizzlyBears.class, KnightOfDusk.class, Ornithopter.class})
class BlockedAttackerIdentityTest extends BaseCardTest {

    @Test
    @DisplayName("CR 510.1b: an unblocked attacker deals its damage to the player after the blocked one before it died")
    void unblockedAttackerDealsDamageToThePlayer() {
        Permanent blocked = addCreatureReady(player1, new GrizzlyBears());
        Permanent unblocked = addCreatureReady(player1, new GrizzlyBears());
        Permanent blocker = blockFirstOfBothAttackers();
        dies(blocked);

        harness.inMutationScope(() -> bean(CombatService.class).resolveCombatDamage(gd));

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(unblocked);
        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(blocker);
    }

    @Test
    @DisplayName("Prevention for unblocked creatures covers an attacker that moved into the dead blocked attacker's place")
    void preventionSeesTheAttackerAsUnblocked() {
        Permanent blocked = addCreatureReady(player1, new GrizzlyBears());
        Permanent unblocked = addCreatureReady(player1, new GrizzlyBears());
        blockFirstOfBothAttackers();
        DamagePreventionService prevention = bean(DamagePreventionService.class);
        assertThat(prevention.isUnblockedCreatureSource(gd, blocked.getId())).isFalse();
        dies(blocked);

        assertThat(prevention.isUnblockedCreatureSource(gd, unblocked.getId())).isTrue();
    }

    @Test
    @DisplayName("\"Target creature blocking this creature\" still offers its blocker after the source moved up among the permanents")
    void blockerOfTheSourceIsOffered() {
        Permanent bystander = addCreatureReady(player1, new Ornithopter());
        Permanent knight = addCreatureReady(player1, new KnightOfDusk());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        declareAttackersAndPrepareBlockers(List.of(1));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))));
        assertThat(targetsOf(knight)).containsExactly(blocker.getId());
        dies(bystander);

        assertThat(targetsOf(knight)).containsExactly(blocker.getId());
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.activateAbility(player1, 0, null, blocker.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("\"Target creature blocking this creature\" doesn't offer the blocker of a dead attacker")
    void blockerOfDeadAttackerIsNotOffered() {
        Permanent blocked = addCreatureReady(player1, new GrizzlyBears());
        Permanent knight = addCreatureReady(player1, new KnightOfDusk());
        blockFirstOfBothAttackers();
        dies(blocked);

        assertThat(targetsOf(knight)).isEmpty();
    }

    @Test
    @DisplayName("\"Target creature blocking this creature\" can't be activated for the blocker of a dead attacker")
    void blockerOfDeadAttackerIsNoLegalTarget() {
        Permanent blocked = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new KnightOfDusk());
        Permanent blocker = blockFirstOfBothAttackers();
        dies(blocked);
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, blocker.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("blocking this creature");
    }

    @Test
    @DisplayName("The view names the blocked attacker's current position, and none once that attacker is gone")
    void viewShowsCurrentPositionOfTheBlockedAttacker() {
        Permanent bystander = addCreatureReady(player1, new Ornithopter());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        declareAttackersAndPrepareBlockers(List.of(1, 2));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))));
        assertThat(blockerView().blockingTargets()).containsExactly(1);

        dies(bystander);
        assertThat(blockerView().blockingTargets()).containsExactly(0);

        dies(attacker);
        assertThat(blockerView().blocking()).isTrue();
        assertThat(blockerView().blockingTargets()).isEmpty();
    }

    /** Both creatures of player1 attack, and a new creature of player2 blocks the first of them. */
    private Permanent blockFirstOfBothAttackers() {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        declareAttackersAndPrepareBlockers(List.of(0, 1));
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS,
                () -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0))));
        assertThat(gd.currentStep).isEqualTo(TurnStep.DECLARE_BLOCKERS);
        return blocker;
    }

    private void dies(Permanent permanent) {
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, permanent));
    }

    private List<java.util.UUID> targetsOf(Permanent source) {
        Card card = source.getCard();
        return harness.getValidTargetService().computeValidTargetsForAbility(gd, card,
                card.getActivatedAbilities().getFirst(), player1.getId(),
                gd.playerBattlefields.get(player1.getId()).indexOf(source)).validPermanentIds();
    }

    private PermanentView blockerView() {
        return bean(GameViewProjectionFactory.class).createGameStateMessages(gd, List.of(), List.of(player1.getId()))
                .get(player1.getId()).battlefields().get(gd.orderedPlayerIds.indexOf(player2.getId())).getFirst();
    }

    private static <T> T bean(Class<T> type) {
        return GameTestEngineContext.get().getBean(type);
    }
}
