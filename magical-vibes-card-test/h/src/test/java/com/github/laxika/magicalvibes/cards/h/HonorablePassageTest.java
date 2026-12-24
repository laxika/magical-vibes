package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.e.EmberHauler;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.s.SarkhanTheMad;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.w.WarElemental;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({HonorablePassage.class, ProdigalPyromancer.class, RuneclawBear.class, GiantSpider.class,
        LightningBolt.class, ChandraNalaar.class, EmberHauler.class, SarkhanTheMad.class,
        ShivanDragon.class, WarElemental.class})
class HonorablePassageTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving Honorable Passage prompts for a source choice")
    void resolvingPromptsForSourceChoice() {
        castPassage(player1);
        addCreatureReady(player2, new ProdigalPyromancer());

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
    }

    @Test
    @DisplayName("Prevents a red source's damage and deals that much to its controller")
    void preventsRedSourceAndDamagesController() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        castPassage(player1);
        Permanent giant = addCreatureReady(player2, new ProdigalPyromancer());

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, giant.getId());

        giant.setAttacking(true);
        resolveCombat(player2);

        // 1 combat damage prevented; Honorable Passage deals 1 to player2 (red source)
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("Prevents a non-red source's damage without damaging its controller")
    void preventsNonRedSourceWithoutDamage() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        castPassage(player1);
        Permanent bears = addCreatureReady(player2, new RuneclawBear());

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bears.getId());

        bears.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("Prevents the chosen red source's noncombat damage to a creature and damages its controller")
    void preventsNoncombatDamageToCreatureFromRedSource() {
        harness.setLife(player2, 20);
        castPassage(player1);
        Permanent pyromancer = addCreatureReady(player2, new ProdigalPyromancer());
        Permanent victim = addCreatureReady(player1, new GiantSpider());

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, pyromancer.getId());

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.activateAbility(player2, indexOf(player2, pyromancer), null, victim.getId());
        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isEqualTo(0);
        harness.assertLife(player2, 19);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("Prevents the chosen red source's noncombat damage to a planeswalker and damages its controller")
    void preventsNoncombatDamageToPlaneswalkerFromRedSource() {
        harness.setLife(player2, 20);
        castPassage(player1);
        Permanent pyromancer = addCreatureReady(player2, new ProdigalPyromancer());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player1, new ChandraNalaar());
        planeswalker.setCounterCount(CounterType.LOYALTY, 6);

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, pyromancer.getId());

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.activateAbility(player2, indexOf(player2, pyromancer), null, planeswalker.getId());
        harness.passBothPriorities();

        assertThat(planeswalker.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
        harness.assertLife(player2, 19);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("Prevents only the chosen source's next damage event")
    void preventsOnlyChosenSourcesNextDamageEvent() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        castPassage(player1);
        Permanent pyromancer = addCreatureReady(player2, new ProdigalPyromancer());

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, pyromancer.getId());

        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.activateAbility(player2, indexOf(player2, pyromancer), null, player1.getId());
        harness.passBothPriorities();

        harness.performUntapStep(player2);
        harness.activateAbility(player2, indexOf(player2, pyromancer), null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Prevents damage from a chosen red spell on the stack to a creature and damages its controller")
    void preventsDamageFromRedSpellOnStackToCreature() {
        harness.setLife(player2, 20);
        Permanent victim = addCreatureReady(player1, new GiantSpider());
        LightningBolt lightningBolt = new LightningBolt();
        harness.setHand(player2, List.of(lightningBolt));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.castInstant(player2, 0, victim.getId());
        harness.passPriority(player2);

        castPassage(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, lightningBolt.getId());
        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isEqualTo(0);
        harness.assertLife(player2, 17);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("Prevents damage from a chosen red spell on the stack to a player and damages its controller")
    void preventsDamageFromRedSpellOnStackToPlayer() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        LightningBolt lightningBolt = new LightningBolt();
        harness.setHand(player2, List.of(lightningBolt));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();
        harness.castInstant(player2, 0, player1.getId());
        harness.passPriority(player2);

        castPassage(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, lightningBolt.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 17);
        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("A different source still deals damage; the shield is untouched")
    void differentSourceStillDealsDamage() {
        harness.setLife(player1, 20);
        castPassage(player1);
        Permanent chosen = addCreatureReady(player2, new ProdigalPyromancer());
        Permanent other = addCreatureReady(player2, new RuneclawBear());

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, chosen.getId());

        other.setAttacking(true);
        resolveCombat(player2);

        harness.assertLife(player1, 18);
        assertThat(Prevention.nextTime(gd))
                .extracting(s -> s.sourceId())
                .containsExactly(chosen.getId());
    }

    @Test
    @DisplayName("Shield is cleared at end of turn")
    void shieldClearedAtEndOfTurn() {
        castPassage(player1);
        Permanent giant = addCreatureReady(player2, new ProdigalPyromancer());

        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, giant.getId());

        assertThat(Prevention.nextTime(gd)).isNotEmpty();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(Prevention.nextTime(gd)).isEmpty();
    }

    @Test
    @DisplayName("A sacrificed red source still causes damage to its controller after player damage is prevented")
    void sacrificedRedSourceDamagesControllerAfterPlayerDamageIsPrevented() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent hauler = addCreatureReady(player2, new EmberHauler());
        castPassage(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, hauler.getId());

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, indexOf(player2, hauler), null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player2, "Ember Hauler");
    }

    @Test
    @DisplayName("A sacrificed red source still causes damage to its controller after creature damage is prevented")
    void sacrificedRedSourceDamagesControllerAfterCreatureDamageIsPrevented() {
        harness.setLife(player2, 20);
        Permanent hauler = addCreatureReady(player2, new EmberHauler());
        Permanent victim = addCreatureReady(player1, new GiantSpider());
        castPassage(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, hauler.getId());

        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.activateAbility(player2, indexOf(player2, hauler), null, victim.getId());
        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isZero();
        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player2, "Ember Hauler");
    }

    @Test
    @DisplayName("Prevents all simultaneous damage from the chosen source and deals the total to its controller")
    void preventsSimultaneousNoncombatDamageToPlayerAndCreature() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 50);
        Permanent chandra = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        chandra.setCounterCount(CounterType.LOYALTY, 9);
        Permanent victim = addCreatureReady(player1, new GiantSpider());
        castPassage(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, chandra.getId());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player2, indexOf(player2, chandra), 2, null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 30);
        harness.assertOnBattlefield(player1, "Giant Spider");
        assertThat(victim.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Choosing a creature spell prevents damage from the permanent it becomes")
    void shieldFollowsChosenCreatureSpellOntoBattlefield() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        ProdigalPyromancer pyromancerCard = new ProdigalPyromancer();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player2, pyromancerCard, "{2}{R}");
        harness.passPriority(player2);
        castPassage(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, pyromancerCard.getId());
        harness.passBothPriorities();

        Permanent pyromancer = findPermanent(player2, "Prodigal Pyromancer");
        pyromancer.setSummoningSick(false);
        harness.activateAbility(player2, indexOf(player2, pyromancer), null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
    }

    private void castPassage(Player player) {
        harness.castFromHand(player, new HonorablePassage(), "{1}{W}");
    }

    private int indexOf(Player player, Permanent perm) {
        return gd.playerBattlefields.get(player.getId()).indexOf(perm);
    }

    @Test
    @DisplayName("Two of them that each prevent damage dealt at the same time deal their own damage separately")
    void twoPassagesDealTheirDamageSeparately() {
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new WarElemental());
        Permanent sarkhan = harness.addToBattlefieldAndReturn(player2, new SarkhanTheMad());
        sarkhan.setCounterCount(CounterType.LOYALTY, 7);
        sarkhan.setSummoningSick(false);
        Permanent first = harness.addToBattlefieldAndReturn(player2, new ShivanDragon());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new ShivanDragon());
        castPassage(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, first.getId());
        castPassage(player1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, second.getId());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.activateAbility(player2, 0, 2, null, player1.getId());
        harness.passBothPriorities();
        while (gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class) != null) {
            PendingInteraction.ColorChoice order =
                    gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            harness.handleListChoice(player1, order.options().getFirst());
        }

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 10);
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();
        assertThat(elemental.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(10);
    }
}
