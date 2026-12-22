package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.cards.f.FatalBlow;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.h.HowlingMine;
import com.github.laxika.magicalvibes.cards.n.NevinyrralsDisk;
import com.github.laxika.magicalvibes.cards.r.RedwoodTreefolk;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Abduction.class, FatalBlow.class, RedwoodTreefolk.class, Disenchant.class, HowlingMine.class,
        AuraGraft.class, NevinyrralsDisk.class})
class AbductionTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving Abduction steals the enchanted creature")
    void stealsEnchantedCreature() {
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());

        castAbduction(player1, creature);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getId().equals(creature.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(creature.getId()));
        assertThat(gd.stolenCreatures).containsEntry(creature.getId(), player2.getId());
    }

    @Test
    @DisplayName("Abduction untaps the enchanted creature as it enters")
    void untapsEnchantedCreature() {
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());
        creature.tap();

        castAbduction(player1, creature);

        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("When the enchanted creature dies, it returns to the battlefield under its owner's control")
    void returnsToOwnerBattlefieldOnDeath() {
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());
        Card creatureCard = creature.getCard();

        // Player 1 steals the creature with Abduction
        castAbduction(player1, creature);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getId().equals(creature.getId()));

        // The controller kills the stolen creature
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        DamageHistoryFixtures.damageToPermanent(gd, creature.getId());
        harness.setHand(player1, List.of(new FatalBlow()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, creature.getId()); // creature dies, trigger goes on stack
        harness.passBothPriorities(); // resolve the return trigger

        // The creature returns to its owner (player2), not the aura's controller (player1)
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(p -> p.getCard().getId().equals(creatureCard.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(creatureCard.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(c -> c.getId().equals(creatureCard.getId()));
    }

    @Test
    @DisplayName("Abduction itself goes to its owner's graveyard when the enchanted creature dies")
    void auraGoesToGraveyardOnDeath() {
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());

        castAbduction(player1, creature);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        DamageHistoryFixtures.damageToPermanent(gd, creature.getId());
        harness.setHand(player1, List.of(new FatalBlow()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, creature.getId());
        harness.passBothPriorities(); // resolve trigger

        harness.assertInGraveyard(player1, "Abduction");
        harness.assertNotOnBattlefield(player1, "Abduction");
    }

    @Test
    @DisplayName("When Abduction leaves the battlefield, the enchanted creature returns to its previous controller")
    void returnsControlWhenAuraLeavesBattlefield() {
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());

        castAbduction(player1, creature);
        Permanent aura = findPermanent(player1, "Abduction");

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, aura));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(creature);
        harness.assertInGraveyard(player1, "Abduction");
    }

    @Test
    @DisplayName("When the enchanted creature is exiled, Abduction does not return it")
    void doesNotReturnExiledCreature() {
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());
        Card creatureCard = creature.getCard();

        castAbduction(player1, creature);

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToExile(gd, creature));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(creatureCard.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getCard().getId().equals(creatureCard.getId()));
        assertThat(gd.findExiledCard(creatureCard.getId())).isNotNull();
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(c -> c.getId().equals(creatureCard.getId()));
    }

    @Test
    @DisplayName("Abduction cannot enchant a non-creature permanent")
    void cannotEnchantNonCreature() {
        Permanent nonCreature = harness.addToBattlefieldAndReturn(player2, new HowlingMine());

        harness.setHand(player1, List.of(new Abduction()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, nonCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The untap trigger untaps the creature Abduction enchants when the trigger resolves")
    void untapsNewEnchantedCreatureAfterAuraMoves() {
        Permanent original = addCreatureReady(player2, new RedwoodTreefolk());
        Permanent replacement = addCreatureReady(player2, new RedwoodTreefolk());
        original.tap();
        replacement.tap();
        harness.setHand(player1, List.of(new Abduction()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castEnchantment(player1, 0, original.getId());
        harness.passBothPriorities();

        assertThat(original.isTapped()).isTrue();
        Permanent aura = findPermanent(player1, "Abduction");
        harness.setHand(player1, List.of(new AuraGraft()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());
        resolveAllTriggers();

        assertThat(original.isTapped()).isTrue();
        assertThat(replacement.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The untap trigger still resolves after Abduction is destroyed")
    void untapsAfterAuraLeavesInResponse() {
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());
        creature.tap();
        harness.setHand(player1, List.of(new Abduction()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        Permanent aura = findPermanent(player1, "Abduction");
        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());
        resolveAllTriggers();

        assertThat(creature.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        harness.assertInGraveyard(player1, "Abduction");
    }

    @Test
    @DisplayName("Removing Abduction before the creature dies prevents its return")
    void doesNotReturnCreatureAfterAuraLeaves() {
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());
        castAbduction(player1, creature);
        Permanent aura = findPermanent(player1, "Abduction");
        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, aura.getId());

        DamageHistoryFixtures.damageToPermanent(gd, creature.getId());
        harness.setHand(player1, List.of(new FatalBlow()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, creature.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Redwood Treefolk");
        harness.assertNotOnBattlefield(player1, "Redwood Treefolk");
        harness.assertNotOnBattlefield(player2, "Redwood Treefolk");
    }

    @Test
    @DisplayName("The creature returns to its owner when it and Abduction are destroyed at the same time")
    void returnsCreatureDestroyedTogetherWithAura() {
        harness.addToBattlefield(player1, new NevinyrralsDisk());
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());
        castAbduction(player1, creature);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Abduction");
        harness.assertNotOnBattlefield(player1, "Redwood Treefolk");
        harness.assertNotInGraveyard(player2, "Redwood Treefolk");
        assertThat(findPermanent(player2, "Redwood Treefolk").getId()).isNotEqualTo(creature.getId());
    }

    @Test
    @DisplayName("The newest Abduction controls the creature, and control falls back to the older one when it leaves")
    void newestAbductionWinsAndOlderOneResumes() {
        Permanent creature = addCreatureReady(player2, new RedwoodTreefolk());
        castAbduction(player1, creature);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        castAbduction(player2, creature);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(creature);

        Permanent newerAura = findPermanent(player2, "Abduction");
        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player2, 0, newerAura.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
    }

    @Test
    @DisplayName("Abduction can enchant your own creature, untapping it and returning it to you when it dies")
    void enchantsOwnCreature() {
        Permanent creature = addCreatureReady(player1, new RedwoodTreefolk());
        creature.tap();
        castAbduction(player1, creature);

        assertThat(creature.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);

        DamageHistoryFixtures.damageToPermanent(gd, creature.getId());
        harness.setHand(player1, List.of(new FatalBlow()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, creature.getId());
        resolveAllTriggers();

        harness.assertNotInGraveyard(player1, "Redwood Treefolk");
        assertThat(findPermanent(player1, "Redwood Treefolk").getId()).isNotEqualTo(creature.getId());
    }

    private void castAbduction(Player controller, Permanent target) {
        harness.setHand(controller, List.of(new Abduction()));
        harness.addMana(controller, ManaColor.BLUE, 4);

        harness.castEnchantment(controller, 0, target.getId());
        resolveAllTriggers();
    }
}
