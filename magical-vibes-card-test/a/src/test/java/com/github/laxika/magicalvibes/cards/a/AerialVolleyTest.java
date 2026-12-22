package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SuntailHawk;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AerialVolley.class, AirElemental.class, SuntailHawk.class, Ornithopter.class, SoulWarden.class})
class AerialVolleyTest extends BaseCardTest {

    @Test
    @DisplayName("Cannot be cast without any target")
    void cannotBeCastWithoutTargets() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addToBattlefield(player2, new AirElemental());

        assertThatThrownBy(() -> harness.castInstant(player1, 0, Map.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Deals all 3 damage to a single creature with flying")
    void deals3DamageToSingleFlyer() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        harness.castInstant(player1, 0, Map.of(target.getId(), 3));
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(p -> p.getId().equals(target.getId()));
    }

    @Test
    @DisplayName("Divides the damage among three creatures with flying")
    void dividesDamageAmongThreeFlyers() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        Permanent hawk = harness.addToBattlefieldAndReturn(player2, new SuntailHawk());
        Permanent thopter = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        Permanent elemental = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        harness.castInstant(player1, 0, Map.of(
                hawk.getId(), 1,
                thopter.getId(), 1,
                elemental.getId(), 1
        ));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(hawk.getId()))
                .anyMatch(p -> p.getId().equals(thopter.getId()))
                .anyMatch(p -> p.getId().equals(elemental.getId()));
        assertThat(elemental.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot target a creature without flying")
    void cannotTargetCreatureWithoutFlying() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        Permanent ground = harness.addToBattlefieldAndReturn(player2, new SoulWarden());

        assertThatThrownBy(() ->
                harness.castInstant(player1, 0, Map.of(ground.getId(), 3))
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The divided damage must total exactly 3")
    void damageAssignmentsMustSumTo3() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        assertThatThrownBy(() ->
                harness.castInstant(player1, 0, Map.of(target.getId(), 2))
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Deals no damage to a target that gains hexproof but still damages the legal target")
    void skipsTargetThatGainsHexproofBeforeResolution() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        Permanent protectedTarget = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        Permanent legalTarget = harness.addToBattlefieldAndReturn(player2, new SuntailHawk());

        harness.castInstant(player1, 0,
                Map.of(protectedTarget.getId(), 2, legalTarget.getId(), 1));
        PermanentGrants.keywordUntilEndOfTurn(gd, protectedTarget, Keyword.HEXPROOF);
        harness.passBothPriorities();

        assertThat(protectedTarget.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(legalTarget.getId()));
    }

    @Test
    @DisplayName("Can divide the damage between its controller's and an opponent's creatures with flying")
    void dividesDamageBetweenOwnAndOpposingFlyers() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        Permanent own = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        harness.castInstant(player1, 0, Map.of(own.getId(), 1, opposing.getId(), 2));
        harness.passBothPriorities();

        assertThat(own.getMarkedDamage()).isEqualTo(1);
        assertThat(opposing.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Each target must be assigned at least 1 damage")
    void cannotAssignZeroDamageToATarget() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        Permanent first = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                Map.of(first.getId(), 3, second.getId(), 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a player")
    void cannotTargetAPlayer() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, Map.of(player2.getId(), 3)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Keeps the original division when a target loses flying before resolution")
    void doesNotRedistributeDamageWhenATargetLosesFlying() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        Permanent illegal = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        Permanent legal = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        harness.castInstant(player1, 0, Map.of(illegal.getId(), 2, legal.getId(), 1));
        PermanentGrants.removeKeywordUntilEndOfTurn(gd, illegal, Keyword.FLYING);
        harness.passBothPriorities();

        assertThat(illegal.getMarkedDamage()).isZero();
        assertThat(legal.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Deals no damage and goes to the graveyard when every target becomes illegal")
    void doesNotDealDamageWhenAllTargetsBecomeIllegal() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of(new AerialVolley()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());

        harness.castInstant(player1, 0, Map.of(target.getId(), 3));
        PermanentGrants.keywordUntilEndOfTurn(gd, target, Keyword.HEXPROOF);
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Aerial Volley");
    }
}
