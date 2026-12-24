package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.s.SlipOnTheRing;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BaneslayerAspirant.class, SlipOnTheRing.class, TurnToFrog.class})
class BaneslayerAspirantTest extends BaseCardTest {

    @Test
    @DisplayName("Without an emblem, Baneslayer Aspirant has no bonus")
    void noEmblemMeansNoBonus() {
        Permanent aspirant = addCreatureReady(player1, new BaneslayerAspirant());

        assertThat(gqs.getEffectivePower(gd, aspirant)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, aspirant)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.LIFELINK)).isFalse();
    }

    @Test
    @DisplayName("Having an emblem gives Baneslayer Aspirant +3/+3 and three keywords")
    void emblemGrantsBonus() {
        Permanent aspirant = addCreatureReady(player1, new BaneslayerAspirant());
        gd.emblems.add(new Emblem(player1.getId(), List.of(), new BaneslayerAspirant()));

        assertThat(gqs.getEffectivePower(gd, aspirant)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, aspirant)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("The Ring, the emblem the Ring tempting you gives, satisfies Baneslayer Aspirant")
    void ringEmblemGrantsBonus() {
        Permanent aspirant = addCreatureReady(player1, new BaneslayerAspirant());
        harness.setHand(player1, List.of(new SlipOnTheRing()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveInstant(player1, 0, aspirant.getId());

        Permanent returned = findPermanent(player1, "Baneslayer Aspirant");
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, returned, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("An opponent's emblem does not satisfy Baneslayer Aspirant")
    void opponentEmblemDoesNotGrantBonus() {
        Permanent aspirant = addCreatureReady(player1, new BaneslayerAspirant());
        gd.emblems.add(new Emblem(player2.getId(), List.of(), null));

        assertThat(gqs.getEffectivePower(gd, aspirant)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Multiple emblems grant the bonus only once")
    void multipleEmblemsDoNotMultiplyBonus() {
        Permanent aspirant = addCreatureReady(player1, new BaneslayerAspirant());
        gd.emblems.add(new Emblem(player1.getId(), List.of(), new BaneslayerAspirant()));
        gd.emblems.add(new Emblem(player1.getId(), List.of(), new BaneslayerAspirant()));

        assertThat(gqs.getEffectivePower(gd, aspirant)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, aspirant)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("Each Aspirant grants its bonus only to itself")
    void multipleAspirantsDoNotBoostEachOther() {
        Permanent first = addCreatureReady(player1, new BaneslayerAspirant());
        Permanent second = addCreatureReady(player1, new BaneslayerAspirant());
        gd.emblems.add(new Emblem(player1.getId(), List.of(), new BaneslayerAspirant()));

        for (Permanent aspirant : List.of(first, second)) {
            assertThat(gqs.getEffectivePower(gd, aspirant)).isEqualTo(5);
            assertThat(gqs.getEffectiveToughness(gd, aspirant)).isEqualTo(5);
        }
    }

    @Test
    @DisplayName("With an emblem, unblocked combat damage from Baneslayer Aspirant is 5 and gains its controller 5 life")
    void boostedCombatDamageGainsLife() {
        addCreatureReady(player1, new BaneslayerAspirant());
        gd.emblems.add(new Emblem(player1.getId(), List.of(), new BaneslayerAspirant()));
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        declareAttackers(List.of(0));
        resolveCombat();

        harness.assertLife(player1, 25);
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("Losing all abilities removes the whole bonus even while its controller has an emblem")
    @CardUsed({BaneslayerAspirant.class, TurnToFrog.class})
    void losingAllAbilitiesRemovesBonus() {
        Permanent aspirant = addCreatureReady(player1, new BaneslayerAspirant());
        gd.emblems.add(new Emblem(player1.getId(), List.of(), new BaneslayerAspirant()));
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0, aspirant.getId());

        assertThat(gqs.getEffectivePower(gd, aspirant)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, aspirant)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.LIFELINK)).isFalse();
    }

    @Test
    @DisplayName("The bonus follows the current controller's emblems")
    void changingControllerReevaluatesBonus() {
        Permanent aspirant = addCreatureReady(player1, new BaneslayerAspirant());
        gd.emblems.add(new Emblem(player1.getId(), List.of(), new BaneslayerAspirant()));
        assertThat(gqs.getEffectivePower(gd, aspirant)).isEqualTo(5);

        gd.playerBattlefields.get(player1.getId()).remove(aspirant);
        gd.playerBattlefields.get(player2.getId()).add(aspirant);

        assertThat(gqs.getEffectivePower(gd, aspirant)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, aspirant)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.LIFELINK)).isFalse();

        gd.emblems.add(new Emblem(player2.getId(), List.of(), null));

        assertThat(gqs.getEffectivePower(gd, aspirant)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, aspirant)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, aspirant, Keyword.LIFELINK)).isTrue();
    }
}
