package com.github.laxika.magicalvibes.layers;

import com.github.laxika.magicalvibes.cards.g.GravitationalShift;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KothOfTheHammer;
import com.github.laxika.magicalvibes.cards.l.Levitation;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * An emblem's static abilities apply in the layers with every other continuous effect: with the emblem's timestamp, and
 * seen by the effects of later layers.
 */
@CardUsed({GravitationalShift.class, GrizzlyBears.class, KothOfTheHammer.class, Levitation.class})
class EmblemLayersTest extends BaseCardTest {

    private Permanent add(UUID playerId, Card card) {
        card.setOwnerId(playerId);
        Permanent permanent = new Permanent(card);
        permanent.setTimestamp(gd.nextTimestamp());
        gd.playerBattlefields.get(playerId).add(permanent);
        return permanent;
    }

    private void giveEmblem(CardEffect... effects) {
        gd.emblems.add(new Emblem(player1.getId(), List.of(effects), new KothOfTheHammer(), List.of(),
                gd.nextTimestamp()));
    }

    private String powerToughness(Permanent permanent) {
        return gqs.getEffectivePower(gd, permanent) + "/" + gqs.getEffectiveToughness(gd, permanent);
    }

    @Test
    @DisplayName("A creature that flies because of an emblem gets the boost for creatures with flying")
    void emblemKeywordIsSeenByLaterLayers() {
        add(player1.getId(), new GravitationalShift());
        Permanent bears = add(player1.getId(), new GrizzlyBears());
        Permanent opposing = add(player2.getId(), new GrizzlyBears());
        giveEmblem(new StaticBoostEffect(2, 2, Set.of(Keyword.FLYING), Subjects.creaturesYouControl()));

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
        assertThat(powerToughness(bears)).isEqualTo("6/4");
        assertThat(gqs.hasKeyword(gd, opposing, Keyword.FLYING)).isFalse();
        assertThat(powerToughness(opposing)).isEqualTo("0/2");
    }

    @Test
    @DisplayName("An emblem's grant to creatures with flying reaches one that an older effect made fly")
    void emblemFilterSeesOlderKeywordGrant() {
        add(player1.getId(), new Levitation());
        Permanent bears = add(player1.getId(), new GrizzlyBears());
        giveEmblem(new GrantKeywordEffect(Set.of(Keyword.VIGILANCE), Subjects.creaturesYouControl(),
                new PermanentHasKeywordPredicate(Keyword.FLYING)));

        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Losing all abilities removes what an older emblem gave and keeps its boost")
    void newerAbilityLossRemovesEmblemGrants() {
        Permanent bears = add(player1.getId(), new GrizzlyBears());
        giveEmblem(new StaticBoostEffect(1, 1, Set.of(Keyword.FLYING), Subjects.creaturesYouControl()), drawAbility());
        assertThat(gqs.computeStaticBonus(gd, bears).grantedActivatedAbilities()).hasSize(1);

        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, bears);

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
        assertThat(gqs.computeStaticBonus(gd, bears).grantedActivatedAbilities()).isEmpty();
        assertThat(powerToughness(bears)).isEqualTo("3/3");
    }

    @Test
    @DisplayName("A creature that lost all abilities gains what a newer emblem gives")
    void newerEmblemGrantsAfterAbilityLoss() {
        Permanent bears = add(player1.getId(), new GrizzlyBears());
        PermanentGrants.loseAllAbilitiesUntilEndOfTurn(gd, bears);

        giveEmblem(new GrantKeywordEffect(Set.of(Keyword.FLYING), Subjects.creaturesYouControl()), drawAbility());

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
        assertThat(gqs.computeStaticBonus(gd, bears).grantedActivatedAbilities()).hasSize(1);
    }

    private static GrantActivatedAbilityEffect drawAbility() {
        return new GrantActivatedAbilityEffect(new ActivatedAbility(true, null, List.of(new DrawCardEffect()),
                "{T}: Draw a card."), Subjects.creaturesYouControl());
    }
}
