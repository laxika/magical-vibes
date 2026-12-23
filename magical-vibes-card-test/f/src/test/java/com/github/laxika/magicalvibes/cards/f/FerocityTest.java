package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.t.TwoHeadedDragon;
import com.github.laxika.magicalvibes.cards.w.WildJhovall;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Ferocity.class, WildJhovall.class, TwoHeadedDragon.class})
class FerocityTest extends BaseCardTest {

    @Test
    @DisplayName("When enchanted creature blocks, Ferocity may put a +1/+1 counter on it")
    void blocksPutsCounter() {
        Permanent creature = addCreatureReady(player1, new WildJhovall());
        enchantFerocity(player1, creature);

        Permanent attacker = addCreatureReady(player2, new WildJhovall());
        attacker.setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveMay(true);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("When enchanted creature becomes blocked, Ferocity may put a +1/+1 counter on it")
    void becomesBlockedPutsCounter() {
        Permanent creature = addCreatureReady(player1, new WildJhovall());
        enchantFerocity(player1, creature);
        creature.setAttacking(true);
        addCreatureReady(player2, new WildJhovall());

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveMay(true);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining Ferocity's trigger puts no counter on the enchanted creature")
    void decliningTriggerPutsNoCounter() {
        Permanent creature = addCreatureReady(player1, new WildJhovall());
        enchantFerocity(player1, creature);

        Permanent attacker = addCreatureReady(player2, new WildJhovall());
        attacker.setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveMay(false);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Declining Ferocity's becomes-blocked trigger puts no counter on the enchanted creature")
    void decliningBecomesBlockedTriggerPutsNoCounter() {
        Permanent creature = addCreatureReady(player1, new WildJhovall());
        enchantFerocity(player1, creature);
        creature.setAttacking(true);
        addCreatureReady(player2, new WildJhovall());

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveMay(false);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Ferocity's controller may counter an opponent's enchanted creature when it blocks")
    void opponentControlledEnchantedCreatureTriggersForAuraController() {
        Permanent attacker = addCreatureReady(player1, new WildJhovall());
        attacker.setAttacking(true);
        Permanent creature = addCreatureReady(player2, new WildJhovall());
        enchantFerocity(player1, creature);

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveMay(true);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Becoming blocked by multiple creatures triggers Ferocity only once")
    void multipleBlockersProduceOneTrigger() {
        Permanent creature = addCreatureReady(player1, new WildJhovall());
        enchantFerocity(player1, creature);
        creature.setAttacking(true);
        addCreatureReady(player2, new WildJhovall());
        addCreatureReady(player2, new WildJhovall());

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));

        assertThat(gd.stack).hasSize(1);
        resolveMay(true);
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Blocking multiple attackers triggers Ferocity only once")
    void blockingMultipleAttackersProducesOneTrigger() {
        Permanent creature = addCreatureReady(player1, new TwoHeadedDragon());
        enchantFerocity(player1, creature);
        Permanent firstAttacker = addCreatureReady(player2, new WildJhovall());
        Permanent secondAttacker = addCreatureReady(player2, new WildJhovall());
        firstAttacker.setAttacking(true);
        secondAttacker.setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(0, 1)));

        assertThat(gd.stack).hasSize(1);
        resolveMay(true);
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The creature that became blocked gets the counter, though the Aura moved since")
    void countersTheBlockedCreatureAfterTheAuraMoved() {
        Permanent blocked = addCreatureReady(player1, new WildJhovall());
        enchantFerocity(player1, blocked);
        Permanent newHost = addCreatureReady(player1, new WildJhovall());
        blocked.setAttacking(true);
        addCreatureReady(player2, new WildJhovall());

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        findPermanent(player1, "Ferocity").setAttachedTo(newHost.getId());
        resolveMay(true);

        assertThat(blocked.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(newHost.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void enchantFerocity(Player caster, Permanent creature) {
        harness.setHand(caster, List.of(new Ferocity()));
        harness.addMana(caster, ManaColor.GREEN, 1);
        harness.addMana(caster, ManaColor.COLORLESS, 1);
        harness.castEnchantment(caster, 0, creature.getId());
        harness.passBothPriorities();
    }

    private void resolveMay(boolean accept) {
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, accept);
    }
}
