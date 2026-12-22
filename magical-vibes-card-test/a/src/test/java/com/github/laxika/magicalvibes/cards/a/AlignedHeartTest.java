package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AlignedHeart.class, LightningBolt.class, GrizzlyBears.class, Disenchant.class})
class AlignedHeartTest extends BaseCardTest {

    @Test
    @DisplayName("The second spell adds a rally counter and creates that many Monk tokens")
    void flurryAddsCounterAndCreatesTokens() {
        Permanent heart = harness.addToBattlefieldAndReturn(player1, new AlignedHeart());
        harness.setHand(player1, List.of(
                new LightningBolt(), new LightningBolt(), new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(heart.getCounterCount(CounterType.RALLY)).isZero();
        assertThat(countPermanents(player1, "Monk")).isZero();

        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(heart.getCounterCount(CounterType.RALLY)).isEqualTo(1);
        assertThat(countPermanents(player1, "Monk")).isEqualTo(1);

        Permanent monk = findPermanent(player1, "Monk");
        assertThat(gqs.hasKeyword(gd, monk, Keyword.PROWESS)).isTrue();

        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(countPermanents(player1, "Monk")).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, monk)).isEqualTo(2);
    }

    @Test
    @DisplayName("Rally counters persist and increase the next turn's token count")
    void rallyCountersPersistAcrossTurns() {
        Permanent heart = harness.addToBattlefieldAndReturn(player1, new AlignedHeart());
        harness.setHand(player1, List.of(
                new LightningBolt(), new LightningBolt(), new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 4);

        castTwoSpells();
        assertThat(countPermanents(player1, "Monk")).isEqualTo(1);

        harness.setHand(player2, List.of());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 2);
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isZero();

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isEqualTo(1);
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isEqualTo(2);

        assertThat(heart.getCounterCount(CounterType.RALLY)).isEqualTo(2);
        assertThat(countPermanents(player1, "Monk")).isEqualTo(3);
    }

    private void castTwoSpells() {
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.castAndResolveInstant(player1, 0, player2.getId());
    }

    @Test
    @DisplayName("Flurry works on an opponent's turn but ignores spells the opponent casts")
    void triggersOnOpponentsTurnButOnlyForControllersSpells() {
        Permanent heart = harness.addToBattlefieldAndReturn(player1, new AlignedHeart());
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt()));
        harness.setHand(player2, List.of(new LightningBolt(), new LightningBolt()));
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.castAndResolveInstant(player2, 0, player1.getId());
        assertThat(heart.getCounterCount(CounterType.RALLY)).isZero();
        assertThat(countPermanents(player1, "Monk")).isZero();

        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(heart.getCounterCount(CounterType.RALLY)).isZero();
        harness.castAndResolveInstant(player1, 0, player2.getId());
        assertThat(heart.getCounterCount(CounterType.RALLY)).isEqualTo(1);
        assertThat(countPermanents(player1, "Monk")).isEqualTo(1);
        Permanent monk = findPermanent(player1, "Monk");
        assertThat(gqs.getEffectivePower(gd, monk)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, monk)).isEqualTo(1);
    }

    @Test
    @DisplayName("A Monk token gets only +1/+1 from prowess for one noncreature spell")
    void monkHasOnlyOneInstanceOfProwess() {
        harness.addToBattlefield(player1, new AlignedHeart());
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 3);
        castTwoSpells();
        resolveAllTriggers();
        Permanent monk = findPermanent(player1, "Monk");

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, monk)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, monk)).isEqualTo(2);
    }

    @Test
    @DisplayName("Creature spells count for flurry but don't trigger the Monk's prowess")
    void creatureSpellsCountForFlurryButNotProwess() {
        Permanent heart = harness.addToBattlefieldAndReturn(player1, new AlignedHeart());
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        assertThat(heart.getCounterCount(CounterType.RALLY)).isZero();

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        assertThat(heart.getCounterCount(CounterType.RALLY)).isEqualTo(1);
        Permanent monk = findPermanent(player1, "Monk");

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        assertThat(countPermanents(player1, "Monk")).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, monk)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, monk)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cast as the first spell of the turn, it triggers for the next spell")
    void triggersForNextSpellWhenCastFirst() {
        harness.setHand(player1, List.of(new AlignedHeart(), new LightningBolt()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castEnchantment(player1, 0);
        resolveAllTriggers();
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Aligned Heart").getCounterCount(CounterType.RALLY)).isEqualTo(1);
        assertThat(countPermanents(player1, "Monk")).isEqualTo(1);
    }

    @Test
    @CardUsed({AlignedHeart.class, LightningBolt.class, Disenchant.class})
    @DisplayName("Destroyed in response, it still creates a Monk for each rally counter it last had")
    void destroyedInResponseUsesLastKnownCounters() {
        Permanent heart = harness.addToBattlefieldAndReturn(player1, new AlignedHeart());
        heart.setCounterCount(CounterType.RALLY, 2);
        harness.setHand(player1, List.of(new LightningBolt(), new LightningBolt()));
        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player2, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.castInstant(player1, 0, player2.getId());
        harness.passPriority(player1);
        harness.castInstant(player2, 0, heart.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Aligned Heart");
        assertThat(countPermanents(player1, "Monk")).isEqualTo(2);
    }

    @Test
    @DisplayName("Entering as the second spell, it triggers for neither itself nor the third spell")
    void enteringAsSecondSpellDoesNotTriggerForItselfOrThirdSpell() {
        harness.setHand(player1, List.of(new LightningBolt(), new AlignedHeart(), new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.castAndResolveInstant(player1, 0, player2.getId());

        Permanent heart = findPermanent(player1, "Aligned Heart");
        assertThat(heart.getCounterCount(CounterType.RALLY)).isZero();
        assertThat(countPermanents(player1, "Monk")).isZero();
    }
}
