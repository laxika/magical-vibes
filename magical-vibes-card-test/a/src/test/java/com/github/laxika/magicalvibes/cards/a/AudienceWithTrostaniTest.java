package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EnsoulArtifact;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AudienceWithTrostani.class, EnsoulArtifact.class})
class AudienceWithTrostaniTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a Plant and draws for distinct controlled creature token names")
    void createsPlantAndDrawsForDistinctControlledCreatureTokenNames() {
        harness.setHand(player1, List.of(new AudienceWithTrostani()));
        harness.addToBattlefield(player1, creatureToken("Bear"));
        harness.addToBattlefield(player1, creatureToken("Bear"));
        harness.addToBattlefield(player1, creatureToken("Spirit"));
        harness.addToBattlefield(player1, nontokenCreature("Bear"));
        harness.addToBattlefield(player1, artifactToken("Clue"));
        harness.addToBattlefield(player2, creatureToken("Opponent"));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castAudienceWithTrostani();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 3);
        assertThat(findPermanents(player1, "Plant Token")).singleElement()
                .satisfies(plant -> {
                    assertThat(gqs.getEffectivePower(gd, plant)).isZero();
                    assertThat(gqs.getEffectiveToughness(gd, plant)).isEqualTo(1);
                });
    }

    @Test
    @DisplayName("Counts the Plant token when it is the only creature token")
    void countsCreatedPlantToken() {
        harness.setHand(player1, List.of(new AudienceWithTrostani()));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castAudienceWithTrostani();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 1);
        assertThat(findPermanents(player1, "Plant Token")).hasSize(1);
    }

    @Test
    @DisplayName("An existing Plant Token does not increase the number of distinct names")
    void existingPlantTokenSharesTheCreatedTokensName() {
        harness.setHand(player1, List.of(new AudienceWithTrostani()));
        harness.addToBattlefield(player1, creatureToken("Plant Token"));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castAudienceWithTrostani();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 1);
        assertThat(findPermanents(player1, "Plant Token")).hasSize(2);
    }

    @Test
    @DisplayName("Repeated casts create multiple Plants but draw once per cast")
    void repeatedCastsDoNotIncreaseDistinctNames() {
        harness.setHand(player1, List.of(new AudienceWithTrostani()));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castAudienceWithTrostani();
        harness.setHand(player1, List.of(new AudienceWithTrostani()));
        castAudienceWithTrostani();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 2);
        assertThat(findPermanents(player1, "Plant Token")).hasSize(2);
    }

    @Test
    @CardUsed({AudienceWithTrostani.class, EnsoulArtifact.class})
    @DisplayName("Counts a noncreature artifact token that an Aura has made a creature")
    void countsAnimatedArtifactToken() {
        Permanent clue = harness.addToBattlefieldAndReturn(player1, artifactToken("Clue"));
        harness.setHand(player1, List.of(new EnsoulArtifact()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castEnchantment(player1, 0, clue.getId());
        harness.passBothPriorities();
        assertThat(gqs.isCreature(gd, clue)).isTrue();
        harness.setHand(player1, List.of(new AudienceWithTrostani()));
        int deckSizeBefore = gd.playerDecks.get(player1.getId()).size();

        castAudienceWithTrostani();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckSizeBefore - 2);
    }

    private void castAudienceWithTrostani() {
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    private Card creatureToken(String name) {
        Card card = new Card();
        card.setName(name);
        card.setManaCost("");
        card.setType(CardType.CREATURE);
        card.setToken(true);
        card.setPower(1);
        card.setToughness(1);
        return card;
    }

    private Card nontokenCreature(String name) {
        Card card = creatureToken(name);
        card.setToken(false);
        return card;
    }

    private Card artifactToken(String name) {
        Card card = creatureToken(name);
        card.setType(CardType.ARTIFACT);
        return card;
    }
}
