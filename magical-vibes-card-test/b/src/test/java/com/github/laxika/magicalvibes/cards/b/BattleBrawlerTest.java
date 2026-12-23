package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.ArashinCleric;
import com.github.laxika.magicalvibes.cards.c.CrimsonWisps;
import com.github.laxika.magicalvibes.cards.f.FeralKrushok;
import com.github.laxika.magicalvibes.cards.l.Lightform;
import com.github.laxika.magicalvibes.cards.m.MarduScout;
import com.github.laxika.magicalvibes.model.GameData;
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

@CardUsed({BattleBrawler.class, MarduScout.class, ArashinCleric.class, FeralKrushok.class,
        BatheInDragonfire.class, Lightform.class, CrimsonWisps.class})
class BattleBrawlerTest extends BaseCardTest {

    @Test
    @DisplayName("Gets +1/+0 and first strike while you control a red permanent")
    void getsBonusAndFirstStrikeWithRedPermanent() {
        harness.addToBattlefield(player1, new BattleBrawler());
        harness.addToBattlefield(player1, new MarduScout());

        assertBattleBrawlerHasBonus();
    }

    @Test
    @DisplayName("Gets +1/+0 and first strike while you control a white permanent")
    void getsBonusAndFirstStrikeWithWhitePermanent() {
        harness.addToBattlefield(player1, new BattleBrawler());
        harness.addToBattlefield(player1, new ArashinCleric());

        assertBattleBrawlerHasBonus();
    }

    @Test
    @DisplayName("An opponent's white permanent doesn't grant the bonus")
    void doesNotGetBonusFromOpponentsPermanent() {
        harness.addToBattlefield(player1, new BattleBrawler());
        harness.addToBattlefield(player2, new ArashinCleric());

        assertBattleBrawlerHasNoBonus();
    }

    @Test
    @DisplayName("A permanent that is neither red nor white doesn't grant the bonus")
    void doesNotGetBonusWithoutRedOrWhitePermanent() {
        harness.addToBattlefield(player1, new BattleBrawler());
        harness.addToBattlefield(player1, new FeralKrushok());

        assertBattleBrawlerHasNoBonus();
    }

    @Test
    @DisplayName("Gains the bonus when a white noncreature permanent enters under your control")
    void gainsBonusWhenAWhiteNoncreaturePermanentEnters() {
        harness.addToBattlefield(player1, new BattleBrawler());
        assertBattleBrawlerHasNoBonus();

        harness.setLibrary(player1, List.of(new FeralKrushok()));
        harness.setHand(player1, List.of(new Lightform()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Lightform");
        assertBattleBrawlerHasBonus();
    }

    @Test
    @DisplayName("Several red or white permanents grant the bonus only once")
    void bonusDoesNotStackWithMultipleQualifyingPermanents() {
        harness.addToBattlefield(player1, new BattleBrawler());
        harness.addToBattlefield(player1, new MarduScout());
        harness.addToBattlefield(player1, new ArashinCleric());

        assertBattleBrawlerHasBonus();
    }

    @Test
    @DisplayName("Loses the bonus when your last red or white permanent dies")
    void losesBonusWhenLastQualifyingPermanentDies() {
        harness.addToBattlefield(player1, new BattleBrawler());
        Permanent scout = harness.addToBattlefieldAndReturn(player1, new MarduScout());
        assertBattleBrawlerHasBonus();

        harness.setHand(player1, List.of(new BatheInDragonfire()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveSorcery(player1, 0, scout.getId());

        harness.assertInGraveyard(player1, "Mardu Scout");
        assertBattleBrawlerHasNoBonus();
    }

    @Test
    @DisplayName("Keeps the bonus while another red or white permanent remains")
    void retainsBonusWhileAnotherQualifyingPermanentRemains() {
        harness.addToBattlefield(player1, new BattleBrawler());
        Permanent scout = harness.addToBattlefieldAndReturn(player1, new MarduScout());
        harness.addToBattlefield(player1, new ArashinCleric());

        harness.setHand(player1, List.of(new BatheInDragonfire()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveSorcery(player1, 0, scout.getId());

        harness.assertInGraveyard(player1, "Mardu Scout");
        assertBattleBrawlerHasBonus();
    }

    @Test
    @DisplayName("Counts itself while it is red, until the color change ends")
    void countsItselfWhileRed() {
        Permanent brawler = harness.addToBattlefieldAndReturn(player1, new BattleBrawler());
        harness.setHand(player1, List.of(new CrimsonWisps()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, brawler.getId());

        assertBattleBrawlerHasBonus();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertBattleBrawlerHasNoBonus();
    }

    @Test
    @DisplayName("With the bonus, kills an attacking 3/1 before it deals combat damage")
    void firstStrikeKillsAttackerBeforeItDealsDamage() {
        Permanent blocker = addCreatureReady(player1, new BattleBrawler());
        harness.addToBattlefield(player1, new ArashinCleric());
        Permanent attacker = addCreatureReady(player2, new MarduScout());
        attacker.setAttacking(true);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Battle Brawler");
        harness.assertInGraveyard(player2, "Mardu Scout");
    }

    private void assertBattleBrawlerHasBonus() {
        assertBattleBrawler(3, true);
    }

    private void assertBattleBrawlerHasNoBonus() {
        assertBattleBrawler(2, false);
    }

    private void assertBattleBrawler(int power, boolean firstStrike) {
        GameData gd = harness.getGameData();
        Permanent brawler = findPermanent(player1, "Battle Brawler");

        assertThat(gqs.getEffectivePower(gd, brawler)).isEqualTo(power);
        assertThat(gqs.getEffectiveToughness(gd, brawler)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, brawler, Keyword.FIRST_STRIKE)).isEqualTo(firstStrike);
    }
}
