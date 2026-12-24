package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.n.NyxbornBehemoth;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SoaringLightbringer.class, NyxbornBehemoth.class, GrizzlyBears.class, JaceBeleren.class})
class SoaringLightbringerTest extends BaseCardTest {

    @Test
    @DisplayName("Other enchantment creatures you control have flying, other creatures don't")
    void grantsFlyingOnlyToOtherEnchantmentCreaturesYouControl() {
        addCreatureReady(player1, new SoaringLightbringer());
        Permanent enchantmentCreature = addCreatureReady(player1, new NyxbornBehemoth());
        Permanent regularCreature = addCreatureReady(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, enchantmentCreature, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, regularCreature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Attacking a player creates a Glimmer tapped and attacking that player")
    void attackingPlayerCreatesTappedAttackingGlimmer() {
        addCreatureReady(player1, new SoaringLightbringer());
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player1, List.of(1));
            resolveAllTriggers();
        });

        Permanent glimmer = findPermanent(player1, "Glimmer");
        assertThat(glimmer.isTapped()).isTrue();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), glimmer.getId())).isFalse();
        assertThat(glimmer.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gqs.hasKeyword(gd, glimmer, Keyword.FLYING)).isTrue();
        assertThat(attacker.isAttacking()).isTrue();
    }

    @Test
    @DisplayName("Several attackers at one player create only one Glimmer")
    void multipleAttackersCreateOnlyOneGlimmerForTheAttackedPlayer() {
        addCreatureReady(player1, new SoaringLightbringer());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player1, List.of(0, 1, 2));
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Glimmer")).hasSize(1);
        Permanent glimmer = findPermanent(player1, "Glimmer");
        assertThat(glimmer.isTapped()).isTrue();
        assertThat(glimmer.isAttacking()).isTrue();
        assertThat(glimmer.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(findPermanents(player2, "Glimmer")).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent's enchantment creature doesn't gain flying")
    void doesNotGrantFlyingToOpposingEnchantmentCreatures() {
        addCreatureReady(player1, new SoaringLightbringer());
        Permanent opposingCreature = addCreatureReady(player2, new NyxbornBehemoth());

        assertThat(gqs.hasKeyword(gd, opposingCreature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("An opponent's attack creates no Glimmer")
    void opponentAttackingDoesNotCreateAGlimmer() {
        addCreatureReady(player1, new SoaringLightbringer());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Glimmer")).isEmpty();
        assertThat(findPermanents(player2, "Glimmer")).isEmpty();
    }

    @Test
    @DisplayName("The Glimmer attacks that player, not a planeswalker they control, with no choice (CR 508.4)")
    void glimmerAttacksThatPlayerNotTheirPlaneswalker() {
        addCreatureReady(player1, new SoaringLightbringer());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player1, List.of(1));
            resolveAllTriggers();
        });

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        Permanent glimmer = findPermanent(player1, "Glimmer");
        assertThat(glimmer.isAttacking()).isTrue();
        assertThat(glimmer.getAttackTarget()).isEqualTo(player2.getId());
    }
}
