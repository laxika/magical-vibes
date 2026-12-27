package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.f.FabledHero;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.Hurricane;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Glarecaster.class, GlorySeeker.class, GoblinSharpshooter.class})
class GlarecasterTest extends BaseCardTest {

    @Test
    void redirectsTheNextDamageToTheCreature() {
        Permanent glarecaster = addCreatureReady(player1, new Glarecaster());
        Permanent destination = addCreatureReady(player1, new GlorySeeker());
        Permanent sharpshooter = addCreatureReady(player1, new GoblinSharpshooter());

        activateGlarecaster(glarecaster, destination.getId());
        harness.activateAbility(player1, indexOf(player1, sharpshooter), null, glarecaster.getId());
        harness.passBothPriorities();

        assertThat(glarecaster.getMarkedDamage()).isZero();
        assertThat(destination.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    void redirectsTheNextDamageToTheController() {
        Permanent glarecaster = addCreatureReady(player1, new Glarecaster());
        Permanent destination = addCreatureReady(player1, new GlorySeeker());
        Permanent sharpshooter = addCreatureReady(player1, new GoblinSharpshooter());
        int lifeBefore = gd.getLife(player1.getId());

        activateGlarecaster(glarecaster, destination.getId());
        harness.activateAbility(player1, indexOf(player1, sharpshooter), null, player1.getId());
        harness.passBothPriorities();

        assertThat(destination.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    void sharedShieldIsConsumedByTheFirstProtectedRecipient() {
        Permanent glarecaster = addCreatureReady(player1, new Glarecaster());
        Permanent destination = addCreatureReady(player1, new GlorySeeker());
        Permanent firstSharpshooter = addCreatureReady(player1, new GoblinSharpshooter());
        Permanent secondSharpshooter = addCreatureReady(player1, new GoblinSharpshooter());
        int lifeBefore = gd.getLife(player1.getId());

        activateGlarecaster(glarecaster, destination.getId());
        harness.activateAbility(player1, indexOf(player1, firstSharpshooter), null, glarecaster.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, indexOf(player1, secondSharpshooter), null, player1.getId());
        harness.passBothPriorities();

        assertThat(glarecaster.getMarkedDamage()).isZero();
        assertThat(destination.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    void redirectsBothChunksWhenCreatureAndControllerAreDamagedSimultaneously() {
        Permanent glarecaster = addCreatureReady(player1, new Glarecaster());
        Permanent blockedAttacker = addCreatureReady(player2, new GlorySeeker());
        Permanent unblockedAttacker = addCreatureReady(player2, new GlorySeeker());
        int player1LifeBefore = gd.getLife(player1.getId());
        int player2LifeBefore = gd.getLife(player2.getId());

        activateGlarecaster(glarecaster, player2.getId());

        declareAttackersAndPrepareBlockers(player2, List.of(
                indexOf(player2, blockedAttacker), indexOf(player2, unblockedAttacker)));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(
                indexOf(player1, glarecaster), indexOf(player2, blockedAttacker))));
        resolveCombat(player2);

        assertThat(glarecaster.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(player1LifeBefore);
        assertThat(gd.getLife(player2.getId())).isEqualTo(player2LifeBefore - 4);
    }

    @Test
    void damageIsNotRedirectedWhenTheDestinationHasLeftTheBattlefield() {
        Permanent glarecaster = addCreatureReady(player1, new Glarecaster());
        Permanent destination = addCreatureReady(player1, new GlorySeeker());
        Permanent firstShooter = addCreatureReady(player1, new GoblinSharpshooter());
        Permanent secondShooter = addCreatureReady(player1, new GoblinSharpshooter());
        int lifeBefore = gd.getLife(player1.getId());

        activateGlarecaster(glarecaster, destination.getId());
        harness.activateAbility(player1, indexOf(player1, firstShooter), null, destination.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, indexOf(player1, secondShooter), null, destination.getId());
        harness.passBothPriorities();
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(destination);

        harness.activateAbility(player1, indexOf(player1, firstShooter), null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    void redirectedDamageIsAffectedByTheNewRecipientsRedirectShield() {
        Permanent firstGlarecaster = addCreatureReady(player1, new Glarecaster());
        Permanent secondGlarecaster = addCreatureReady(player2, new Glarecaster());
        Permanent destination = addCreatureReady(player2, new GlorySeeker());
        Permanent shooter = addCreatureReady(player1, new GoblinSharpshooter());
        int player1LifeBefore = gd.getLife(player1.getId());
        int player2LifeBefore = gd.getLife(player2.getId());

        activateGlarecaster(firstGlarecaster, player2.getId());
        harness.addMana(player2, ManaColor.COLORLESS, 5);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.activateAbility(player2, indexOf(player2, secondGlarecaster), null, destination.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, indexOf(player1, shooter), null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(player1LifeBefore);
        assertThat(gd.getLife(player2.getId())).isEqualTo(player2LifeBefore);
        assertThat(destination.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @CardUsed(Hurricane.class)
    @DisplayName("All noncombat damage dealt at once to the creature and to you is redirected (Glarecaster ruling)")
    void redirectsSimultaneousNoncombatDamageToTheCreatureAndTheController() {
        Permanent glarecaster = addCreatureReady(player1, new Glarecaster());
        Permanent destination = addCreatureReady(player2, new HillGiant());
        int lifeBefore = gd.getLife(player1.getId());

        activateGlarecaster(glarecaster, destination.getId());
        harness.setHand(player1, List.of(new Hurricane()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castSorcery(player1, 0, 1);
        harness.passBothPriorities();

        assertThat(glarecaster.getMarkedDamage()).isZero();
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
        assertThat(destination.getMarkedDamage()).isEqualTo(2);
    }

    private void activateGlarecaster(Permanent glarecaster, java.util.UUID destinationId) {
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, indexOf(player1, glarecaster), null, destinationId);
        harness.passBothPriorities();
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    @Test
    @CardUsed(FabledHero.class)
    @DisplayName("A double striker's first-strike damage is the next time, its regular damage isn't")
    void coversOnlyTheFirstDamageStepOfADoubleStriker() {
        Permanent glarecaster = addCreatureReady(player1, new Glarecaster());
        Permanent attacker = addCreatureReady(player2, new FabledHero());
        int player1LifeBefore = gd.getLife(player1.getId());
        int player2LifeBefore = gd.getLife(player2.getId());
        activateGlarecaster(glarecaster, player2.getId());

        attacker.setAttacking(true);
        resolveCombat(player2);

        assertThat(gd.getLife(player1.getId())).isEqualTo(player1LifeBefore - 2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(player2LifeBefore - 2);
    }
}
