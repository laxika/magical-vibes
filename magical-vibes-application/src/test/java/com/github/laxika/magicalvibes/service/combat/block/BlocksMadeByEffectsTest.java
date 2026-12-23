package com.github.laxika.magicalvibes.service.combat.block;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.b.BenalishCavalry;
import com.github.laxika.magicalvibes.cards.b.BerserkMurlodont;
import com.github.laxika.magicalvibes.cards.b.BigSpender;
import com.github.laxika.magicalvibes.cards.c.ChubToad;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HedronBlade;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.InfiltrationLens;
import com.github.laxika.magicalvibes.cards.i.InvasionOfZendikar;
import com.github.laxika.magicalvibes.cards.l.LairwatchGiant;
import com.github.laxika.magicalvibes.cards.n.NoQuarter;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.ScatheZombies;
import com.github.laxika.magicalvibes.cards.s.SerraInquisitors;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Spec for the blocks {@link CombatBlockService} makes outside the declaration: a creature an effect makes block, one
 * that enters the battlefield blocking and an attacker an effect makes blocked, with the abilities each triggers.
 */
@CardUsed({GrizzlyBears.class, HillGiant.class, ScatheZombies.class, Ornithopter.class, ChubToad.class})
class BlocksMadeByEffectsTest extends BaseCardTest {

    @BeforeEach
    void enterDeclareBlockers() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("CR 702.22h: a creature that enters blocking a member of a band blocks the whole band")
    void enteringBlockerBlocksWholeBand() {
        Permanent chosen = attacking(new GrizzlyBears());
        Permanent bandmate = attacking(new ChubToad());
        Permanent alone = attacking(new ChubToad());
        band(chosen, bandmate);
        Permanent blocker = addCreatureReady(player2, new HillGiant());

        enterBlocking(blocker, chosen);

        assertThat(blocker.getBlockingTargetIds()).containsExactly(chosen.getId(), bandmate.getId());
        assertThat(gqs.isBlockedByAnyCreature(gd, alone)).isFalse();
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(gqs.getEffectivePower(gd, bandmate)).isEqualTo(3);
    }

    @Test
    @DisplayName("CR 702.22i: an effect that makes a member of a band blocked makes the whole band blocked")
    void effectMakesWholeBandBlocked() {
        Permanent chosen = attacking(new GrizzlyBears());
        Permanent bandmate = attacking(new ChubToad());
        Permanent alone = attacking(new ChubToad());
        band(chosen, bandmate);

        harness.inMutationScope(() -> service().makeAttackingCreatureBlockedWithoutBlockers(gd, chosen));

        assertThat(chosen.isBlockedWithoutBlockers()).isTrue();
        assertThat(bandmate.isBlockedWithoutBlockers()).isTrue();
        assertThat(alone.isBlockedWithoutBlockers()).isFalse();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(LairwatchGiant.class)
    @DisplayName("CR 509.3e: a creature made to block a band of two blocks two creatures once")
    void blockingABandIsBlockingTwoCreatures() {
        Permanent chosen = attacking(new GrizzlyBears());
        Permanent bandmate = attacking(new GrizzlyBears());
        band(chosen, bandmate);
        Permanent giant = addCreatureReady(player2, new LairwatchGiant());

        makeBlock(giant, chosen);

        assertThat(giant.getBlockingTargetIds()).containsExactly(chosen.getId(), bandmate.getId());
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("CR 509.3a: a creature made to block a band triggers its \"blocks\" ability once")
    void blockingABandTriggersBlocksOnce() {
        Permanent chosen = attacking(new GrizzlyBears());
        band(chosen, attacking(new GrizzlyBears()));
        Permanent toad = addCreatureReady(player2, new ChubToad());

        makeBlock(toad, chosen);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("CR 509.3b: making a creature block an attacker it already blocks is no new block")
    void repeatedBlockDoesNothing() {
        Permanent attacker = attacking(new ChubToad());
        Permanent blocker = addCreatureReady(player2, new HillGiant());
        makeBlock(blocker, attacker);
        assertThat(gd.stack).hasSize(1);

        makeBlock(blocker, attacker);

        assertThat(blocker.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("CR 509.3c: an already blocked attacker doesn't become blocked again by an entering creature")
    void enteringBlockerDoesNotBlockAnew() {
        Permanent attacker = attacking(new ChubToad());
        makeBlock(addCreatureReady(player2, new HillGiant()), attacker);
        assertThat(gd.stack).hasSize(1);

        enterBlocking(addCreatureReady(player2, new HillGiant()), attacker);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(BenalishCavalry.class)
    @DisplayName("CR 509.3d: flanking doesn't trigger for an entering blocker that has flanking")
    void flankingIgnoresEnteringBlockerWithFlanking() {
        Permanent attacker = attacking(new BenalishCavalry());

        enterBlocking(addCreatureReady(player2, new BenalishCavalry()), attacker);
        assertThat(gd.stack).isEmpty();

        enterBlocking(addCreatureReady(player2, new HillGiant()), attacker);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed({NoQuarter.class, InfiltrationLens.class})
    @DisplayName("CR 509.3d: \"becomes blocked by a creature\" abilities of other permanents trigger for an entering blocker")
    void otherPermanentsSeeAnEnteringBlocker() {
        Permanent attacker = attacking(new HillGiant());
        harness.addToBattlefield(player2, new NoQuarter());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        enterBlocking(blocker, attacker);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(attacker);
    }

    @Test
    @CardUsed(BerserkMurlodont.class)
    @DisplayName("CR 509.3c: \"whenever a Beast becomes blocked\" triggers for an entering blocker only if the Beast was unblocked")
    void watcherSeesNewlyBlockedAttackerOnly() {
        Permanent beast = attacking(new BerserkMurlodont());

        enterBlocking(addCreatureReady(player2, new GrizzlyBears()), beast);
        assertThat(gd.stack).hasSize(1);

        enterBlocking(addCreatureReady(player2, new GrizzlyBears()), beast);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(BigSpender.class)
    @DisplayName("\"One or more creatures you control become blocked\" triggers once for a band an effect blocks")
    void creaturesBecomingBlockedTogetherTriggerOnce() {
        Permanent chosen = attacking(new GrizzlyBears());
        band(chosen, attacking(new GrizzlyBears()));
        harness.addToBattlefield(player1, new BigSpender());

        harness.inMutationScope(() -> service().makeAttackingCreatureBlockedWithoutBlockers(gd, chosen));
        assertThat(gd.stack).hasSize(1);

        makeBlock(addCreatureReady(player2, new HillGiant()), chosen);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(SerraInquisitors.class)
    @DisplayName("CR 509.3e: \"blocked by one or more black creatures\" triggers for the first black blocker only")
    void firstMatchingBlockerTriggers() {
        Permanent attacker = attacking(new SerraInquisitors());
        enterBlocking(addCreatureReady(player2, new GrizzlyBears()), attacker);
        assertThat(gd.stack).isEmpty();

        enterBlocking(addCreatureReady(player2, new ScatheZombies()), attacker);
        assertThat(gd.stack).hasSize(1);

        enterBlocking(addCreatureReady(player2, new ScatheZombies()), attacker);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(SerraInquisitors.class)
    @DisplayName("A matching blocker doesn't trigger the ability again after the first one left the battlefield")
    void departedMatchingBlockerStillCounts() {
        Permanent attacker = attacking(new SerraInquisitors());
        Permanent first = addCreatureReady(player2, new ScatheZombies());
        enterBlocking(first, attacker);
        assertThat(gd.stack).hasSize(1);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, first));

        enterBlocking(addCreatureReady(player2, new ScatheZombies()), attacker);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(HedronBlade.class)
    @DisplayName("Hedron Blade triggers for the first colorless blocker added to a blocked creature, not for a second")
    void equipmentSeesFirstMatchingBlocker() {
        Permanent attacker = attacking(new GrizzlyBears());
        harness.addToBattlefieldAndReturn(player1, new HedronBlade()).setAttachedTo(attacker.getId());
        makeBlock(addCreatureReady(player2, new GrizzlyBears()), attacker);
        assertThat(gd.stack).isEmpty();

        makeBlock(addCreatureReady(player2, new Ornithopter()), attacker);
        assertThat(gd.stack).hasSize(1);

        makeBlock(addCreatureReady(player2, new Ornithopter()), attacker);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(HedronBlade.class)
    @DisplayName("Hedron Blade attached after a colorless creature blocked doesn't trigger for a second colorless blocker")
    void laterAttachedEquipmentCountsCurrentBlockers() {
        Permanent attacker = attacking(new GrizzlyBears());
        makeBlock(addCreatureReady(player2, new Ornithopter()), attacker);
        harness.addToBattlefieldAndReturn(player1, new HedronBlade()).setAttachedTo(attacker.getId());

        makeBlock(addCreatureReady(player2, new Ornithopter()), attacker);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed(InvasionOfZendikar.class)
    @DisplayName("CR 506.3e: a creature enters blocking an attacker of a battle its controller protects")
    void entersBlockingAttackerOfProtectedBattle() {
        Permanent attacker = attacking(new GrizzlyBears());
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfZendikar());
        battle.setProtectorPlayerId(player2.getId());
        battle.setCounterCount(CounterType.DEFENSE, 3);
        attacker.setAttackTarget(battle.getId());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        enterBlocking(blocker, attacker);

        assertThat(blocker.getBlockingTargetIds()).containsExactly(attacker.getId());
    }

    @Test
    @CardUsed(AjaniGoldmane.class)
    @DisplayName("CR 506.4c: an attacker whose attacked planeswalker is gone may be blocked, but not by its controller")
    void attackerWithoutAttackedPermanentMayBeBlocked() {
        Permanent attacker = attacking(new GrizzlyBears());
        attacker.setAttackTarget(UUID.randomUUID());

        assertThat(service().isDefendingPlayerFor(gd, player2.getId(), attacker)).isTrue();
        assertThat(service().isDefendingPlayerFor(gd, player1.getId(), attacker)).isFalse();
    }

    private static CombatBlockService service() {
        return GameTestEngineContext.get().getBean(CombatBlockService.class);
    }

    private Permanent attacking(Card card) {
        Permanent attacker = addCreatureReady(player1, card);
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());
        return attacker;
    }

    private static void band(Permanent... members) {
        UUID bandId = UUID.randomUUID();
        for (Permanent member : members) {
            member.setBandId(bandId);
        }
    }

    private void makeBlock(Permanent blocker, Permanent attacker) {
        harness.inMutationScope(() -> service().applyBlockFromEffect(gd, blocker, attacker));
    }

    private void enterBlocking(Permanent blocker, Permanent attacker) {
        harness.inMutationScope(() -> service().markTokenAsBlocking(gd, blocker, attacker));
    }
}
