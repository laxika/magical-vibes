package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.c.ChildOfNight;
import com.github.laxika.magicalvibes.cards.f.FinalDeath;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NyxbornBrute;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ImpendingDoom.class, FountainOfYouth.class, GrizzlyBears.class, FinalDeath.class, NyxbornBrute.class,
        ChildOfNight.class})
class ImpendingDoomTest extends BaseCardTest {

    @Test
    @DisplayName("Impending Doom attaches to the target creature")
    void resolvingAttachesToTarget() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ImpendingDoom()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard() instanceof ImpendingDoom
                        && creature.getId().equals(permanent.getAttachedTo()));
    }

    @Test
    @DisplayName("Impending Doom gives the enchanted creature +3/+3")
    void boostsEnchantedCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent doom = harness.addToBattlefieldAndReturn(player1, new ImpendingDoom());
        doom.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(5);
    }

    @Test
    @DisplayName("The enchanted creature must attack each combat if able")
    void enchantedCreatureMustAttackWhenAble() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        creature.setSummoningSick(false);
        Permanent doom = harness.addToBattlefieldAndReturn(player1, new ImpendingDoom());
        doom.setAttachedTo(creature.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        assertThatThrownBy(() -> gs.declareAttackers(gd, player1, List.of(), null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
    }

    @Test
    @DisplayName("When the enchanted creature dies, its controller takes 3 damage")
    void enchantedCreatureDeathDealsThreeDamageToItsController() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent doom = harness.addToBattlefieldAndReturn(player1, new ImpendingDoom());
        doom.setAttachedTo(creature.getId());

        int lifeBefore = gd.getLife(player2.getId());
        creature.setMarkedDamage(5);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 3);
    }

    @Test
    @DisplayName("Impending Doom, not the dying creature, deals the damage, so the creature's lifelink gains nothing")
    void auraIsTheDamageSourceNotTheDyingCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ChildOfNight());
        Permanent doom = harness.addToBattlefieldAndReturn(player1, new ImpendingDoom());
        doom.setAttachedTo(creature.getId());

        creature.setMarkedDamage(5);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("When your own enchanted creature dies, the damage goes to you as that creature's controller")
    void damageGoesToTheDyingCreaturesControllerEvenWhenItIsYou() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent doom = harness.addToBattlefieldAndReturn(player1, new ImpendingDoom());
        doom.setAttachedTo(creature.getId());

        creature.setMarkedDamage(5);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Impending Doom cannot target a noncreature permanent")
    void cannotTargetNonCreature() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.setHand(player1, List.of(new ImpendingDoom()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    void tappedEnchantedCreatureIsNotRequiredToAttack() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new NyxbornBrute());
        creature.setSummoningSick(false);
        creature.tap();
        Permanent doom = harness.addToBattlefieldAndReturn(player1, new ImpendingDoom());
        doom.setAttachedTo(creature.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        gs.declareAttackers(gd, player1, List.of(), null, null);

        assertThat(creature.isAttacking()).isFalse();
    }

    @Test
    void summoningSickEnchantedCreatureIsNotRequiredToAttack() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new NyxbornBrute());
        creature.setSummoningSick(true);
        Permanent doom = harness.addToBattlefieldAndReturn(player1, new ImpendingDoom());
        doom.setAttachedTo(creature.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();

        gs.declareAttackers(gd, player1, List.of(), null, null);

        assertThat(creature.isAttacking()).isFalse();
    }

    @Test
    void ownEnchantedCreatureDeathDamagesOnlyItsControllerAfterAuraLeaves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new NyxbornBrute());
        Permanent doom = harness.addToBattlefieldAndReturn(player1, new ImpendingDoom());
        doom.setAttachedTo(creature.getId());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        creature.setMarkedDamage(6);
        harness.runStateBasedActions();

        harness.assertInGraveyard(player1, "Nyxborn Brute");
        harness.assertInGraveyard(player1, "Impending Doom");
        harness.assertLife(player1, 20);
        harness.passBothPriorities();

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 20);
    }

    @Test
    void exilingEnchantedCreatureDoesNotTriggerDeathDamage() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new NyxbornBrute());
        Permanent doom = harness.addToBattlefieldAndReturn(player1, new ImpendingDoom());
        doom.setAttachedTo(creature.getId());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new FinalDeath()));
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castAndResolveInstant(player1, 0, creature.getId());

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card instanceof NyxbornBrute);
        harness.assertInGraveyard(player1, "Impending Doom");
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }
}
