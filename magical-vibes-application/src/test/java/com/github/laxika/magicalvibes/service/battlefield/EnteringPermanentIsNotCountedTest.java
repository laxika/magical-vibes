package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.cards.a.AuthorityOfTheConsuls;
import com.github.laxika.magicalvibes.cards.b.BloodMoon;
import com.github.laxika.magicalvibes.cards.c.ContainmentPriest;
import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.h.HeliodGodOfTheSun;
import com.github.laxika.magicalvibes.cards.h.HonorOfThePure;
import com.github.laxika.magicalvibes.cards.m.MasterBiomancer;
import com.github.laxika.magicalvibes.cards.o.OpenTheVaults;
import com.github.laxika.magicalvibes.cards.r.RustedRelic;
import com.github.laxika.magicalvibes.cards.s.StarfieldOfNyx;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Whether an effect applies to an entering permanent is judged on the permanent as it would exist on the battlefield,
 * its own static abilities included (CR 614.12), but what those look at is the battlefield without it. The rulings on
 * the Gods (2020-01-24): "As a God enters the battlefield, your devotion to its color will determine whether any
 * replacement effects that affect creatures entering the battlefield apply to that God. Because replacement effects are
 * considered before the God is on the battlefield, the mana symbols in its mana cost won't be counted when determining
 * this." and "When a God enters the battlefield, your devotion to its color (including the mana symbols in the mana cost
 * of the God itself) will determine if a creature entered the battlefield or not for abilities that trigger whenever a
 * creature enters the battlefield."
 */
@CardUsed({AuthorityOfTheConsuls.class, BloodMoon.class, ContainmentPriest.class, DarksteelRelic.class,
        GloriousAnthem.class, HeliodGodOfTheSun.class, HonorOfThePure.class, MasterBiomancer.class, OpenTheVaults.class,
        RustedRelic.class, StarfieldOfNyx.class})
@DisplayName("An entering permanent isn't counted by what decides how it enters")
class EnteringPermanentIsNotCountedTest extends BaseCardTest {

    @Test
    @DisplayName("A God with four other devotion enters untapped under Authority of the Consuls, whose trigger sees a creature")
    void godAtFourOthers() {
        harness.addToBattlefield(player2, new AuthorityOfTheConsuls());
        addDevotion(4);

        Permanent heliod = harness.enterBattlefieldAndReturn(player1, new HeliodGodOfTheSun());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, heliod)).isTrue();
        assertThat(heliod.isTapped()).isFalse();
        harness.assertLife(player2, 21);
    }

    @Test
    @DisplayName("A God with five other devotion enters as a creature, tapped under Authority of the Consuls")
    void godAtFiveOthers() {
        harness.addToBattlefield(player2, new AuthorityOfTheConsuls());
        addDevotion(5);

        Permanent heliod = harness.enterBattlefieldAndReturn(player1, new HeliodGodOfTheSun());

        assertThat(heliod.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Rusted Relic as the third artifact enters untapped, though it is a creature once it is there")
    void relicWithTwoOthers() {
        harness.addToBattlefield(player2, new AuthorityOfTheConsuls());
        addArtifacts(2);

        Permanent relic = harness.enterBattlefieldAndReturn(player1, new RustedRelic());
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, relic)).isTrue();
        assertThat(relic.isTapped()).isFalse();
        harness.assertLife(player2, 21);
    }

    @Test
    @DisplayName("Rusted Relic with three other artifacts enters as a creature, tapped")
    void relicWithThreeOthers() {
        harness.addToBattlefield(player2, new AuthorityOfTheConsuls());
        addArtifacts(3);

        Permanent relic = harness.enterBattlefieldAndReturn(player1, new RustedRelic());

        assertThat(relic.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Master Biomancer gives no counters to a God with four other devotion")
    void biomancerAndGodAtFourOthers() {
        harness.addToBattlefield(player1, new MasterBiomancer());
        addDevotion(4);

        Permanent heliod = harness.enterBattlefieldAndReturn(player1, new HeliodGodOfTheSun());

        assertThat(gqs.isCreature(gd, heliod)).isTrue();
        assertThat(heliod.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Master Biomancer gives counters to a God with five other devotion")
    void biomancerAndGodAtFiveOthers() {
        Permanent biomancer = harness.addToBattlefieldAndReturn(player1, new MasterBiomancer());
        addDevotion(5);
        int power = gqs.getEffectivePower(gd, biomancer);

        Permanent heliod = harness.enterBattlefieldAndReturn(player1, new HeliodGodOfTheSun());

        assertThat(heliod.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(power).isPositive();
    }

    @Test
    @DisplayName("Containment Priest doesn't exile a God with four other devotion")
    void priestAndGodAtFourOthers() {
        addDevotion(4);

        returnUnderPriest(new HeliodGodOfTheSun());

        harness.assertOnBattlefield(player1, "Heliod, God of the Sun");
    }

    @Test
    @DisplayName("Containment Priest exiles a God with five other devotion")
    void priestAndGodAtFiveOthers() {
        addDevotion(5);

        returnUnderPriest(new HeliodGodOfTheSun());

        harness.assertNotOnBattlefield(player1, "Heliod, God of the Sun");
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Containment Priest doesn't exile Rusted Relic as the third artifact")
    void priestAndRelicWithTwoOthers() {
        addArtifacts(2);

        returnUnderPriest(new RustedRelic());

        harness.assertOnBattlefield(player1, "Rusted Relic");
    }

    @Test
    @DisplayName("Containment Priest exiles Rusted Relic with three other artifacts")
    void priestAndRelicWithThreeOthers() {
        addArtifacts(3);

        returnUnderPriest(new RustedRelic());

        harness.assertNotOnBattlefield(player1, "Rusted Relic");
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Devotion that enters together with a God isn't counted either")
    void whatEntersTogetherIsNotCounted() {
        addDevotion(2);

        returnUnderPriest(new GloriousAnthem(), new GloriousAnthem(), new HeliodGodOfTheSun());

        harness.assertOnBattlefield(player1, "Heliod, God of the Sun");
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard() instanceof HeliodGodOfTheSun)
                .singleElement().satisfies(heliod -> assertThat(gqs.isCreature(gd, heliod)).isTrue());
    }

    @Test
    @DisplayName("A God newer than Starfield of Nyx is no creature without devotion, so it enters untapped")
    void enteringPermanentIsTheNewest() {
        harness.addToBattlefield(player2, new AuthorityOfTheConsuls());
        harness.addToBattlefield(player1, new StarfieldOfNyx());
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new BloodMoon());
        }

        assertThat(gqs.entersAsCreature(gd, player1.getId(), new Permanent(new HeliodGodOfTheSun()))).isFalse();
        Permanent heliod = harness.enterBattlefieldAndReturn(player1, new HeliodGodOfTheSun());

        assertThat(gqs.isCreature(gd, heliod)).isFalse();
        assertThat(heliod.isTapped()).isFalse();
    }

    /** White devotion for player 1: {W}{W} from each Glorious Anthem and {W} from Honor of the Pure. */
    private void addDevotion(int symbols) {
        for (int i = 0; i < symbols / 2; i++) {
            harness.addToBattlefield(player1, new GloriousAnthem());
        }
        if (symbols % 2 == 1) {
            harness.addToBattlefield(player1, new HonorOfThePure());
        }
    }

    private void addArtifacts(int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, new DarksteelRelic());
        }
    }

    private void returnUnderPriest(Card... cards) {
        harness.addToBattlefield(player2, new ContainmentPriest());
        harness.setGraveyard(player1, List.of(cards));
        harness.castFromHand(player1, new OpenTheVaults(), "{4}{W}{W}");
        harness.passBothPriorities();
    }
}
