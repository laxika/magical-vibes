package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.ImprisonedInTheMoon;
import com.github.laxika.magicalvibes.cards.k.KormusBell;
import com.github.laxika.magicalvibes.cards.l.Levitation;
import com.github.laxika.magicalvibes.cards.n.NaturesRevolt;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.r.RustedRelic;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TitaniasSong;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Whether a permanent is a creature is decided by the finished layer 4, also for effects of later layers. */
@CardUsed({Forest.class, GrizzlyBears.class, ImprisonedInTheMoon.class, KormusBell.class, Levitation.class,
        NaturesRevolt.class, Ornithopter.class, RustedRelic.class, Swamp.class, TitaniasSong.class})
class AnimationLayersTest extends BaseCardTest {

    private Permanent add(Card card) {
        card.setOwnerId(player1.getId());
        Permanent permanent = new Permanent(card);
        permanent.setTimestamp(gd.nextTimestamp());
        gd.playerBattlefields.get(player1.getId()).add(permanent);
        return permanent;
    }

    private void attach(Card aura, Permanent host) {
        add(aura).setAttachedTo(host.getId());
    }

    private String powerToughness(Permanent permanent) {
        return gqs.getEffectivePower(gd, permanent) + "/" + gqs.getEffectiveToughness(gd, permanent);
    }

    private void assertNoCreature(Permanent permanent) {
        assertThat(gqs.isCreature(gd, permanent)).isFalse();
        assertThat(gqs.hasKeyword(gd, permanent, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("An animated land that a newer effect makes only a land gets nothing creatures get")
    void newerLandOnlyEffectEndsLandAnimation() {
        add(new NaturesRevolt());
        Permanent forest = add(new Forest());
        attach(new ImprisonedInTheMoon(), forest);
        add(new Levitation());

        assertNoCreature(forest);
    }

    @Test
    @DisplayName("An artifact that animates itself and that a newer effect makes only a land gets nothing creatures get")
    void newerLandOnlyEffectEndsSelfAnimation() {
        Permanent relic = add(new RustedRelic());
        add(new Ornithopter());
        add(new Ornithopter());
        add(new Ornithopter());
        attach(new ImprisonedInTheMoon(), relic);
        add(new Levitation());

        assertNoCreature(relic);
    }

    @Test
    @DisplayName("A face-down land gets nothing creatures get")
    void faceDownLandIsNoCreature() {
        Permanent land = add(new GrizzlyBears());
        land.setFaceDown(2, 2, Set.of(CardType.LAND), Set.of(CardSubtype.FOREST));
        add(new Levitation());

        assertNoCreature(land);
    }

    @Test
    @DisplayName("A land that already animates itself has the base power and toughness of a newer effect on all lands")
    void allLandsEffectAppliesToSelfAnimatedLand() {
        Permanent relic = add(new RustedRelic());
        add(new Ornithopter());
        add(new Ornithopter());
        add(new Ornithopter());
        PermanentGrants.cardType(gd, relic, CardType.LAND);
        assertThat(powerToughness(relic)).isEqualTo("5/5");

        add(new NaturesRevolt());

        assertThat(powerToughness(relic)).isEqualTo("2/2");
    }

    @Test
    @DisplayName("Lands an artifact animated keep their color and size once the artifact loses its abilities")
    void landAnimationOutlastsAbilityLoss() {
        add(new KormusBell());
        Permanent swamp = add(new Swamp());
        add(new TitaniasSong());

        assertThat(gqs.isCreature(gd, swamp)).isTrue();
        assertThat(gqs.getEffectiveColors(gd, swamp)).containsExactly(CardColor.BLACK);
        assertThat(powerToughness(swamp)).isEqualTo("1/1");
    }

    @Test
    @DisplayName("A creature made only a land has lost its creature types and gained the land type")
    void changedTypesAreReported() {
        Permanent bears = add(new GrizzlyBears());
        attach(new ImprisonedInTheMoon(), bears);

        assertThat(gqs.computeStaticBonus(gd, bears).removedSubtypes()).containsExactly(CardSubtype.BEAR);
        assertThat(gqs.computeStaticBonus(gd, bears).grantedSubtypes()).isEmpty();
        assertThat(gqs.getEffectiveCardTypes(gd, bears)).containsExactly(CardType.LAND);
    }

    @Test
    @DisplayName("A creature that gained changeling has every creature type, which its view doesn't list one by one")
    void gainedChangelingStandsForItsTypes() {
        Permanent bears = add(new GrizzlyBears());
        PermanentGrants.keyword(gd, bears, Keyword.CHANGELING);

        assertThat(gqs.hasEffectiveSubtype(gd, bears, CardSubtype.GOBLIN)).isTrue();
        assertThat(gqs.computeStaticBonus(gd, bears).grantedSubtypes()).isEmpty();
    }
}
