package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.q.QasaliPridemage;
import com.github.laxika.magicalvibes.cards.s.SpringleafDrum;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AppealToEirdu.class, GrizzlyBears.class, AngelicWall.class, QasaliPridemage.class,
        SpringleafDrum.class})
class AppealToEirduTest extends BaseCardTest {

    @Test
    @DisplayName("Single target gets +2/+1")
    void singleTargetGetsBoost() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        UUID bearId = harness.getPermanentId(player1, "Grizzly Bears");
        harness.castAndResolveInstant(player1, 0, List.of(bearId));

        Permanent bear = harness.getGameData().playerBattlefields.get(player1.getId()).getFirst();
        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(1);
    }

    @Test
    @DisplayName("Two targets each get +2/+1")
    void twoTargetsEachGetBoost() {
        GrizzlyBears bear1Card = new GrizzlyBears();
        GrizzlyBears bear2Card = new GrizzlyBears();
        harness.addToBattlefield(player1, bear1Card);
        harness.addToBattlefield(player1, bear2Card);
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        List<Permanent> bf = harness.getGameData().playerBattlefields.get(player1.getId());
        UUID id1 = bf.get(0).getId();
        UUID id2 = bf.get(1).getId();

        harness.castAndResolveInstant(player1, 0, List.of(id1, id2));

        bf = harness.getGameData().playerBattlefields.get(player1.getId());
        assertThat(PermanentGrants.powerBoostOf(gd, bf.get(0))).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bf.get(0))).isEqualTo(1);
        assertThat(PermanentGrants.powerBoostOf(gd, bf.get(1))).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bf.get(1))).isEqualTo(1);
    }

    @Test
    @DisplayName("Cast with convoke — tap creatures to reduce mana cost")
    void castWithConvoke() {
        // Appeal to Eirdu costs {3}{W}. With 2 creatures tapped for convoke, need only 2 mana
        GrizzlyBears targetBear = new GrizzlyBears();
        GrizzlyBears convokeBear1 = new GrizzlyBears();
        GrizzlyBears convokeBear2 = new GrizzlyBears();
        harness.addToBattlefield(player1, targetBear);
        harness.addToBattlefield(player1, convokeBear1);
        harness.addToBattlefield(player1, convokeBear2);
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 2); // Only 2 mana, need convoke for the rest

        List<Permanent> bf = harness.getGameData().playerBattlefields.get(player1.getId());
        UUID targetId = bf.get(0).getId();
        UUID convokeId1 = bf.get(1).getId();
        UUID convokeId2 = bf.get(2).getId();

        harness.castInstantWithConvoke(player1, 0, List.of(targetId), List.of(convokeId1, convokeId2));

        // Convoke creatures should be tapped
        bf = harness.getGameData().playerBattlefields.get(player1.getId());
        assertThat(bf.get(1).isTapped()).isTrue();
        assertThat(bf.get(2).isTapped()).isTrue();

        // Resolve the spell
        harness.passBothPriorities();

        Permanent target = harness.getGameData().playerBattlefields.get(player1.getId()).get(0);
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cast with convoke using white creature to pay {W}")
    void castWithConvokeColoredPayment() {
        // Appeal costs {3}{W}. Tap a white creature (pays {W}), need only {3} from pool
        AngelicWall whiteCreature = new AngelicWall();
        GrizzlyBears targetBear = new GrizzlyBears();
        harness.addToBattlefield(player1, whiteCreature);
        harness.addToBattlefield(player1, targetBear);
        harness.setHand(player1, List.of(new AppealToEirdu()));
        // Add 3 generic mana (no white), but white creature will cover {W}
        harness.addMana(player1, ManaColor.RED, 3);

        List<Permanent> bf = harness.getGameData().playerBattlefields.get(player1.getId());
        UUID whiteId = bf.get(0).getId();
        UUID targetId = bf.get(1).getId();

        harness.castInstantWithConvoke(player1, 0, List.of(targetId), List.of(whiteId));
        harness.passBothPriorities();

        // White creature should be tapped
        bf = harness.getGameData().playerBattlefields.get(player1.getId());
        assertThat(bf.get(0).isTapped()).isTrue();

        // Target should get boost
        assertThat(PermanentGrants.powerBoostOf(gd, bf.get(1))).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bf.get(1))).isEqualTo(1);

        // Pool should have 0 mana left (3 red spent on {3})
        assertThat(harness.getGameData().playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
    }

    @Test
    @DisplayName("Cast with convoke using multicolor creature to pay {W}")
    void castWithConvokeMulticolorPayment() {
        QasaliPridemage multicolorCreature = new QasaliPridemage();
        GrizzlyBears targetBear = new GrizzlyBears();
        harness.addToBattlefield(player1, multicolorCreature);
        harness.addToBattlefield(player1, targetBear);
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.RED, 3);

        List<Permanent> bf = harness.getGameData().playerBattlefields.get(player1.getId());
        UUID convokeId = bf.get(0).getId();
        UUID targetId = bf.get(1).getId();

        harness.castInstantWithConvoke(player1, 0, List.of(targetId), List.of(convokeId));
        harness.passBothPriorities();

        bf = harness.getGameData().playerBattlefields.get(player1.getId());
        assertThat(bf.get(0).isTapped()).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, bf.get(1))).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bf.get(1))).isEqualTo(1);
        assertThat(harness.getGameData().playerManaPools.get(player1.getId()).getTotal()).isEqualTo(0);
    }

    @Test
    @DisplayName("Spell fizzles when all targets removed before resolution")
    void fizzlesWhenAllTargetsRemoved() {
        GrizzlyBears bear1Card = new GrizzlyBears();
        GrizzlyBears bear2Card = new GrizzlyBears();
        harness.addToBattlefield(player1, bear1Card);
        harness.addToBattlefield(player1, bear2Card);
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        List<Permanent> bf = harness.getGameData().playerBattlefields.get(player1.getId());
        UUID id1 = bf.get(0).getId();
        UUID id2 = bf.get(1).getId();

        harness.castInstant(player1, 0, List.of(id1, id2));

        // Remove both targets before resolution
        harness.getGameData().playerBattlefields.get(player1.getId()).clear();

        harness.passBothPriorities();

        // Spell should fizzle
        assertThat(harness.getGameData().stack).isEmpty();
        assertThat(harness.getGameData().gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
        // Card should go to graveyard even when fizzled
        harness.assertInGraveyard(player1, "Appeal to Eirdu");
    }

    @Test
    @DisplayName("Spell partially resolves when one of two targets removed")
    void partiallyResolvesWhenOneTargetRemoved() {
        GrizzlyBears bear1Card = new GrizzlyBears();
        GrizzlyBears bear2Card = new GrizzlyBears();
        harness.addToBattlefield(player1, bear1Card);
        harness.addToBattlefield(player1, bear2Card);
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        List<Permanent> bf = harness.getGameData().playerBattlefields.get(player1.getId());
        UUID id1 = bf.get(0).getId();
        UUID id2 = bf.get(1).getId();

        harness.castInstant(player1, 0, List.of(id1, id2));

        // Remove only the first target before resolution
        harness.getGameData().playerBattlefields.get(player1.getId()).removeFirst();

        harness.passBothPriorities();

        // Spell should partially resolve — second creature gets boost
        bf = harness.getGameData().playerBattlefields.get(player1.getId());
        assertThat(bf).hasSize(1);
        assertThat(PermanentGrants.powerBoostOf(gd, bf.getFirst())).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bf.getFirst())).isEqualTo(1);
    }

    @Test
    @DisplayName("Card shows as playable with convoke when insufficient mana but enough creatures")
    void showsPlayableWithConvoke() {
        GrizzlyBears bear1 = new GrizzlyBears();
        GrizzlyBears bear2 = new GrizzlyBears();
        GrizzlyBears bear3 = new GrizzlyBears();
        harness.addToBattlefield(player1, bear1);
        harness.addToBattlefield(player1, bear2);
        harness.addToBattlefield(player1, bear3);
        harness.setHand(player1, List.of(new AppealToEirdu()));
        // Only 1 mana, but 3 untapped creatures = 4 total = enough for {3}{W}
        harness.addMana(player1, ManaColor.WHITE, 1);

        GameData gd = harness.getGameData();
        // The card should be playable (index 0)
        // We verify by attempting to cast with convoke
        List<Permanent> bf = gd.playerBattlefields.get(player1.getId());
        UUID targetId = bf.get(0).getId();
        UUID convokeId1 = bf.get(1).getId();
        UUID convokeId2 = bf.get(2).getId();

        // This should not throw - card is castable with convoke
        harness.castInstantWithConvoke(player1, 0, List.of(targetId),
                List.of(targetId, convokeId1, convokeId2));

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Appeal to Eirdu");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new SpringleafDrum());
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                List.of(creature.getId(), artifact.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Appeal to Eirdu");
    }

    @Test
    @DisplayName("Cannot tap an opponent's creature for convoke")
    void cannotConvokeWithOpponentsCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.castInstantWithConvoke(player1, 0,
                List.of(target.getId()), List.of(opposingCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(opposingCreature.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Appeal to Eirdu");
    }

    @Test
    @DisplayName("A nonwhite creature tapped for convoke cannot pay {W}")
    void nonwhiteConvokeCreatureCannotPayWhite() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castInstantWithConvoke(player1, 0,
                List.of(creature.getId()), List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(creature.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Appeal to Eirdu");
    }

    @Test
    @DisplayName("Cannot tap the same creature more than once for convoke")
    void cannotConvokeWithTheSameCreatureMoreThanOnce() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstantWithConvoke(player1, 0,
                List.of(creature.getId()),
                List.of(creature.getId(), creature.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(creature.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Appeal to Eirdu");
    }

    @Test
    @DisplayName("Can boost creatures of both players, and the boosts end at cleanup")
    void boostsCreaturesOfBothPlayersUntilCleanup() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castAndResolveInstant(player1, 0,
                List.of(ownCreature.getId(), opposingCreature.getId()));

        for (Permanent creature : List.of(ownCreature, opposingCreature)) {
            assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
        }

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        for (Permanent creature : List.of(ownCreature, opposingCreature)) {
            assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        }
    }

    @Test
    @DisplayName("Cannot choose the same creature as both targets")
    void cannotSelectTheSameTargetTwice() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                List.of(creature.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Appeal to Eirdu");
    }

    @Test
    @DisplayName("Cannot be cast without a target")
    void requiresAtLeastOneTarget() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, List.<UUID>of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Appeal to Eirdu");
    }

    @Test
    @DisplayName("Cannot target three creatures")
    void cannotTargetThreeCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent third = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealToEirdu()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                List.of(first.getId(), second.getId(), third.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Appeal to Eirdu");
    }
}

