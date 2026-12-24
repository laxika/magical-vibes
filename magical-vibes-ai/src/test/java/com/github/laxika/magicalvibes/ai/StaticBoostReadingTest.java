package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.c.CrystallineArmor;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MoraugFuryOfAkoum;
import com.github.laxika.magicalvibes.cards.r.RampagingUrsaguana;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
class StaticBoostReadingTest {

    private GameTestHarness harness;
    private Player player;
    private GameData gd;
    private AmountEvaluationService amounts;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        player = harness.getPlayer1();
        gd = harness.getGameData();
        harness.skipMulligan();
        amounts = new AmountEvaluationService(new PredicateEvaluationService(harness.getGameQueryService()),
                harness.getGameQueryService());
        gd.playerBattlefields.get(player.getId()).clear();
    }

    @Test
    @DisplayName("A fixed anthem reads its own numbers")
    void fixedAnthemReadsItsNumbers() {
        StaticBoostReading reading = read(new GloriousAnthem(), null, null);

        assertThat(reading.powerBoost()).isEqualTo(1);
        assertThat(reading.toughnessBoost()).isEqualTo(1);
        assertThat(GrantSubjectShapes.namesCreaturesYouControl(reading.subject())).isTrue();
    }

    @Test
    @DisplayName("A dynamic Aura in hand reads its amounts for its controller now")
    void dynamicAuraInHandCountsForItsController() {
        harness.addToBattlefield(player, new Forest());
        harness.addToBattlefield(player, new Forest());
        harness.addToBattlefield(player, new Forest());
        harness.addToBattlefield(harness.getPlayer2(), new Forest());

        StaticBoostReading reading = read(new CrystallineArmor(), null, null);

        assertThat(reading.powerBoost()).isEqualTo(3);
        assertThat(reading.toughnessBoost()).isEqualTo(3);
        assertThat(reading.grantedKeywords()).isEmpty();
        assertThat(GrantSubjectShapes.namesAttachedCreature(reading.subject())).isTrue();
    }

    @Test
    @DisplayName("A boost read from each affected creature reads that creature's attacks, and 0 without one")
    void perCreatureAmountReadsTheAffectedCreature() {
        Permanent moraug = harness.addToBattlefieldAndReturn(player, new MoraugFuryOfAkoum());
        Permanent bears = harness.addToBattlefieldAndReturn(player, new GrizzlyBears());
        CombatHistoryFixtures.creatureAttacked(gd, bears);
        CombatHistoryFixtures.creatureAttacked(gd, bears);

        assertThat(read(moraug.getCard(), moraug, bears).powerBoost()).isEqualTo(2);
        assertThat(read(moraug.getCard(), moraug, bears).toughnessBoost()).isZero();
        assertThat(read(moraug.getCard(), moraug, null).powerBoost()).isZero();
    }

    @Test
    @DisplayName("A self boost read from its source reads the source permanent")
    void selfBoostReadsItsSource() {
        Permanent ursaguana = harness.addToBattlefieldAndReturn(player, new RampagingUrsaguana());
        ursaguana.setAttacksThisGame(3);

        StaticBoostReading reading = read(ursaguana.getCard(), ursaguana, null);

        assertThat(reading.powerBoost()).isEqualTo(6);
        assertThat(reading.toughnessBoost()).isEqualTo(6);
    }

    @Test
    @DisplayName("An effect that is no static P/T boost has no reading")
    void keywordGrantHasNoReading() {
        CardEffect trample = new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.attachedCreature());

        assertThat(StaticBoostReading.of(amounts, gd, trample, null, player.getId())).isNull();
        assertThat(StaticBoostReading.boostSubject(trample)).isNull();
    }

    @Test
    @DisplayName("Per-creature value weighs power 3, toughness 1.5 and each keyword 3")
    void perCreatureValueWeighsStatsAndKeywords() {
        StaticBoostReading reading = new StaticBoostReading(2, 2, Set.of(Keyword.FLYING),
                null, null);

        assertThat(reading.perCreatureValue()).isEqualTo(12.0);
    }

    private StaticBoostReading read(Card card, Permanent source, Permanent affected) {
        CardEffect boost = card.getStaticEffects().stream()
                .filter(effect -> StaticBoostReading.boostSubject(effect) != null)
                .findFirst()
                .orElseThrow();
        return StaticBoostReading.of(amounts, gd, boost, source, player.getId(), affected);
    }
}
