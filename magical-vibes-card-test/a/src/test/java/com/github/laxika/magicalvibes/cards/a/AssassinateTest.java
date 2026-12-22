package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.cards.b.BenalishCavalry;
import com.github.laxika.magicalvibes.cards.d.DrudgeSkeletons;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.StuffyDoll;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Assassinate.class, BenalishCavalry.class, DrudgeSkeletons.class, Forest.class, StuffyDoll.class})
class AssassinateTest extends BaseCardTest {

    // ===== Casting =====

    @Test
    @DisplayName("Casting Assassinate targeting a tapped creature puts it on the stack")
    void castingPutsOnStack() {
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());
        tappedCreature.tap();

        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, tappedCreature.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getTargetId()).isEqualTo(tappedCreature.getId());
    }

    @Test
    @DisplayName("Cannot target an untapped creature")
    void cannotTargetUntappedCreature() {
        // Add a tapped creature as valid target so spell is playable
        Permanent tappedValid = harness.addToBattlefieldAndReturn(player1, new BenalishCavalry());
        tappedValid.tap();

        Permanent untappedCreature = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());

        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, untappedCreature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped");
    }

    @Test
    @DisplayName("Cannot target a tapped noncreature")
    void cannotTargetTappedNonCreature() {
        // Add a tapped creature as valid target so spell is playable
        Permanent tappedValid = harness.addToBattlefieldAndReturn(player1, new BenalishCavalry());
        tappedValid.tap();

        Permanent tappedLand = harness.addToBattlefieldAndReturn(player2, new Forest());
        tappedLand.tap();

        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, tappedLand.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped creature");
    }

    // ===== Resolving =====

    @Test
    @DisplayName("Resolving destroys target tapped creature")
    void resolvingDestroysTargetTappedCreature() {
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());
        tappedCreature.tap();

        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, 0, tappedCreature.getId());

        harness.assertNotOnBattlefield(player2, "Benalish Cavalry");
        harness.assertInGraveyard(player2, "Benalish Cavalry");
    }

    @Test
    @DisplayName("Can destroy own tapped creature")
    void canDestroyOwnTappedCreature() {
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player1, new BenalishCavalry());
        tappedCreature.tap();

        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, 0, tappedCreature.getId());

        harness.assertNotOnBattlefield(player1, "Benalish Cavalry");
        harness.assertInGraveyard(player1, "Benalish Cavalry");
    }

    @Test
    @DisplayName("Does not destroy an indestructible tapped creature")
    void doesNotDestroyIndestructibleTappedCreature() {
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player2, new StuffyDoll());
        tappedCreature.tap();

        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, tappedCreature.getId());

        harness.assertOnBattlefield(player2, "Stuffy Doll");
        harness.assertNotInGraveyard(player2, "Stuffy Doll");
    }

    @Test
    @DisplayName("A creature regenerated in response survives and stays tapped")
    void regenerationInResponseSavesTarget() {
        Permanent skeletons = addCreatureReady(player2, new DrudgeSkeletons());
        skeletons.tap();
        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castSorcery(player1, 0, skeletons.getId());
        harness.passPriority(player1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        assertThat(gd.regenerationShieldCount(skeletons.getId())).isEqualTo(1);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Drudge Skeletons");
        harness.assertNotInGraveyard(player2, "Drudge Skeletons");
        assertThat(skeletons.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(skeletons.getId())).isZero();
        harness.assertInGraveyard(player1, "Assassinate");
    }

    @Test
    @DisplayName("Assassinate goes to graveyard after resolving")
    void assassinateGoesToGraveyardAfterResolving() {
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());
        tappedCreature.tap();

        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, 0, tappedCreature.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Assassinate");
    }

    // ===== Fizzle =====

    @Test
    @DisplayName("Fizzles if target creature is removed before resolution")
    void fizzlesIfTargetRemoved() {
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());
        tappedCreature.tap();

        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, tappedCreature.getId());

        // Remove target before resolution
        harness.getGameData().playerBattlefields.get(player2.getId()).clear();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
        // Assassinate still goes to graveyard
        harness.assertInGraveyard(player1, "Assassinate");
    }

    @Test
    @DisplayName("Fizzles if target creature becomes untapped before resolution")
    void fizzlesIfTargetBecomesUntapped() {
        Permanent tappedCreature = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());
        tappedCreature.tap();

        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, tappedCreature.getId());

        // Untap the target before resolution
        tappedCreature.untap();

        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        // Spell fizzles — creature survives
        harness.assertOnBattlefield(player2, "Benalish Cavalry");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
        // Assassinate still goes to graveyard
        harness.assertInGraveyard(player1, "Assassinate");
    }

    @Test
    @DisplayName("Destroys a target that becomes untapped and tapped again before resolution")
    void destroysTargetTappedAgainBeforeResolution() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BenalishCavalry());
        target.tap();
        harness.setHand(player1, List.of(new Assassinate()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, target.getId());
        target.untap();
        target.tap();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Benalish Cavalry");
        harness.assertInGraveyard(player2, "Benalish Cavalry");
        harness.assertInGraveyard(player1, "Assassinate");
        assertThat(gd.stack).isEmpty();
    }
}

