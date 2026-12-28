package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.l.LeafDancer;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({PrimalFrenzy.class, LeafDancer.class, Mountain.class})
class PrimalFrenzyTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving Primal Frenzy attaches it to target creature")
    void resolvingAttachesToTarget() {
        Permanent creature = addCreatureReady(player1, new LeafDancer());

        harness.setHand(player1, List.of(new PrimalFrenzy()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(0).targetId(creature.getId()).build());
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ENCHANTMENT_SPELL);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.isAttached()
                        && p.getAttachedTo().equals(creature.getId()));
    }

    @Test
    @DisplayName("Enchanted creature has trample")
    void enchantedCreatureHasTrample() {
        Permanent creature = addCreatureReady(player1, new LeafDancer());

        Permanent frenzyPerm = harness.addToBattlefieldAndReturn(player1, new PrimalFrenzy());
        frenzyPerm.setAttachedTo(creature.getId());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Creature loses trample when Primal Frenzy leaves")
    void creatureLosesTrampleWhenAuraLeaves() {
        Permanent creature = addCreatureReady(player1, new LeafDancer());

        Permanent frenzyPerm = harness.addToBattlefieldAndReturn(player1, new PrimalFrenzy());
        frenzyPerm.setAttachedTo(creature.getId());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();

        gd.playerBattlefields.get(player1.getId()).remove(frenzyPerm);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Primal Frenzy can enchant an opponent's creature")
    void canEnchantOpponentsCreature() {
        Permanent creature = addCreatureReady(player2, new LeafDancer());
        harness.setHand(player1, List.of(new PrimalFrenzy()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Primal Frenzy affects only the enchanted creature")
    void doesNotAffectOtherCreatures() {
        Permanent enchantedCreature = addCreatureReady(player1, new LeafDancer());
        Permanent otherCreature = addCreatureReady(player1, new LeafDancer());

        Permanent frenzyPerm = harness.addToBattlefieldAndReturn(player1, new PrimalFrenzy());
        frenzyPerm.setAttachedTo(enchantedCreature.getId());

        assertThat(gqs.hasKeyword(gd, enchantedCreature, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, otherCreature, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("An unattached Primal Frenzy does not grant trample")
    void unattachedAuraDoesNotGrantTrample() {
        Permanent creature = addCreatureReady(player1, new LeafDancer());
        harness.addToBattlefield(player1, new PrimalFrenzy());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Primal Frenzy goes to the graveyard if its target leaves before resolution")
    void targetLeavesBeforeResolution() {
        Permanent creature = addCreatureReady(player2, new LeafDancer());
        harness.setHand(player1, List.of(new PrimalFrenzy()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castEnchantment(player1, 0, creature.getId());

        gd.playerBattlefields.get(player2.getId()).remove(creature);
        gd.playerGraveyards.get(player2.getId()).add(creature.getCard());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Primal Frenzy");
        harness.assertInGraveyard(player1, "Primal Frenzy");
    }

    @Test
    @DisplayName("Cannot enchant a land")
    void cannotEnchantALand() {
        harness.addToBattlefield(player2, new LeafDancer());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        harness.setHand(player1, List.of(new PrimalFrenzy()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, mountain.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }
}
