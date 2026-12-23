package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.cards.r.RayOfCommand;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AwakenTheSkyTyrant.class, LightningBolt.class, Disenchant.class, GrizzlyBears.class,
        ProdigalSorcerer.class, RayOfCommand.class})
class AwakenTheSkyTyrantTest extends BaseCardTest {

    @Test
    @DisplayName("Opponent damage sacrifices the enchantment and creates a Dragon token")
    void opponentDamageCreatesDragonToken() {
        var tyrant = harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(tyrant);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(1);
    }

    @Test
    @DisplayName("Damage from your own source does not trigger the enchantment")
    void ownDamageDoesNotTrigger() {
        var tyrant = harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(tyrant);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .isEmpty();
    }

    @Test
    @DisplayName("Removing the enchantment before its trigger resolves creates no token")
    void removedSourceCreatesNoToken() {
        var tyrant = harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player2, 0, player1.getId());
        assertThat(gd.stack).hasSize(1);
        harness.castAndResolveInstant(player1, 0, tyrant.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(tyrant);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).isEmpty();
    }

    @Test
    @DisplayName("Two pending damage triggers can only sacrifice the enchantment once")
    void repeatedDamageCreatesOnlyOneDragon() {
        var tyrant = harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        harness.setHand(player2, List.of(new LightningBolt(), new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveInstant(player2, 0, player1.getId());
        assertThat(gd.stack).hasSize(1);
        harness.castAndResolveInstant(player2, 0, player1.getId());
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(tyrant);
        harness.assertInGraveyard(player1, "Awaken the Sky Tyrant");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).singleElement()
                .satisfies(dragon -> {
                    assertThat(dragon.getCard().getPower()).isEqualTo(5);
                    assertThat(dragon.getCard().getToughness()).isEqualTo(5);
                    assertThat(dragon.getCard().getColor()).isEqualTo(CardColor.RED);
                    assertThat(dragon.getCard().getSubtypes()).contains(CardSubtype.DRAGON);
                    assertThat(dragon.getCard().getKeywords()).contains(Keyword.FLYING);
                });
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).isEmpty();
    }

    @Test
    @DisplayName("Two attackers dealing combat damage at once trigger it separately but create only one Dragon")
    void simultaneousCombatDamageTriggersForEachSource() {
        var tyrant = harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        for (int i = 0; i < 2; i++) {
            var attacker = addCreatureReady(player2, new GrizzlyBears());
            attacker.setAttacking(true);
            attacker.setAttackTarget(player1.getId());
        }
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.clearPriorityPassed();

        harness.resolveCombatDamage();

        harness.assertLife(player1, 16);
        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(tyrant);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
    }

    @Test
    @DisplayName("Damage an opponent's source deals to another player does not trigger the enchantment")
    void damageToOpponentDoesNotTrigger() {
        var tyrant = harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        harness.setHand(player2, List.of(new LightningBolt()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, player2.getId());

        harness.assertLife(player2, 17);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(tyrant);
    }

    @Test
    @DisplayName("An opponent's creature dealing damage with its own ability triggers the enchantment")
    void opponentCreatureAbilityTriggers() {
        var tyrant = harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        addCreatureReady(player2, new ProdigalSorcerer());

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(tyrant);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
    }

    @Test
    @DisplayName("Damage from a creature you gained control of after an opponent activated it does not trigger")
    void sourceYouControlAsItDealsDamageDoesNotTrigger() {
        var tyrant = harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        var sorcerer = addCreatureReady(player2, new ProdigalSorcerer());
        harness.setHand(player1, List.of(new RayOfCommand()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.castAndResolveInstant(player1, 0, sorcerer.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(sorcerer);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactlyInAnyOrder(tyrant, sorcerer);
    }

    @Test
    @DisplayName("Damage from your creature an opponent gained control of after you activated it triggers")
    void sourceAnOpponentControlsAsItDealsDamageTriggers() {
        var tyrant = harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        var sorcerer = addCreatureReady(player1, new ProdigalSorcerer());
        harness.setHand(player2, List.of(new RayOfCommand()));
        harness.addMana(player2, ManaColor.BLUE, 4);

        harness.activateAbility(player1, 1, null, player1.getId());
        harness.castAndResolveInstant(player2, 0, sorcerer.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(sorcerer);
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(tyrant);
    }

    @Test
    @DisplayName("Damage from a creature that left the battlefield counts as its last controller's")
    void departedSourceCountsAsItsLastControllers() {
        harness.addToBattlefieldAndReturn(player1, new AwakenTheSkyTyrant());
        var sorcerer = addCreatureReady(player1, new ProdigalSorcerer());
        harness.setHand(player2, List.of(new RayOfCommand(), new LightningBolt()));
        harness.addMana(player2, ManaColor.BLUE, 4);
        harness.addMana(player2, ManaColor.RED, 1);

        harness.activateAbility(player1, 1, null, player1.getId());
        harness.castAndResolveInstant(player2, 0, sorcerer.getId());
        harness.castAndResolveInstant(player2, 0, sorcerer.getId());
        harness.assertInGraveyard(player1, "Prodigal Sorcerer");
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
        assertThat(gd.stack).hasSize(1);
    }
}
