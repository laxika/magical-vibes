package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.cards.p.PsionicBlast;
import com.github.laxika.magicalvibes.cards.s.SeedsOfStrength;
import com.github.laxika.magicalvibes.cards.s.ShiftingLoyalties;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Boltbender.class, GrizzlyBears.class, Millstone.class, PsionicBlast.class, ProdigalSorcerer.class,
        SeedsOfStrength.class, ShiftingLoyalties.class})
class BoltbenderTest extends BaseCardTest {

    @Test
    @DisplayName("Turning it face up can change the targets of several spells and abilities")
    void turningFaceUpCanRetargetMultipleSpellsAndAbilities() {
        Permanent boltbender = castFaceDownBoltbender();
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());

        PsionicBlast psionicBlast = new PsionicBlast();
        harness.setHand(player1, List.of(psionicBlast));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);

        harness.activateAbility(player2,
                gd.playerBattlefields.get(player2.getId()).indexOf(sorcerer), null, player1.getId());

        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(boltbender));
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(player1.getId());
        harness.handlePermanentChosen(player1, player1.getId());

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(14);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Its disguise ward triggers when an opponent targets it")
    void disguiseTriggersWardWhenAnOpponentTargetsIt() {
        Permanent boltbender = castFaceDownBoltbender();
        Permanent sorcerer = addCreatureReady(player2, new ProdigalSorcerer());

        harness.activateAbility(player2,
                gd.playerBattlefields.get(player2.getId()).indexOf(sorcerer), null, boltbender.getId());

        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("May leave a spell's target unchanged")
    void mayLeaveASpellsTargetUnchanged() {
        Permanent boltbender = castFaceDownBoltbender();
        harness.setHand(player1, List.of(new PsionicBlast()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.castInstant(player1, 0, player2.getId());
        harness.addMana(player1, ManaColor.RED, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(boltbender));
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("May choose a creature another target word of the spell already uses")
    void mayChooseACreatureAlreadyUsedByAnotherTargetSlot() {
        Permanent boltbender = castFaceDownBoltbender();
        Permanent first = addCreatureReady(player1, new ProdigalSorcerer());
        Permanent second = addCreatureReady(player1, new ProdigalSorcerer());
        addCreatureReady(player1, new ProdigalSorcerer());
        harness.setHand(player1, List.of(new SeedsOfStrength()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castInstant(player1, 0, List.of(boltbender.getId(), first.getId(), second.getId()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(boltbender));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(first.getId());
    }

    @Test
    @DisplayName("A change that breaks a shared card type requires the other target to change too")
    void changeBreakingSharedCardTypeForcesTheOtherTarget() {
        Permanent boltbender = castFaceDownBoltbender();
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent ownMillstone = harness.addToBattlefieldAndReturn(player1, new Millstone());
        Permanent theirMillstone = harness.addToBattlefieldAndReturn(player2, new Millstone());
        harness.setHand(player1, List.of(new ShiftingLoyalties()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castSorcery(player1, 0, List.of(ownBears.getId(), theirBears.getId()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(boltbender));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, ownMillstone.getId());

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validPermanentIds())
                .containsExactly(theirMillstone.getId());
        harness.handlePermanentChosen(player1, theirMillstone.getId());
        StackEntry spell = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Shifting Loyalties"))
                .findFirst().orElseThrow();
        assertThat(spell.getDeclaredTargetIds()).containsExactly(ownMillstone.getId(), theirMillstone.getId());
    }

    private Permanent castFaceDownBoltbender() {
        harness.setHand(player1, List.of(new Boltbender()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        return findPermanent(player1, "Boltbender");
    }
}
