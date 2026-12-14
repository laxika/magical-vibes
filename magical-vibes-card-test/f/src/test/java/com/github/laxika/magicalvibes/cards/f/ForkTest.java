package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.a.ArmoredArmadillo;
import com.github.laxika.magicalvibes.cards.d.Disintegrate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.m.ManaLeak;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Fork.class, ArmoredArmadillo.class, Disintegrate.class, Fireball.class, GrizzlyBears.class, LightningBolt.class, ManaLeak.class,
        Unsummon.class})
class ForkTest extends BaseCardTest {

    @Test
    void copiesAsRedAndOffersNewTargets() {
        Permanent firstTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Unsummon unsummon = new Unsummon();

        harness.setHand(player1, List.of(unsummon));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.setHand(player2, List.of(new Fork()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player1, 0, firstTarget.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, unsummon.getId());
        harness.passBothPriorities();

        GameData gameData = harness.getGameData();
        StackEntry copy = gameData.stagedCopies.getFirst();
        assertThat(copy.isCopy()).isTrue();
        assertThat(copy.getCard().getColors()).containsExactly(CardColor.RED);
        assertThat(copy.getTargetId()).isEqualTo(firstTarget.getId());

        harness.handleMayAbilityChosen(player2, true);

        assertThat(gameData.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.PermanentChoice.class);
        assertThat(gameData.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(firstTarget.getId(), secondTarget.getId());

        harness.handlePermanentChosen(player2, secondTarget.getId());
        harness.passBothPriorities();

        assertThat(gameData.playerBattlefields.get(player1.getId()))
                .contains(firstTarget)
                .doesNotContain(secondTarget);
        assertThat(gameData.playerHands.get(player1.getId()))
                .contains(secondTarget.getCard());

        harness.passBothPriorities();

        assertThat(gameData.playerBattlefields.get(player1.getId()))
                .doesNotContain(firstTarget, secondTarget);
        assertThat(gameData.playerHands.get(player1.getId()))
                .contains(firstTarget.getCard(), secondTarget.getCard());
    }

    @Test
    void copiesSorceryAndPreservesItsEffect() {
        Disintegrate disintegrate = new Disintegrate();
        harness.setHand(player1, List.of(disintegrate));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.setLife(player2, 20);

        harness.setHand(player2, List.of(new Fork()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castSorcery(player1, 0, 2, player2.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, disintegrate.getId());
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player2, false);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void canChooseNewTargetsForEveryTargetOfTheCopy() {
        Permanent firstNewTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent secondNewTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Fireball fireball = new Fireball();
        harness.setHand(player1, List.of(fireball));
        harness.addMana(player1, ManaColor.RED, 6);
        harness.setHand(player2, List.of(new Fork()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 4, List.of(player1.getId(), player2.getId()));
        harness.passPriority(player1);
        harness.castInstant(player2, 0, fireball.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, firstNewTarget.getId());

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, secondNewTarget.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .doesNotContain(firstNewTarget, secondNewTarget);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .contains(firstNewTarget.getCard(), secondNewTarget.getCard());
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);

        harness.passBothPriorities();
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    void copiesSpellWithNoTargetsWithoutOfferingRetargeting() {
        Fireball fireball = new Fireball();
        harness.setHand(player1, List.of(fireball));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setHand(player2, List.of(new Fork()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.castSorcery(player1, 0, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, fireball.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Fireball");
        harness.assertInGraveyard(player2, "Fork");
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1);
    }

    @Test
    void cannotTargetCreatureSpell() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new Fork()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0,
                harness.getGameData().stack.getFirst().getCard().getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void copiedCounterspellCannotBeRetargetedAtItself() {
        LightningBolt bolt = new LightningBolt();
        ManaLeak leak = new ManaLeak();
        harness.setHand(player1, List.of(bolt, new Fork()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.setHand(player2, List.of(leak));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, bolt.getId());
        harness.passPriority(player2);
        harness.castAndResolveInstant(player1, 0, leak.getId());
        StackEntry copy = gd.stagedCopies.getFirst();
        assertThat(copy.isCopy()).isTrue();

        harness.handleMayAbilityChosen(player1, true);

        // A spell on the stack is an illegal target for itself (CR 115.5).
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .contains(bolt.getId(), leak.getId())
                .doesNotContain(copy.getCard().getId());
    }

    @Test
    void copyIsPutOntoTheStackOnlyOnceItsTargetsAreDecided() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Unsummon unsummon = new Unsummon();
        harness.setHand(player1, List.of(unsummon));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.setHand(player2, List.of(new Fork()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player1, 0, target.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, unsummon.getId());
        harness.passBothPriorities();

        // CR 707.10c: the copy goes onto the stack once its controller has decided its targets.
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.stack).noneMatch(StackEntry::isCopy);
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName()).contains("Unsummon");

        harness.handleMayAbilityChosen(player2, false);

        StackEntry copy = gd.stack.getLast();
        assertThat(copy.isCopy()).isTrue();
        assertThat(copy.getTargetId()).isEqualTo(target.getId());
        assertThat(gd.stagedCopies).isEmpty();
    }

    @Test
    void wardOfTheOriginalTargetDoesNotTriggerWhenTheCopyIsRetargetedAway() {
        Permanent armadillo = harness.addToBattlefieldAndReturn(player1, new ArmoredArmadillo());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Unsummon unsummon = new Unsummon();
        harness.setHand(player1, List.of(unsummon));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.setHand(player2, List.of(new Fork()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player1, 0, armadillo.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, unsummon.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, bears.getId());

        // The copy never targets the ward creature (CR 707.10c), so ward (CR 702.21a) does not trigger.
        assertThat(gd.stack).noneMatch(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY);
        StackEntry copy = gd.stack.getLast();
        assertThat(copy.isCopy()).isTrue();
        assertThat(copy.getTargetId()).isEqualTo(bears.getId());

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(bears.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(armadillo);
    }
}
