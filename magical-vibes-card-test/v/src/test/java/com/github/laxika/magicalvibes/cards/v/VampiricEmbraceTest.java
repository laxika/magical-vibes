package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.ArcLightning;
import com.github.laxika.magicalvibes.cards.e.Expunge;
import com.github.laxika.magicalvibes.cards.e.ElvishLyrist;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GorillaWarrior;
import com.github.laxika.magicalvibes.cards.h.HermeticStudy;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VampiricEmbrace.class, GorillaWarrior.class, HermeticStudy.class,
        ArcLightning.class, Expunge.class, Forest.class, ElvishLyrist.class, AirElemental.class})
class VampiricEmbraceTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +2/+2, flying, and a counter when a creature it damaged dies")
    void enchantedCreatureGetsBoostFlyingAndCounterWhenDamagedCreatureDies() {
        Permanent enchantedCreature = addCreatureReady(player1, new GorillaWarrior());
        attachAura(enchantedCreature);
        Permanent blocker = addCreatureReady(player2, new GorillaWarrior());

        blocker.setAttacking(true);
        enchantedCreature.setBlocking(true);
        blockAttackerAt(enchantedCreature, 0);

        assertThat(gqs.getEffectivePower(gd, enchantedCreature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, enchantedCreature)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, enchantedCreature, Keyword.FLYING)).isTrue();

        resolveCombat(player2);
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Gorilla Warrior");
        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, enchantedCreature)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, enchantedCreature)).isEqualTo(5);
    }

    @Test
    @DisplayName("Does not grant a counter when the damaged creature survives")
    void noCounterWhenDamagedCreatureSurvives() {
        Permanent enchantedCreature = addCreatureReady(player1, new GorillaWarrior());
        attachAura(enchantedCreature);
        Permanent blocker = addCreatureReady(player2, new GorillaWarrior());
        dealOneDamage(enchantedCreature, blocker);

        harness.assertOnBattlefield(player2, "Gorilla Warrior");
        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Triggers when a creature damaged by the enchanted creature dies later that turn")
    void triggersWhenDamagedCreatureDiesLaterThisTurn() {
        Permanent enchantedCreature = addCreatureReady(player1, new GorillaWarrior());
        attachAura(enchantedCreature);

        Permanent blocker = addCreatureReady(player2, new GorillaWarrior());
        dealOneDamage(enchantedCreature, blocker);

        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertOnBattlefield(player2, "Gorilla Warrior");

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castSorcery(player1, 0, Map.of(blocker.getId(), 3));
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Gorilla Warrior");
        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not trigger when the damaged creature dies on a later turn")
    void doesNotTriggerWhenDamagedCreatureDiesOnLaterTurn() {
        Permanent enchantedCreature = addCreatureReady(player1, new GorillaWarrior());
        attachAura(enchantedCreature);

        Permanent blocker = addCreatureReady(player2, new GorillaWarrior());
        dealOneDamage(enchantedCreature, blocker);

        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertOnBattlefield(player2, "Gorilla Warrior");

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.UPKEEP);

        harness.setHand(player1, List.of(new Expunge()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castInstant(player1, 0, blocker.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Gorilla Warrior");
        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Enchanted creature's noncombat damage also triggers the counter ability")
    void triggersForNoncombatDamageFromEnchantedCreature() {
        Permanent enchantedCreature = addCreatureReady(player1, new GorillaWarrior());
        attachAura(enchantedCreature);
        Permanent target = addCreatureReady(player2, new ElvishLyrist());
        dealOneDamage(enchantedCreature, target);

        harness.assertInGraveyard(player2, "Elvish Lyrist");
        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Damage from another source does not trigger the counter ability")
    void doesNotTriggerForDamageFromAnotherSource() {
        Permanent enchantedCreature = addCreatureReady(player1, new GorillaWarrior());
        attachAura(enchantedCreature);
        Permanent target = addCreatureReady(player2, new GorillaWarrior());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new ArcLightning()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castSorcery(player1, 0, Map.of(target.getId(), 3));
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Gorilla Warrior");
        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The counter is placed on an enchanted creature controlled by an opponent")
    void countersOpponentControlledEnchantedCreature() {
        Permanent enchantedCreature = addCreatureReady(player2, new GorillaWarrior());
        Permanent blocker = addCreatureReady(player1, new GorillaWarrior());
        attachAura(player1, enchantedCreature);

        blocker.setAttacking(true);
        enchantedCreature.setBlocking(true);
        blockAttackerAt(enchantedCreature, 0);
        resolveCombat(player1);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getControllerId()).isEqualTo(player1.getId());
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(VampiricEmbrace.class);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Gorilla Warrior");
        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can only enchant a creature")
    void cannotEnchantNonCreaturePermanent() {
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new VampiricEmbrace()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        Permanent forest = findPermanent(player1, "Forest");
        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, forest.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Resolving the Aura spell grants the enchanted creature its bonuses")
    void resolvingAuraSpellGrantsBonuses() {
        Permanent creature = addCreatureReady(player1, new GorillaWarrior());
        harness.setHand(player1, List.of(new VampiricEmbrace()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Vampiric Embrace");
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("The counter goes on the creature that dealt the damage, though the Aura moved since")
    void counterGoesOnTheCreatureThatDealtDamage() {
        Permanent damager = addCreatureReady(player1, new AirElemental());
        attachAura(damager);
        Permanent newHost = addCreatureReady(player1, new GorillaWarrior());
        Permanent blocker = addCreatureReady(player2, new GorillaWarrior());

        blocker.setAttacking(true);
        damager.setBlocking(true);
        blockAttackerAt(damager, 0);
        resolveCombat(player2);
        assertThat(gd.stack).hasSize(1);
        findPermanent(player1, "Vampiric Embrace").setAttachedTo(newHost.getId());
        harness.passBothPriorities();

        assertThat(damager.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(newHost.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void dealOneDamage(Permanent source, Permanent target) {
        Permanent study = harness.addToBattlefieldAndReturn(player1, new HermeticStudy());
        study.setAttachedTo(source.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();
        resolveAllTriggers();
    }

    private void attachAura(Permanent creature) {
        attachAura(player1, creature);
    }

    private void attachAura(Player auraController, Permanent creature) {
        Permanent aura = harness.addToBattlefieldAndReturn(auraController, new VampiricEmbrace());
        aura.setAttachedTo(creature.getId());
    }
}
