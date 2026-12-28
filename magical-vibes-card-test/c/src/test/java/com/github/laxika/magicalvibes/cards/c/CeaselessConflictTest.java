package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CeaselessConflict.class, GrizzlyBears.class})
class CeaselessConflictTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys all creatures and creates one Spirit for each nontoken creature the caster controlled")
    void destroysCreaturesAndCountsOnlyNontokenCreatures() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, spiritToken());
        addCreatureReady(player2, new GrizzlyBears());

        castCeaselessConflict();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(findPermanents(player1, "Spirit")).hasSize(2);
        assertThat(findPermanents(player2, "Spirit")).isEmpty();
        assertThat(findPermanents(player1, "Spirit")).allSatisfy(this::assertSpirit);
    }

    @Test
    @DisplayName("Regeneration and indestructible creatures survive without creating Spirits")
    void creaturesNotDestroyedDoNotCount() {
        Permanent indestructible = addCreatureReady(player1, new GrizzlyBears());
        PermanentGrants.keywordUntilEndOfTurn(gd, indestructible, Keyword.INDESTRUCTIBLE);
        Permanent regenerating = addCreatureReady(player2, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, regenerating.getId(), 1);

        castCeaselessConflict();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(indestructible);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(regenerating);
        assertThat(findPermanents(player1, "Spirit")).isEmpty();
        assertThat(findPermanents(player2, "Spirit")).isEmpty();
    }

    @Test
    @DisplayName("An empty battlefield creates no Spirits")
    void emptyBattlefieldCreatesNoSpirits() {
        castCeaselessConflict();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Ceaseless Conflict");
    }

    @Test
    @DisplayName("Destroying only the caster's tokens and opposing creatures creates no Spirits")
    void tokensAndOpposingCreaturesDoNotCreateSpirits() {
        addCreatureReady(player1, spiritToken());
        addCreatureReady(player2, new GrizzlyBears());

        castCeaselessConflict();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A regenerated creature controlled by the caster does not contribute to the Spirit count")
    void casterRegenerationDoesNotCountAsDestruction() {
        Permanent regenerating = addCreatureReady(player1, new GrizzlyBears());
        WaitingEffects.addRegenerationShields(gd, regenerating.getId(), 1);
        addCreatureReady(player1, new GrizzlyBears());

        castCeaselessConflict();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(regenerating).hasSize(2);
        assertThat(regenerating.isTapped()).isTrue();
        assertThat(findPermanents(player1, "Spirit")).singleElement().satisfies(this::assertSpirit);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    private void castCeaselessConflict() {
        harness.castFromHand(player1, new CeaselessConflict(), "{3}{W}{W}");
        harness.passBothPriorities();
    }

    private void assertSpirit(Permanent spirit) {
        assertThat(spirit.getCard().getPower()).isEqualTo(3);
        assertThat(spirit.getCard().getToughness()).isEqualTo(2);
        assertThat(spirit.getCard().getColors()).containsExactlyInAnyOrder(CardColor.RED, CardColor.WHITE);
        assertThat(spirit.getCard().getSubtypes()).containsExactly(CardSubtype.SPIRIT);
        assertThat(spirit.getCard().getKeywords()).doesNotContain(Keyword.FLYING);
        assertThat(spirit.getCard().isToken()).isTrue();
    }

    private static Card spiritToken() {
        Card token = new Card();
        token.setName("Spirit Token");
        token.setType(CardType.CREATURE);
        token.setColor(CardColor.WHITE);
        token.setColors(List.of(CardColor.RED, CardColor.WHITE));
        token.setSubtypes(List.of(CardSubtype.SPIRIT));
        token.setPower(3);
        token.setToughness(2);
        token.setToken(true);
        return token;
    }
}
