package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EnchantedEvening;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HopefulEidolon;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({ArmamentOfNyx.class, EnchantedEvening.class, FountainOfYouth.class, GrizzlyBears.class,
        HopefulEidolon.class, Humble.class, LightningBolt.class, ProdigalPyromancer.class})
class ArmamentOfNyxTest extends BaseCardTest {

    private Permanent attachArmament(Permanent creature) {
        Permanent armament = harness.addToBattlefieldAndReturn(player1, new ArmamentOfNyx());
        armament.setAttachedTo(creature.getId());
        return armament;
    }

    @Test
    @DisplayName("Enchantment creature enchanted with Armament of Nyx has double strike")
    void enchantmentCreatureGetsDoubleStrike() {
        Permanent eidolon = harness.addToBattlefieldAndReturn(player1, new HopefulEidolon());

        attachArmament(eidolon);

        assertThat(gqs.hasKeyword(gd, eidolon, Keyword.DOUBLE_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Enchantment creature enchanted with Armament of Nyx deals double strike damage")
    void enchantmentCreatureDealsDoubleStrikeDamage() {
        harness.setLife(player2, 20);
        Permanent eidolon = addCreatureReady(player1, new HopefulEidolon());
        eidolon.setAttacking(true);
        attachArmament(eidolon);
        int power = gqs.getEffectivePower(gd, eidolon);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20 - 2 * power);
    }

    @Test
    @DisplayName("Non-enchantment creature enchanted with Armament of Nyx deals no damage")
    void nonEnchantmentCreatureDealsNoDamage() {
        harness.setLife(player2, 20);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setAttacking(true);
        attachArmament(bears);

        assertThat(gqs.hasKeyword(gd, bears, Keyword.DOUBLE_STRIKE)).isFalse();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
        gs.declareBlockers(gd, player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Damage to a non-enchantment creature enchanted with Armament of Nyx is not prevented")
    void damageToNonEnchantmentCreatureStillApplies() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        attachArmament(bears);

        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Armament of Nyx can target only a creature")
    void cannotTargetNonCreature() {
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.setHand(player1, List.of(new ArmamentOfNyx()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        Permanent artifact = findPermanent(player1, "Fountain of Youth");

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Armament of Nyx resolves attached to an opponent's creature")
    void canEnchantOpponentsCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ArmamentOfNyx()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castEnchantment(player1, 0, bears.getId());
        harness.passBothPriorities();

        Permanent armament = findPermanent(player1, "Armament of Nyx");
        assertThat(armament.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DOUBLE_STRIKE)).isFalse();

        bears.setAttacking(true);
        harness.setLife(player1, 20);
        resolveCombat(player2);

        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Noncombat damage dealt by the enchanted creature to a player is prevented")
    void preventsActivatedAbilityDamageToPlayer() {
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
        attachArmament(pyromancer);
        harness.setLife(player2, 20);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Noncombat damage dealt by the enchanted creature to a creature is prevented")
    void preventsActivatedAbilityDamageToCreature() {
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
        attachArmament(pyromancer);
        Permanent eidolon = harness.addToBattlefieldAndReturn(player2, new HopefulEidolon());

        harness.activateAbility(player1, 0, null, eidolon.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Hopeful Eidolon");
    }

    @Test
    @DisplayName("Double strike ends when Armament of Nyx leaves the battlefield")
    void doubleStrikeEndsWhenAuraLeaves() {
        Permanent eidolon = harness.addToBattlefieldAndReturn(player1, new HopefulEidolon());
        Permanent armament = attachArmament(eidolon);
        assertThat(gqs.hasKeyword(gd, eidolon, Keyword.DOUBLE_STRIKE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(armament);

        assertThat(gqs.hasKeyword(gd, eidolon, Keyword.DOUBLE_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("The effect changes when the enchanted creature becomes an enchantment and when it stops being one")
    void effectFollowsEnchantmentTypeChanges() {
        Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
        attachArmament(pyromancer);
        harness.setLife(player2, 20);
        assertThat(gqs.hasKeyword(gd, pyromancer, Keyword.DOUBLE_STRIKE)).isFalse();

        Permanent evening = harness.addToBattlefieldAndReturn(player2, new EnchantedEvening());

        assertThat(gqs.hasKeyword(gd, pyromancer, Keyword.DOUBLE_STRIKE)).isTrue();
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 19);

        gd.playerBattlefields.get(player2.getId()).remove(evening);
        pyromancer.untap();

        assertThat(gqs.hasKeyword(gd, pyromancer, Keyword.DOUBLE_STRIKE)).isFalse();
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("A later effect that makes the enchanted enchantment creature lose all abilities removes double strike")
    void laterAbilityLossRemovesDoubleStrike() {
        Permanent eidolon = harness.addToBattlefieldAndReturn(player1, new HopefulEidolon());
        attachArmament(eidolon);
        assertThat(gqs.hasKeyword(gd, eidolon, Keyword.DOUBLE_STRIKE)).isTrue();

        harness.setHand(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, eidolon.getId());

        assertThat(gqs.hasKeyword(gd, eidolon, Keyword.LIFELINK)).isFalse();
        assertThat(gqs.hasKeyword(gd, eidolon, Keyword.DOUBLE_STRIKE)).isFalse();
    }
}
