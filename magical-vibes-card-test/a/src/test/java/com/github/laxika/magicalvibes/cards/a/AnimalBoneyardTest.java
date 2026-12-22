package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.model.CounterType;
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

@CardUsed({AnimalBoneyard.class, DryadArbor.class, Forest.class, GiantSpider.class})
class AnimalBoneyardTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted land sacrifices a creature and gains life equal to its toughness")
    void sacrificesCreatureAndGainsLifeEqualToToughness() {
        Permanent forest = attachToForest();
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new GiantSpider());
        int lifeBefore = gd.getLife(player1.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, 0, null, null);
        if (gd.interaction.activeInteraction() != null) {
            harness.handlePermanentChosen(player1, spider.getId());
        }
        assertThat(gd.stack.getFirst().isNonTargeting()).isTrue();
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 4);
        assertThat(forest.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Giant Spider");
    }

    @Test
    @DisplayName("Animal Boneyard can enchant a land")
    void canEnchantLand() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new AnimalBoneyard()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castEnchantment(player1, 0, forest.getId());
        harness.passBothPriorities();

        Permanent aura = findPermanent(player1, "Animal Boneyard");
        assertThat(aura.getAttachedTo()).isEqualTo(forest.getId());
    }

    @Test
    @DisplayName("Animal Boneyard cannot enchant a nonland permanent")
    void cannotEnchantNonland() {
        harness.addToBattlefield(player1, new Forest());
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new GiantSpider());
        harness.setHand(player1, List.of(new AnimalBoneyard()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, spider.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a land");
    }

    @Test
    @DisplayName("The controller of the enchanted land controls the granted ability")
    void enchantedLandControllerGetsGrantedAbility() {
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new AnimalBoneyard());
        aura.setAttachedTo(forest.getId());
        Permanent spider = harness.addToBattlefieldAndReturn(player2, new GiantSpider());
        int player1LifeBefore = gd.getLife(player1.getId());
        int player2LifeBefore = gd.getLife(player2.getId());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player2, 0, 0, null, null);
        if (gd.interaction.activeInteraction() != null) {
            harness.handlePermanentChosen(player2, spider.getId());
        }
        harness.passBothPriorities();

        harness.assertLife(player1, player1LifeBefore);
        harness.assertLife(player2, player2LifeBefore + 4);
        assertThat(forest.isTapped()).isTrue();
        harness.assertInGraveyard(player2, "Giant Spider");
    }

    @Test
    @DisplayName("The granted ability cannot be activated without a creature to sacrifice")
    void cannotActivateWithoutCreature() {
        Permanent forest = attachToForest();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(forest.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An activated ability still resolves after Animal Boneyard leaves")
    void activatedAbilityResolvesAfterAuraLeaves() {
        Permanent forest = attachToForest();
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new GiantSpider());
        int lifeBefore = gd.getLife(player1.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, 0, null, null);
        if (gd.interaction.activeInteraction() != null) {
            harness.handlePermanentChosen(player1, spider.getId());
        }

        Permanent aura = findPermanent(player1, "Animal Boneyard");
        gd.playerBattlefields.get(player1.getId()).remove(aura);
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBefore + 4);
        assertThat(forest.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Giant Spider");
    }

    @Test
    @DisplayName("Granted ability disappears when Animal Boneyard leaves the battlefield")
    void grantedAbilityDisappearsWhenAuraLeaves() {
        attachToForest();
        Permanent aura = findPermanent(player1, "Animal Boneyard");
        gd.playerBattlefields.get(player1.getId()).remove(aura);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid ability index");
    }

    @Test
    @DisplayName("Life gain uses toughness including counters, without subtracting marked damage")
    void gainsLifeUsingModifiedToughnessBeforeSacrifice() {
        attachToForest();
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new GiantSpider());
        spider.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        spider.setMarkedDamage(3);
        int lifeBefore = gd.getLife(player1.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, 0, null, null);
        if (gd.interaction.activeInteraction() != null) {
            harness.handlePermanentChosen(player1, spider.getId());
        }

        harness.assertInGraveyard(player1, "Giant Spider");
        harness.assertLife(player1, lifeBefore);
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBefore + 6);
    }

    @Test
    @DisplayName("With multiple creatures, life gain uses the chosen creature's toughness")
    void gainsLifeUsingChosenCreatureToughness() {
        attachToForest();
        Permanent remaining = harness.addToBattlefieldAndReturn(player1, new GiantSpider());
        Permanent chosen = harness.addToBattlefieldAndReturn(player1, new GiantSpider());
        chosen.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        int lifeBefore = gd.getLife(player1.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.handlePermanentChosen(player1, chosen.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(remaining).doesNotContain(chosen);
        harness.assertLife(player1, lifeBefore);
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBefore + 7);
    }

    @Test
    @DisplayName("A tapped enchanted land cannot pay the granted ability's tap cost")
    void cannotActivateTappedLand() {
        Permanent forest = attachToForest();
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new GiantSpider());
        forest.tap();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(spider);
    }

    @Test
    @CardUsed({AnimalBoneyard.class, DryadArbor.class, GiantSpider.class})
    @DisplayName("An enchanted land creature can be sacrificed to pay for its own granted ability")
    void enchantedLandCreatureCanSacrificeItself() {
        Permanent arbor = addCreatureReady(player1, new DryadArbor());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new AnimalBoneyard());
        aura.setAttachedTo(arbor.getId());
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new GiantSpider());
        int lifeBefore = gd.getLife(player1.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.handlePermanentChosen(player1, arbor.getId());
        harness.assertInGraveyard(player1, "Dryad Arbor");
        harness.passBothPriorities();

        harness.assertLife(player1, lifeBefore + 1);
        harness.assertInGraveyard(player1, "Animal Boneyard");
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(spider);
    }

    @Test
    @CardUsed({AnimalBoneyard.class, DryadArbor.class, GiantSpider.class})
    @DisplayName("A summoning-sick enchanted land creature cannot activate the granted tap ability")
    void summoningSickLandCreatureCannotActivate() {
        Permanent arbor = addCreatureReady(player1, new DryadArbor());
        arbor.setSummoningSick(true);
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new AnimalBoneyard());
        aura.setAttachedTo(arbor.getId());
        Permanent spider = harness.addToBattlefieldAndReturn(player1, new GiantSpider());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(arbor.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(arbor, spider);
    }

    private Permanent attachToForest() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new AnimalBoneyard());
        aura.setAttachedTo(forest.getId());
        return forest;
    }
}
