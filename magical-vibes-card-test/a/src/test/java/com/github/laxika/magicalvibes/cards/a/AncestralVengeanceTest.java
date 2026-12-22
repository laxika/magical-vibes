package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BattleBrawler;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AncestralVengeance.class, AvenSkirmisher.class, BattleBrawler.class})
class AncestralVengeanceTest extends BaseCardTest {

    @Test
    @DisplayName("Still puts the counter on your creature when the enchanted creature dies from the -1/-1")
    void counterIsPutWhenEnchantedCreatureDies() {
        Permanent recipient = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        Permanent host = harness.addToBattlefieldAndReturn(player2, new AvenSkirmisher());
        harness.setHand(player1, List.of(new AncestralVengeance()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, host.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, recipient.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Aven Skirmisher");
        harness.assertNotOnBattlefield(player2, "Aven Skirmisher");
        harness.assertInGraveyard(player1, "Ancestral Vengeance");
        harness.assertNotOnBattlefield(player1, "Ancestral Vengeance");
        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Enters attached to its target and puts a +1/+1 counter on the creature chosen for its enters ability")
    void resolvesAndPutsCounterOnTargetCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        harness.setHand(player1, List.of(new AncestralVengeance()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> creature.getId().equals(permanent.getAttachedTo()));
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Enchanted creature gets -1/-1 only while the Aura is on the battlefield")
    void enchantedCreatureGetsMinusOneMinusOneUntilAuraLeaves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new AncestralVengeance());
        aura.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);

        gd.playerBattlefields.get(player1.getId()).remove(aura);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("The enters ability can't target a creature an opponent controls")
    void cannotTargetOpponentsCreatureForCounter() {
        Permanent enchantedCreature = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new BattleBrawler());
        harness.setHand(player1, List.of(new AncestralVengeance()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, enchantedCreature.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.handlePermanentChosen(player1, enchantedCreature.getId());
        harness.passBothPriorities();

        assertThat(enchantedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can enchant an opponent's creature and put the counter on a creature you control")
    void canEnchantOpponentsCreatureAndPutCounterOnDifferentCreature() {
        Permanent recipient = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        Permanent host = harness.addToBattlefieldAndReturn(player2, new BattleBrawler());
        harness.setHand(player1, List.of(new AncestralVengeance()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, host.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, recipient.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, host)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(1);
        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, recipient)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, recipient)).isEqualTo(3);
    }

    @Test
    @DisplayName("Enters without putting a counter on anything when you control no creature")
    void canResolveWithoutAnyCreatureYouControl() {
        Permanent host = harness.addToBattlefieldAndReturn(player2, new BattleBrawler());
        harness.setHand(player1, List.of(new AncestralVengeance()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, host.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Ancestral Vengeance");
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(1);
        assertThat(host.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The +1/+1 counter remains after the Aura leaves the battlefield")
    void counterRemainsAfterAuraLeaves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        harness.setHand(player1, List.of(new AncestralVengeance()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
        gd.playerBattlefields.get(player1.getId()).removeIf(p -> p.getCard() instanceof AncestralVengeance);

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    @DisplayName("Doesn't enter or trigger when its enchant target is gone as it resolves")
    void auraDoesNotEnterOrTriggerWhenEnchantTargetDisappears() {
        Permanent host = harness.addToBattlefieldAndReturn(player2, new BattleBrawler());
        Permanent recipient = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        harness.setHand(player1, List.of(new AncestralVengeance()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, host.getId());
        gd.playerBattlefields.get(player2.getId()).remove(host);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ancestral Vengeance");
        harness.assertInGraveyard(player1, "Ancestral Vengeance");
        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The enters ability still resolves after the Aura leaves the battlefield")
    void counterTriggerResolvesAfterAuraLeaves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        harness.setHand(player1, List.of(new AncestralVengeance()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());
        gd.playerBattlefields.get(player1.getId()).removeIf(p -> p.getCard() instanceof AncestralVengeance);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Puts no counter on another creature when the enters ability's target leaves the battlefield")
    void counterTriggerDoesNotRetargetWhenRecipientLeaves() {
        Permanent host = harness.addToBattlefieldAndReturn(player2, new BattleBrawler());
        Permanent recipient = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        harness.setHand(player1, List.of(new AncestralVengeance()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castEnchantment(player1, 0, host.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, recipient.getId());
        gd.playerBattlefields.get(player1.getId()).remove(recipient);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Ancestral Vengeance");
        assertThat(gqs.getEffectiveToughness(gd, host)).isEqualTo(1);
        assertThat(host.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
