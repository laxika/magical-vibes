package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MakeshiftBinding;
import com.github.laxika.magicalvibes.cards.n.NoviceInspector;
import com.github.laxika.magicalvibes.cards.r.RecklessFireweaver;
import com.github.laxika.magicalvibes.cards.s.SurgeNode;
import com.github.laxika.magicalvibes.cards.s.SuturePriest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KarnArgentDefender.class, GrizzlyBears.class, SuturePriest.class, RecklessFireweaver.class,
        SurgeNode.class, NoviceInspector.class, MakeshiftBinding.class})
class KarnArgentDefenderTest extends BaseCardTest {

    @Test
    @DisplayName("A creature entering does not cause creature-enter triggers")
    void suppressesCreatureEnteringTriggers() {
        harness.addToBattlefield(player1, new KarnArgentDefender());
        harness.addToBattlefield(player1, new SuturePriest());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("A noncreature artifact entering does not cause artifact-enter triggers")
    void suppressesArtifactEnteringTriggers() {
        harness.addToBattlefield(player1, new KarnArgentDefender());
        harness.addToBattlefield(player1, new RecklessFireweaver());
        harness.setHand(player1, List.of(new SurgeNode()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An opponent's creature entering has no own enter trigger")
    void suppressesOpponentsOwnEnterTrigger() {
        harness.addToBattlefield(player2, new KarnArgentDefender());
        harness.setHand(player1, List.of(new NoviceInspector()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Novice Inspector");
        assertThat(countPermanents(player1, "Clue")).isZero();
    }

    @Test
    @DisplayName("A noncreature nonartifact enchantment still triggers when it enters")
    void allowsEnchantmentEnterTrigger() {
        harness.addToBattlefield(player1, new KarnArgentDefender());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new NoviceInspector());
        harness.setHand(player1, List.of(new MakeshiftBinding()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Novice Inspector");
        harness.assertLife(player1, 22);
    }
}
