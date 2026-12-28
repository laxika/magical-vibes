package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.rules.CastHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({ElementalEruption.class, GrizzlyBears.class})
class ElementalEruptionTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a 4/4 flying Dragon Elemental token with prowess")
    void createsDragonElementalToken() {
        castElementalEruption();

        resolveAllTriggers();

        List<Permanent> tokens = findPermanents(player1, "Dragon Elemental");
        assertThat(tokens).hasSize(1);
        Permanent token = tokens.getFirst();
        assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
        assertThat(token.getCard().getSubtypes())
                .containsExactlyInAnyOrder(CardSubtype.DRAGON, CardSubtype.ELEMENTAL);
        assertThat(token.getCard().getKeywords()).contains(Keyword.FLYING, Keyword.PROWESS);
    }

    @Test
    @DisplayName("Storm creates one copy for each spell cast before Elemental Eruption")
    void stormCopiesForEachPriorSpell() {
        GameData gd = harness.getGameData();
        castEarlierThisTurn(gd, player1.getId(), new GrizzlyBears());
        castEarlierThisTurn(gd, player2.getId(), new GrizzlyBears());

        castElementalEruption();

        harness.passBothPriorities();

        assertThat(gd.stack.stream().filter(StackEntry::isCopy)).hasSize(2);

        resolveAllTriggers();

        assertThat(findPermanents(player1, "Dragon Elemental")).hasSize(3);
    }

    @Test
    @DisplayName("Dragon prowess triggers for a subsequent cast but not its storm copies")
    void prowessTriggersOnlyForCastSpell() {
        castElementalEruption();
        resolveAllTriggers();
        Permanent firstDragon = findPermanent(player1, "Dragon Elemental");

        castElementalEruption();
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, firstDragon)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, firstDragon)).isEqualTo(5);
        assertThat(findPermanents(player1, "Dragon Elemental")).hasSize(3);
        assertThat(findPermanents(player1, "Dragon Elemental").stream()
                .filter(token -> token != firstDragon))
                .allSatisfy(token -> {
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
                    assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
                });
        assertThat(CastHistory.countCast(gd.turnHistory())).isEqualTo(2);
    }

    @Test
    @DisplayName("Storm counts are fixed when cast and exclude spells recorded afterward")
    void stormDoesNotCountLaterSpells() {
        castEarlierThisTurn(gd, player2.getId(), new GrizzlyBears());
        castElementalEruption();
        castEarlierThisTurn(gd, player2.getId(), new GrizzlyBears());

        harness.passBothPriorities();

        assertThat(gd.stack.stream().filter(StackEntry::isCopy)).hasSize(1);
        resolveAllTriggers();
        assertThat(findPermanents(player1, "Dragon Elemental")).hasSize(2);
    }

    private void castElementalEruption() {
        harness.setHand(player1, List.of(new ElementalEruption()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castSorcery(player1, 0, 0);
    }
}
