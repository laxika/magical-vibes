package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RollingStones;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.w.WallOfAir;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MobMentality.class, GrizzlyBears.class, WallOfAir.class, RollingStones.class, Unsummon.class})
class MobMentalityTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature has trample")
    void enchantedCreatureHasTrample() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addCreatureReady(player1, new MobMentality());
        aura.setAttachedTo(bears.getId());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("All non-Wall creatures attacking pumps enchanted creature by attacker count")
    void allNonWallsAttackingPumpsByAttackerCount() {
        Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addCreatureReady(player1, new MobMentality());
        aura.setAttachedTo(enchanted.getId());
        addCreatureReady(player1, new GrizzlyBears());

        // Indices: 0 enchanted, 1 aura, 2 other bear — attack with both creatures.
        declareAttackers(player1, List.of(0, 2));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, enchanted)).isEqualTo(0);
    }

    @Test
    @DisplayName("Does not trigger when a non-Wall creature stays home")
    void doesNotTriggerWhenNonWallStaysHome() {
        Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addCreatureReady(player1, new MobMentality());
        aura.setAttachedTo(enchanted.getId());
        addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0));

        assertThat(gd.stack)
                .noneMatch(se -> se.getCard().getName().equals("Mob Mentality"));
        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isEqualTo(0);
    }

    @Test
    @DisplayName("Walls that stay home do not prevent the trigger")
    void wallsMayStayHome() {
        Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addCreatureReady(player1, new MobMentality());
        aura.setAttachedTo(enchanted.getId());
        addCreatureReady(player1, new WallOfAir());

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isEqualTo(1);
    }

    @Test
    @DisplayName("Attacking Walls count toward X")
    void attackingWallsCountTowardX() {
        Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addCreatureReady(player1, new MobMentality());
        aura.setAttachedTo(enchanted.getId());
        addCreatureReady(player1, new WallOfAir());
        harness.addToBattlefield(player1, new RollingStones());

        // Indices: 0 enchanted, 1 aura, 2 wall, 3 Rolling Stones
        declareAttackers(player1, List.of(0, 2));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isEqualTo(2);
    }

    @Test
    @DisplayName("The +X/+0 boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addCreatureReady(player1, new MobMentality());
        aura.setAttachedTo(enchanted.getId());

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();
        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isEqualTo(0);
    }

    @Test
    @DisplayName("Can cast Mob Mentality targeting a creature")
    void canCastOntoCreature() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new MobMentality()));
        harness.addMana(player1, ManaColor.RED, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).targetId(bears.getId()).build());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Mob Mentality")
                        && p.isAttached()
                        && p.getAttachedTo().equals(bears.getId()));
    }

    @Test
    @DisplayName("A summoning-sick non-Wall still prevents the attack trigger")
    void summoningSickNonWallPreventsTrigger() {
        Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new MobMentality());
        aura.setAttachedTo(enchanted.getId());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        other.setSummoningSick(true);

        declareAttackers(player1, List.of(0));

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isZero();
    }

    @Test
    @DisplayName("The Aura controller's attack can boost an opponent's enchanted creature")
    void boostsOpponentsEnchantedCreature() {
        addCreatureReady(player1, new GrizzlyBears());
        Permanent enchanted = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new MobMentality());
        aura.setAttachedTo(enchanted.getId());

        declareAttackers(player1, List.of(0));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, enchanted, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("The enchanted creature controller's attack does not trigger an opponent's Aura")
    void opponentsAttackDoesNotTriggerAura() {
        Permanent enchanted = addCreatureReady(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new MobMentality());
        aura.setAttachedTo(enchanted.getId());

        declareAttackers(player2, List.of(0));

        assertThat(gd.stack).isEmpty();
        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isZero();
    }

    @Test
    @DisplayName("X counts creatures still attacking when the trigger resolves")
    void countsAttackersAtResolution() {
        Permanent enchanted = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new MobMentality());
        aura.setAttachedTo(enchanted.getId());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        declareAttackers(player1, List.of(0, 2));
        harness.castAndResolveInstant(player2, 0, other.getId());
        assertThat(gd.playerHands.get(player1.getId())).contains(other.getCard());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, enchanted)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, enchanted)).isZero();
    }
}
