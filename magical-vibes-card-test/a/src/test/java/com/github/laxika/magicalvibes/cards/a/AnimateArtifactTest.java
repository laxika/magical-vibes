package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChimericStaff;
import com.github.laxika.magicalvibes.cards.c.Conservator;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MinimusContainment;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SmugglersCopter;
import com.github.laxika.magicalvibes.cards.w.WardenOfTheWall;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnimateArtifact.class, AirElemental.class, ChimericStaff.class, Conservator.class, GrizzlyBears.class,
        MinimusContainment.class, Ornithopter.class, SmugglersCopter.class, WardenOfTheWall.class})
class AnimateArtifactTest extends BaseCardTest {

    private Permanent enchant(Permanent artifact) {
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new AnimateArtifact());
        aura.setAttachedTo(artifact.getId());
        return aura;
    }

    @Test
    @DisplayName("Enchanted noncreature artifact becomes an artifact creature with P/T equal to its mana value")
    void animatesNoncreatureArtifact() {
        // Conservator costs {4}, so mana value = 4.
        Permanent conservator = harness.addToBattlefieldAndReturn(player1, new Conservator());
        enchant(conservator);

        assertThat(gqs.isArtifact(gd, conservator)).isTrue();
        assertThat(gqs.isCreature(gd, conservator)).isTrue();
        assertThat(gqs.getEffectivePower(gd, conservator)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, conservator)).isEqualTo(4);

        var bonus = gqs.computeStaticBonus(gd, conservator);
        assertThat(bonus.animatedCreature()).isTrue();
        assertThat(bonus.grantedCardTypes()).contains(CardType.CREATURE);
    }

    @Test
    @DisplayName("Can be cast targeting an opponent's artifact and animates it on resolution")
    void canCastOnArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Conservator());
        harness.setHand(player1, List.of(new AnimateArtifact()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castEnchantment(player1, 0, artifact.getId());
        harness.passBothPriorities();

        assertThat(gqs.isArtifact(gd, artifact)).isTrue();
        assertThat(gqs.isCreature(gd, artifact)).isTrue();
        assertThat(gqs.getEffectivePower(gd, artifact)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, artifact)).isEqualTo(4);
    }

    @Test
    @DisplayName("Animates an artifact an opponent controls")
    void animatesOpponentsArtifact() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new Conservator());
        enchant(artifact);

        assertThat(gqs.isCreature(gd, artifact)).isTrue();
        assertThat(gqs.getEffectivePower(gd, artifact)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, artifact)).isEqualTo(4);
    }

    @Test
    @DisplayName("Doesn't override the power and toughness of an artifact's own conditional animation")
    void doesNotOverrideAnotherCreatureAnimation() {
        Permanent warden = harness.addToBattlefieldAndReturn(player1, new WardenOfTheWall());
        enchant(warden);
        harness.forceActivePlayer(player2);

        assertThat(gqs.isCreature(gd, warden)).isTrue();
        assertThat(gqs.getEffectivePower(gd, warden)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, warden)).isEqualTo(3);
    }

    @Test
    @DisplayName("An artifact that is already a creature keeps its printed P/T")
    void doesNotAnimateArtifactCreature() {
        // Ornithopter is already a 0/2 artifact creature; the "isn't a creature" clause fails.
        Permanent thopter = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        enchant(thopter);

        assertThat(gqs.isCreature(gd, thopter)).isTrue();
        // Not overridden to its mana value (0/0); it keeps its printed 0/2.
        assertThat(gqs.getEffectiveToughness(gd, thopter)).isEqualTo(2);
        assertThat(gqs.computeStaticBonus(gd, thopter).animatedCreature()).isFalse();
    }

    @Test
    @DisplayName("Artifact reverts to a non-creature when Animate Artifact leaves the battlefield")
    void artifactRevertsWhenAuraLeaves() {
        Permanent conservator = harness.addToBattlefieldAndReturn(player1, new Conservator());
        Permanent aura = enchant(conservator);

        assertThat(gqs.isCreature(gd, conservator)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(aura);

        assertThat(gqs.isCreature(gd, conservator)).isFalse();
        assertThat(gqs.getEffectivePower(gd, conservator)).isEqualTo(0);
        assertThat(gqs.computeStaticBonus(gd, conservator).animatedCreature()).isFalse();
    }

    @Test
    @DisplayName("Cannot cast Animate Artifact targeting a non-artifact permanent")
    void cannotTargetNonArtifact() {
        harness.addToBattlefield(player1, new Conservator()); // valid target so the spell is playable
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent bears = findPermanent(player1, "Grizzly Bears");
        harness.setHand(player1, List.of(new AnimateArtifact()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an artifact");
    }

    @Test
    @DisplayName("An artifact creature with mana value 0 survives being enchanted")
    void zeroManaArtifactCreatureSurvivesResolution() {
        Permanent thopter = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        harness.setHand(player1, List.of(new AnimateArtifact()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castEnchantment(player1, 0, thopter.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Ornithopter");
        harness.assertOnBattlefield(player1, "Animate Artifact");
        assertThat(gqs.getEffectivePower(gd, thopter)).isZero();
        assertThat(gqs.getEffectiveToughness(gd, thopter)).isEqualTo(2);
    }

    @Test
    @DisplayName("Animates the artifact again when its own conditional animation stops applying")
    void animationResumesWhenOtherCreatureEffectStopsApplying() {
        Permanent warden = harness.addToBattlefieldAndReturn(player1, new WardenOfTheWall());
        enchant(warden);
        harness.forceActivePlayer(player2);

        assertThat(gqs.getEffectivePower(gd, warden)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, warden)).isEqualTo(3);

        harness.forceActivePlayer(player1);

        assertThat(gqs.isCreature(gd, warden)).isTrue();
        assertThat(gqs.getEffectivePower(gd, warden)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, warden)).isEqualTo(3);
    }

    @Test
    @DisplayName("A second Animate Artifact keeps the artifact animated when the first one leaves")
    void remainingAuraContinuesAnimationWhenFirstAuraLeaves() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new Conservator());
        Permanent firstAura = enchant(artifact);
        enchant(artifact);

        assertThat(gqs.getEffectivePower(gd, artifact)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, artifact)).isEqualTo(4);

        gd.playerBattlefields.get(player1.getId()).remove(firstAura);

        assertThat(gqs.isCreature(gd, artifact)).isTrue();
        assertThat(gqs.getEffectivePower(gd, artifact)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, artifact)).isEqualTo(4);
    }

    private void castOn(Permanent artifact) {
        harness.setHand(player1, List.of(new AnimateArtifact()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castEnchantment(player1, 0, artifact.getId());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("An enchanted artifact that then animates itself has the power and toughness of its own animation")
    void laterSelfAnimationSetsPowerAndToughness() {
        Permanent staff = harness.addToBattlefieldAndReturn(player1, new ChimericStaff());
        castOn(staff);
        assertThat(gqs.getEffectivePower(gd, staff)).isEqualTo(4);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 2, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, staff)).isTrue();
        assertThat(gqs.getEffectivePower(gd, staff)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, staff)).isEqualTo(2);
    }

    @Test
    @DisplayName("Enchanting an artifact that already animated itself doesn't change its power and toughness")
    void doesNotOverrideEarlierSelfAnimation() {
        Permanent staff = harness.addToBattlefieldAndReturn(player1, new ChimericStaff());
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.activateAbility(player1, 0, 5, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, staff)).isEqualTo(5);

        castOn(staff);

        harness.assertOnBattlefield(player1, "Animate Artifact");
        assertThat(gqs.isCreature(gd, staff)).isTrue();
        assertThat(gqs.getEffectivePower(gd, staff)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, staff)).isEqualTo(5);
    }

    @Test
    @DisplayName("Enchanting a crewed Vehicle leaves it with its printed power and toughness")
    void crewedVehicleKeepsPrintedPowerAndToughness() {
        // Smuggler's Copter is a 3/3 with mana value 2.
        Permanent copter = harness.addToBattlefieldAndReturn(player1, new SmugglersCopter());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, copter)).isTrue();

        castOn(copter);

        harness.assertOnBattlefield(player1, "Animate Artifact");
        assertThat(gqs.isCreature(gd, copter)).isTrue();
        assertThat(gqs.getEffectivePower(gd, copter)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, copter)).isEqualTo(3);
    }

    @Test
    @DisplayName("A creature card that is only a Treasure artifact is animated with P/T equal to its mana value")
    void animatesPrintedCreatureThatStoppedBeingACreature() {
        // Air Elemental is a 4/4 with mana value 5.
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Permanent containment = harness.addToBattlefieldAndReturn(player1, new MinimusContainment());
        containment.setAttachedTo(elemental.getId());
        assertThat(gqs.isCreature(gd, elemental)).isFalse();

        castOn(elemental);

        assertThat(gqs.isArtifact(gd, elemental)).isTrue();
        assertThat(gqs.isCreature(gd, elemental)).isTrue();
        assertThat(gqs.getEffectivePower(gd, elemental)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, elemental)).isEqualTo(5);
    }
}
