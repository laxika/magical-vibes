package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BloodhunterBat;
import com.github.laxika.magicalvibes.cards.c.CripplingBlight;
import com.github.laxika.magicalvibes.cards.i.Imperiosaur;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.SearingSpear;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.cards.w.WindDrake;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AkromasMemorial.class, BloodhunterBat.class, CripplingBlight.class, Imperiosaur.class,
        MarchOfTheMachines.class, Murder.class, SearingSpear.class, TurnToFrog.class, WindDrake.class})
class AkromasMemorialTest extends BaseCardTest {

    private static final List<Keyword> GRANTED = List.of(
            Keyword.FLYING, Keyword.FIRST_STRIKE, Keyword.VIGILANCE, Keyword.TRAMPLE, Keyword.HASTE);

    @Test
    @DisplayName("A noncreature Memorial does not grant itself protection")
    void doesNotProtectNoncreatureMemorial() {
        Permanent memorial = harness.addToBattlefieldAndReturn(player1, new AkromasMemorial());

        assertThat(gqs.isCreature(gd, memorial)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, memorial, CardColor.BLACK)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, memorial, CardColor.RED)).isFalse();
        for (Keyword keyword : GRANTED) {
            assertThat(gqs.hasKeyword(gd, memorial, keyword)).as(keyword.name()).isFalse();
        }
    }

    @Test
    @DisplayName("Creatures entering after the Memorial gain its abilities immediately")
    void grantsAbilitiesToLaterCreatures() {
        harness.addToBattlefield(player1, new AkromasMemorial());
        Permanent creature = harness.enterBattlefieldAndReturn(player1, new Imperiosaur());

        for (Keyword keyword : GRANTED) {
            assertThat(gqs.hasKeyword(gd, creature, keyword)).as(keyword.name()).isTrue();
        }
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.RED)).isTrue();
    }

    @Test
    @DisplayName("Creatures you control gain all five keywords")
    void grantsKeywordsToOwnCreatures() {
        harness.addToBattlefield(player1, new AkromasMemorial());
        harness.addToBattlefield(player1, new Imperiosaur());

        Permanent creature = findPermanent(player1, "Imperiosaur");
        for (Keyword keyword : GRANTED) {
            assertThat(gqs.hasKeyword(gd, creature, keyword)).as(keyword.name()).isTrue();
        }
    }

    @Test
    @DisplayName("Creatures you control have protection from black and from red")
    void grantsProtectionFromBlackAndRed() {
        harness.addToBattlefield(player1, new AkromasMemorial());
        harness.addToBattlefield(player1, new Imperiosaur());

        Permanent creature = findPermanent(player1, "Imperiosaur");
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.RED)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.GREEN)).isFalse();
    }

    @Test
    @DisplayName("Opponent's creatures get nothing")
    void doesNotAffectOpponentCreatures() {
        harness.addToBattlefield(player1, new AkromasMemorial());
        harness.addToBattlefield(player2, new Imperiosaur());

        Permanent creature = findPermanent(player2, "Imperiosaur");
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Also grants its abilities when the Memorial becomes a creature")
    void grantsAbilitiesToAnimatedMemorial() {
        harness.addToBattlefield(player1, new AkromasMemorial());
        harness.addToBattlefield(player1, new MarchOfTheMachines());

        Permanent memorial = findPermanent(player1, "Akroma's Memorial");
        assertThat(gqs.isCreature(gd, memorial)).isTrue();
        assertThat(gqs.hasKeyword(gd, memorial, Keyword.FLYING)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, memorial, CardColor.RED)).isTrue();
    }

    @Test
    @DisplayName("Grants wear off when the Memorial leaves the battlefield")
    void grantsEndWhenMemorialLeaves() {
        Permanent memorial = harness.addToBattlefieldAndReturn(player1, new AkromasMemorial());
        harness.addToBattlefield(player1, new Imperiosaur());

        Permanent creature = findPermanent(player1, "Imperiosaur");
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();

        harness.inMutationScope(() -> harness.departures().toGraveyard(gd, memorial));

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.BLACK)).isFalse();
    }

    @Test
    @DisplayName("Does not change power or toughness")
    void doesNotBoostPowerToughness() {
        harness.addToBattlefield(player1, new AkromasMemorial());
        harness.addToBattlefield(player1, new Imperiosaur());

        Permanent creature = findPermanent(player1, "Imperiosaur");
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(5);
    }

    @Test
    @DisplayName("A black spell can't target a creature the Memorial's controller controls")
    void blackSpellCannotTargetProtectedCreature() {
        harness.addToBattlefield(player2, new AkromasMemorial());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new Imperiosaur());
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection from black");
    }

    @Test
    @DisplayName("A red spell does nothing when the Memorial enters before it resolves")
    void redSpellTargetBecomesIllegal() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new Imperiosaur());
        harness.setHand(player1, List.of(new SearingSpear()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, creature.getId());
        harness.addToBattlefield(player2, new AkromasMemorial());

        harness.passBothPriorities();

        assertThat(creature.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player1, "Searing Spear");
    }

    @Test
    @DisplayName("A black Aura is put into its owner's graveyard when the Memorial enters")
    void attachedBlackAuraFallsOff() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new Imperiosaur());
        harness.setHand(player1, List.of(new CripplingBlight(), new AkromasMemorial()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Crippling Blight");

        harness.addMana(player1, ManaColor.COLORLESS, 7);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Crippling Blight");
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
    }

    @Test
    @DisplayName("A summoning-sick creature attacks without tapping and tramples over a flying blocker it kills first")
    void grantedKeywordsWorkInCombat() {
        harness.addToBattlefield(player1, new AkromasMemorial());
        Permanent attacker = harness.enterBattlefieldAndReturn(player1, new Imperiosaur());
        Permanent blocker = addCreatureReady(player2, new WindDrake());

        declareAttackersAndPrepareBlockers(List.of(1));
        assertThat(attacker.isAttacking()).isTrue();
        assertThat(attacker.isTapped()).isFalse();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        resolveCombat();
        if (gd.interaction.activeInteraction(PendingInteraction.CombatDamageAssignment.class) != null) {
            harness.handleCombatDamageAssigned(player1, 1, Map.of(blocker.getId(), 2, player2.getId(), 3));
        }

        harness.assertInGraveyard(player2, "Wind Drake");
        harness.assertLife(player2, 17);
        assertThat(attacker.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A black creature with flying can't block a creature you control")
    void blackFlyerCannotBlock() {
        harness.addToBattlefield(player1, new AkromasMemorial());
        addCreatureReady(player1, new Imperiosaur());
        addCreatureReady(player2, new BloodhunterBat());

        declareAttackersAndPrepareBlockers(List.of(1));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("protection");
    }

    @Test
    @DisplayName("A creature that loses all abilities after the Memorial entered loses the granted abilities")
    void laterAbilityLossRemovesGrants() {
        harness.addToBattlefield(player1, new AkromasMemorial());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new Imperiosaur());
        castTurnToFrog(creature);

        for (Keyword keyword : GRANTED) {
            assertThat(gqs.hasKeyword(gd, creature, keyword)).as(keyword.name()).isFalse();
        }
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.BLACK)).isFalse();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.RED)).isFalse();
    }

    @Test
    @DisplayName("A creature that lost all abilities before the Memorial entered still gains the granted abilities")
    void grantsApplyAfterEarlierAbilityLoss() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new Imperiosaur());
        castTurnToFrog(creature);
        harness.enterBattlefieldAndReturn(player1, new AkromasMemorial());

        for (Keyword keyword : GRANTED) {
            assertThat(gqs.hasKeyword(gd, creature, keyword)).as(keyword.name()).isTrue();
        }
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.BLACK)).isTrue();
        assertThat(gqs.protectionRules().hasProtectionFrom(gd, creature, CardColor.RED)).isTrue();
    }

    private void castTurnToFrog(Permanent target) {
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }
}
