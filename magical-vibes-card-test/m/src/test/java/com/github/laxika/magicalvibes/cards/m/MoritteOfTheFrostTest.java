package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.g.GideonBlackblade;
import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.a.ArcticTreeline;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RavenousLindwurm;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({MoritteOfTheFrost.class, GrizzlyBears.class, DarksteelRelic.class,
        ArcticTreeline.class, RavenousLindwurm.class})
class MoritteOfTheFrostTest extends BaseCardTest {

    @Test
    @DisplayName("copies a creature with legendary, snow, changeling, and two counters")
    void copiesCreatureWithCopyExceptions() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        castMoritte();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Grizzly Bears"));

        Permanent copy = morittePermanent();
        assertThat(copy.getCard().getSupertypes())
                .contains(CardSupertype.LEGENDARY, CardSupertype.SNOW);
        assertThat(copy.getCard().getKeywords()).contains(Keyword.CHANGELING);
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(4);
    }

    @Test
    @DisplayName("does not add creature-only copy exceptions to a noncreature copy")
    void copiesNoncreatureWithoutCreatureOnlyExceptions() {
        harness.addToBattlefield(player1, new DarksteelRelic());
        castMoritte();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Darksteel Relic"));

        Permanent copy = morittePermanent();
        assertThat(copy.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(copy.getCard().hasType(CardType.CREATURE)).isFalse();
        assertThat(copy.getCard().getSupertypes())
                .contains(CardSupertype.LEGENDARY, CardSupertype.SNOW);
        assertThat(copy.getCard().getKeywords()).doesNotContain(Keyword.CHANGELING);
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("can copy only a permanent controlled by its controller")
    void cannotCopyOpponentPermanent() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castMoritte();

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Moritte of the Frost");
        harness.assertInGraveyard(player1, "Moritte of the Frost");
    }

    @Test
    void decliningCopyDoesNotGrantCounters() {
        harness.addToBattlefield(player1, new RavenousLindwurm());
        castMoritte();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Moritte of the Frost");
        harness.assertInGraveyard(player1, "Moritte of the Frost");
        harness.assertOnBattlefield(player1, "Ravenous Lindwurm");
    }

    @Test
    void doesNotCopyCountersOrTappedState() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new RavenousLindwurm());
        original.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);
        original.tap();
        castMoritte();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());

        Permanent copy = morittePermanent();
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(8);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(8);
        assertThat(copy.isTapped()).isFalse();
        assertThat(original.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(original.isTapped()).isTrue();
    }

    @Test
    void copiedEntersAbilityTriggers() {
        harness.addToBattlefield(player1, new RavenousLindwurm());
        harness.setLife(player1, 12);
        harness.setLife(player2, 17);
        castMoritte();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player1, "Ravenous Lindwurm"));
        harness.passBothPriorities();

        harness.assertLife(player1, 16);
        harness.assertLife(player2, 17);
        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(2);
    }

    @Test
    void copiesLandAndItsEntersTappedReplacement() {
        Permanent original = harness.addToBattlefieldAndReturn(player1, new ArcticTreeline());
        original.untap();
        castMoritte();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());

        Permanent copy = morittePermanent();
        assertThat(copy.getCard().hasType(CardType.LAND)).isTrue();
        assertThat(copy.getCard().hasType(CardType.CREATURE)).isFalse();
        assertThat(copy.getCard().getSupertypes()).contains(CardSupertype.LEGENDARY, CardSupertype.SNOW);
        assertThat(copy.getCard().getKeywords()).doesNotContain(Keyword.CHANGELING);
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(copy.isTapped()).isTrue();
        assertThat(original.isTapped()).isFalse();
    }

    private void castMoritte() {
        harness.setHand(player1, List.of(new MoritteOfTheFrost()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castCreature(player1, 0);
    }

    private Permanent morittePermanent() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getName().equals("Moritte of the Frost"))
                .findFirst()
                .orElseThrow();
    }

    @Test
    @CardUsed({GideonBlackblade.class})
    @DisplayName("Copying a planeswalker that is a creature on its controller's turn, it enters with the counters and changeling")
    void copyOfGideonBlackbladeIsACreatureAsItEnters() {
        Permanent gideon = harness.enterBattlefieldAndReturn(player1, new GideonBlackblade());
        castMoritte();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, gideon.getId());

        Permanent copy = morittePermanent();
        assertThat(gqs.isCreature(gd, copy)).isTrue();
        assertThat(copy.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(copy.getCard().getKeywords()).contains(Keyword.CHANGELING);
    }
}
