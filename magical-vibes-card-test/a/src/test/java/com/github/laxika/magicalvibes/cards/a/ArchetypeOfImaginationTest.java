package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.FavorableWinds;
import com.github.laxika.magicalvibes.cards.g.GreatHart;
import com.github.laxika.magicalvibes.cards.h.Hydroform;
import com.github.laxika.magicalvibes.cards.m.MantaRiders;
import com.github.laxika.magicalvibes.cards.m.MistDragon;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.StratusWalk;
import com.github.laxika.magicalvibes.cards.v.ValkyriesCall;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArchetypeOfImagination.class, MantaRiders.class, AvenWindreader.class, GreatHart.class,
        StratusWalk.class, FavorableWinds.class, DryadArbor.class, Hydroform.class,
        MistDragon.class, ValkyriesCall.class, Murder.class})
class ArchetypeOfImaginationTest extends BaseCardTest {

    @Test
    @DisplayName("Gives your creatures flying and removes it from opposing creatures")
    void givesFlyingToOwnCreaturesAndRemovesItFromOpponents() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent ownCreature = addCreatureReady(player1, new MantaRiders());
        Permanent opposingCreature = addCreatureReady(player2, new AvenWindreader());

        assertThat(gqs.hasKeyword(gd, archetype, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Prevents an opposing creature from gaining flying")
    void preventsOpposingCreatureFromGainingFlying() {
        addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent opposingRiders = addCreatureReady(player2, new MantaRiders());
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, opposingRiders, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("A prevented one-shot flying grant does not appear after the restriction leaves")
    void preventedGrantDoesNotAppearAfterRestrictionLeaves() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent opposingRiders = addCreatureReady(player2, new MantaRiders());
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, opposingRiders, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Opposing Archetypes prevent flying on both sides")
    void opposingArchetypesPreventFlyingOnBothSides() {
        Permanent first = addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent second = addCreatureReady(player2, new ArchetypeOfImagination());

        assertThat(gqs.hasKeyword(gd, first, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, second, Keyword.FLYING)).isFalse();

        gd.playerBattlefields.get(player2.getId()).remove(second);

        assertThat(gqs.hasKeyword(gd, first, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Printed flying returns and granted flying ends when Archetype leaves")
    void sourceLeavingRestoresPrintedFlyingAndEndsOwnGrant() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent ownCreature = addCreatureReady(player1, new MantaRiders());
        Permanent opposingCreature = addCreatureReady(player2, new AvenWindreader());

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.FLYING)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("A flying grant created before Archetype returns after it leaves")
    void existingTemporaryGrantReturnsAfterRestrictionLeaves() {
        Permanent opposingRiders = addCreatureReady(player2, new MantaRiders());
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, opposingRiders, Keyword.FLYING)).isTrue();

        Permanent archetype = addCreatureReady(player1, new ArchetypeOfImagination());
        assertThat(gqs.hasKeyword(gd, opposingRiders, Keyword.FLYING)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, opposingRiders, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("An Aura that enters later grants an opposing creature flying only once Archetype leaves")
    void laterAuraGrantAppliesOnlyAfterArchetypeLeaves() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent opposingHart = addCreatureReady(player2, new GreatHart());

        castStratusWalkOn(opposingHart);

        assertThat(gqs.hasKeyword(gd, opposingHart, Keyword.FLYING)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, opposingHart, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("An opposing creature whose later Aura can't give it flying gets no bonus for creatures with flying")
    void blockedAuraGrantDoesNotCountAsFlyingForBoosts() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent opposingHart = addCreatureReady(player2, new GreatHart());
        harness.addToBattlefield(player2, new FavorableWinds());

        castStratusWalkOn(opposingHart);

        assertThat(gqs.getEffectivePower(gd, opposingHart)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opposingHart)).isEqualTo(4);

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.getEffectivePower(gd, opposingHart)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, opposingHart)).isEqualTo(5);
    }

    @Test
    @DisplayName("Flying from an animation that resolved under Archetype does not appear after Archetype leaves")
    void preventedAnimationFlyingDoesNotAppearAfterArchetypeLeaves() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent opposingArbor = addCreatureReady(player2, new DryadArbor());
        harness.setHand(player1, List.of(new Hydroform()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, opposingArbor.getId());

        assertThat(gqs.getEffectivePower(gd, opposingArbor)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, opposingArbor)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, opposingArbor, Keyword.FLYING)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.getEffectivePower(gd, opposingArbor)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, opposingArbor, Keyword.FLYING)).isFalse();
    }

    private void castStratusWalkOn(Permanent creature) {
        harness.setHand(player1, List.of(new StratusWalk()));
        harness.setLibrary(player1, List.of(new GreatHart()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castEnchantment(player1, 0, creature.getId());
        resolveAllTriggers();
    }

    @Test
    @DisplayName("An indefinite flying gain that was prevented does not appear after Archetype leaves")
    void preventedIndefiniteFlyingDoesNotAppearLater() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent dragon = addCreatureReady(player2, new MistDragon());

        harness.activateAbility(player2, 0, 0, null, null);
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, dragon, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("A creature returned under Archetype doesn't gain flying, now or after Archetype leaves")
    void creatureReturnedUnderArchetypeDoesNotGainFlying() {
        Permanent archetype = addCreatureReady(player1, new ArchetypeOfImagination());
        Permanent hart = addCreatureReady(player2, new GreatHart());
        harness.addToBattlefield(player2, new ValkyriesCall());
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, hart.getId());
        harness.passBothPriorities();

        Permanent returned = findPermanent(player2, "Great Hart");
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, returned, Keyword.FLYING)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(archetype);

        assertThat(gqs.hasKeyword(gd, returned, Keyword.FLYING)).isFalse();
    }
}
