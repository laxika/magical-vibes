package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.b.BladeSplicer;
import com.github.laxika.magicalvibes.cards.s.SwornCompanions;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DraconicVisitor.class, BladeSplicer.class, SwornCompanions.class})
class DraconicVisitorTest extends BaseCardTest {

    @Test
    @DisplayName("An artifact token created under your control is a 5/5 red flying Dragon instead")
    void replacesArtifactTokenWithDragon() {
        harness.addToBattlefield(player1, new DraconicVisitor());
        harness.castFromHand(player1, new BladeSplicer(), "{2}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Phyrexian Golem")).isEmpty();
        assertThat(findPermanents(player1, "Dragon")).hasSize(1).allSatisfy(token -> {
            assertThat(token.getCard().isToken()).isTrue();
            assertThat(token.getCard().getType()).isEqualTo(CardType.CREATURE);
            assertThat(token.getCard().getAdditionalTypes()).doesNotContain(CardType.ARTIFACT);
            assertThat(token.getCard().getColor()).isEqualTo(CardColor.RED);
            assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.DRAGON);
            assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(5);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(5);
        });
    }

    @Test
    @DisplayName("Nonartifact tokens are created normally")
    void doesNotReplaceNonartifactTokens() {
        harness.addToBattlefield(player1, new DraconicVisitor());
        harness.castFromHand(player1, new SwornCompanions(), "{2}{W}");
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Soldier")).hasSize(2);
        assertThat(findPermanents(player1, "Dragon")).isEmpty();
    }

    @Test
    @DisplayName("An opponent's artifact tokens are not replaced")
    void doesNotReplaceOpponentsArtifactTokens() {
        harness.addToBattlefield(player1, new DraconicVisitor());
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new BladeSplicer(), "{2}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player2, "Phyrexian Golem")).hasSize(1);
        assertThat(findPermanents(player2, "Dragon")).isEmpty();
    }
}
