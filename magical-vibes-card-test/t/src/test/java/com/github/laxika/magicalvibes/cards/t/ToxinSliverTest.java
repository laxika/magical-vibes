package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.b.BladeSliver;
import com.github.laxika.magicalvibes.cards.e.EnormousBaloth;
import com.github.laxika.magicalvibes.cards.f.FugitiveWizard;
import com.github.laxika.magicalvibes.cards.h.Humble;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@CardUsed({ToxinSliver.class, BladeSliver.class, EnormousBaloth.class, FugitiveWizard.class, Humble.class})
class ToxinSliverTest extends BaseCardTest {

    @Test
    void destroyTriggerSurvivesToxinSliverDyingInCombat() {
        Permanent toxin = addCreatureReady(player1, new ToxinSliver());
        toxin.setAttacking(true);
        addCreatureReady(player2, new EnormousBaloth());
        prepareDeclareBlockers();

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player1);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Toxin Sliver");
        harness.assertInGraveyard(player2, "Enormous Baloth");
    }

    @Test
    @DisplayName("Destroys a creature dealt combat damage by Toxin Sliver")
    void destroysCreatureDealtCombatDamage() {
        Permanent toxin = addCreatureReady(player1, new ToxinSliver());
        toxin.setAttacking(true);
        addCreatureReady(player2, new EnormousBaloth());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        resolveCombat(player1);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Enormous Baloth");
    }

    @Test
    @DisplayName("Grants the destroy trigger to other Slivers")
    void grantsDestroyTriggerToOtherSlivers() {
        addCreatureReady(player1, new ToxinSliver());
        Permanent sliver = addCreatureReady(player1, new BladeSliver());
        sliver.setAttacking(true);
        addCreatureReady(player2, new EnormousBaloth());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));

        resolveCombat(player1);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Enormous Baloth");
    }

    @Test
    @DisplayName("Cannot be regenerated")
    void cannotBeRegenerated() {
        Permanent toxin = addCreatureReady(player1, new ToxinSliver());
        toxin.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new EnormousBaloth());
        WaitingEffects.addRegenerationShields(gd, blocker.getId(), 1);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        resolveCombat(player1);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Enormous Baloth");
    }

    @Test
    @DisplayName("Grants the destroy trigger to opposing Slivers")
    void grantsDestroyTriggerToOpposingSlivers() {
        addCreatureReady(player1, new ToxinSliver());
        addCreatureReady(player1, new EnormousBaloth());
        Permanent opposingSliver = addCreatureReady(player2, new BladeSliver());
        opposingSliver.setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(1, 0)));

        resolveCombat(player2);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Enormous Baloth");
        harness.assertInGraveyard(player2, "Blade Sliver");
    }

    @Test
    @DisplayName("Does not grant the destroy trigger to non-Slivers")
    void doesNotGrantDestroyTriggerToNonSlivers() {
        Permanent nonSliver = addCreatureReady(player1, new FugitiveWizard());
        nonSliver.setAttacking(true);
        addCreatureReady(player1, new ToxinSliver());
        addCreatureReady(player2, new EnormousBaloth());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        resolveCombat(player1);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Fugitive Wizard");
        harness.assertOnBattlefield(player2, "Enormous Baloth");
    }

    @Test
    @CardUsed({ToxinSliver.class, BladeSliver.class, EnormousBaloth.class, Humble.class})
    @DisplayName("Toxin Sliver watches combat damage from a Sliver that has lost all abilities")
    void destroysCreatureDamagedBySliverWithoutAbilities() {
        addCreatureReady(player1, new ToxinSliver());
        Permanent sliver = addCreatureReady(player1, new BladeSliver());
        sliver.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        addCreatureReady(player2, new EnormousBaloth());
        harness.setHand(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, sliver.getId());

        sliver.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        resolveCombat();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Blade Sliver");
        harness.assertInGraveyard(player2, "Enormous Baloth");
    }

    @Test
    @CardUsed({ToxinSliver.class, BladeSliver.class, EnormousBaloth.class, Humble.class})
    @DisplayName("A zero-power Sliver deals no combat damage and does not trigger destruction")
    void doesNotDestroyCreatureWhenSliverDealsNoDamage() {
        addCreatureReady(player1, new ToxinSliver());
        Permanent sliver = addCreatureReady(player1, new BladeSliver());
        addCreatureReady(player2, new EnormousBaloth());
        harness.setHand(player1, List.of(new Humble()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, sliver.getId());

        sliver.setAttacking(true);
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        resolveCombat();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Blade Sliver");
        harness.assertOnBattlefield(player2, "Enormous Baloth");
    }
}
