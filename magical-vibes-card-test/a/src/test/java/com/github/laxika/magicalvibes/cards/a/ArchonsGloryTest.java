package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.CandyTrail;
import com.github.laxika.magicalvibes.cards.b.BesottedKnight;
import com.github.laxika.magicalvibes.cards.e.ErtaisTrickery;
import com.github.laxika.magicalvibes.cards.h.HopefulVigil;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.cards.v.VirtueOfLoyalty;
import com.github.laxika.magicalvibes.cards.z.RoostOfDrakes;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchonsGlory.class, CandyTrail.class, BesottedKnight.class,
        HopefulVigil.class, VirtueOfLoyalty.class, RoostOfDrakes.class,
        ErtaisTrickery.class, Twincast.class})
class ArchonsGloryTest extends BaseCardTest {

    @Test
    @DisplayName("Without bargain the target creature gets only +2/+2")
    void withoutBargainBoostsTargetCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());

        castArchonsGlory(target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isFalse();
    }

    @Test
    @DisplayName("Bargain can be declined while an eligible artifact is available, and the boost wears off")
    void canDeclineBargainWhenAnEligibleArtifactIsAvailable() {
        harness.addToBattlefield(player1, new CandyTrail());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());

        castArchonsGlory(target.getId());

        harness.assertOnBattlefield(player1, "Candy Trail");
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isFalse();
        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
    }

    @Test
    @DisplayName("Cannot bargain without choosing a permanent to sacrifice")
    void cannotBargainWithoutChoosingASacrifice() {
        harness.addToBattlefield(player1, new CandyTrail());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castKickedInstant(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Archon's Glory");
        harness.assertOnBattlefield(player1, "Candy Trail");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Bargaining with an artifact also grants flying and lifelink")
    void withBargainSacrificesArtifactAndGrantsFlyingAndLifelink() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new CandyTrail());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castKickedInstantWithSacrifice(player1, 0, target.getId(), sacrifice.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).noneMatch(p -> p.getId().equals(sacrifice.getId()));
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("The boost, flying and lifelink wear off at end of turn")
    void bargainKeywordsAndBoostWearOffAtEndOfTurn() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new CandyTrail());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castKickedInstantWithSacrifice(player1, 0, target.getId(), sacrifice.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isFalse();
    }

    @Test
    @DisplayName("Cannot bargain by sacrificing a nontoken creature that isn't an artifact or enchantment")
    void cannotBargainBySacrificingACreature() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castKickedInstantWithSacrifice(
                player1, 0, target.getId(), sacrifice.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreaturePermanent() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new CandyTrail());
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can bargain by sacrificing an enchantment")
    void withBargainSacrificesEnchantment() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new VirtueOfLoyalty());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castKickedInstantWithSacrifice(player1, 0, target.getId(), sacrifice.getId());
        harness.assertInGraveyard(player1, "Virtue of Loyalty");
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("Can bargain by sacrificing a creature token that isn't an artifact or enchantment")
    void withBargainSacrificesNonArtifactNonEnchantmentCreatureToken() {
        Permanent sacrifice = createKnightToken();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BesottedKnight());
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castKickedInstantWithSacrifice(player1, 0, target.getId(), sacrifice.getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getId().equals(sacrifice.getId()));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("The targeted token can be sacrificed to bargain, and the spell then doesn't resolve")
    void canSacrificeTargetTokenAndSpellDoesNotResolve() {
        Permanent target = createKnightToken();
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castKickedInstantWithSacrifice(player1, 0, target.getId(), target.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getId().equals(target.getId()));
        harness.assertInGraveyard(player1, "Archon's Glory");
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot bargain by sacrificing an opponent's artifact")
    void cannotBargainBySacrificingOpponentsArtifact() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player2, new CandyTrail());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castKickedInstantWithSacrifice(
                player1, 0, target.getId(), sacrifice.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player2, "Candy Trail");
        harness.assertInHand(player1, "Archon's Glory");
    }

    @Test
    @DisplayName("Bargaining doesn't trigger abilities that trigger on casting a kicked spell")
    void bargainDoesNotTriggerAbilitiesForCastingKickedSpells() {
        harness.addToBattlefield(player1, new RoostOfDrakes());
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new CandyTrail());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castKickedInstantWithSacrifice(player1, 0, target.getId(), sacrifice.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().isToken());
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("A bargained spell isn't kicked, so Ertai's Trickery doesn't counter it")
    void bargainedSpellIsNotCounteredByErtaisTrickery() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new CandyTrail());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());
        ArchonsGlory glory = new ArchonsGlory();
        harness.setHand(player1, List.of(glory));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.setHand(player2, List.of(new ErtaisTrickery()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castKickedInstantWithSacrifice(player1, 0, target.getId(), sacrifice.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, glory.getId());

        harness.assertInGraveyard(player2, "Ertai's Trickery");
        harness.assertNotInGraveyard(player1, "Archon's Glory");
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("A copy of a bargained Archon's Glory is also bargained")
    void copyOfBargainedSpellIsBargained() {
        Permanent sacrifice = harness.addToBattlefieldAndReturn(player1, new CandyTrail());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BesottedKnight());
        ArchonsGlory glory = new ArchonsGlory();
        harness.setHand(player1, List.of(glory));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.setHand(player2, List.of(new Twincast()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castKickedInstantWithSacrifice(player1, 0, target.getId(), sacrifice.getId());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, glory.getId());
        harness.handleMayAbilityChosen(player2, false);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
    }

    private Permanent createKnightToken() {
        harness.setHand(player1, List.of(new HopefulVigil()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken())
                .findFirst().orElseThrow();
    }

    private void castArchonsGlory(UUID targetId) {
        harness.setHand(player1, List.of(new ArchonsGlory()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, targetId);
    }
}
