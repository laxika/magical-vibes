package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.cards.i.ImpassionedOrator;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ConjureCandidates;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({OrnateImitations.class, LlanowarElves.class, GrizzlyBears.class, ThayanEvokers.class, SoulWarden.class,
        ImpassionedOrator.class})
class OrnateImitationsTest extends BaseCardTest {

    private static final CardPrinting ELVES = new CardPrinting(
            "10E", "274", LlanowarElves.class.getName(), "LlanowarElves", false, LlanowarElves::new);
    private static final CardPrinting BEARS = new CardPrinting(
            "10E", "268", GrizzlyBears.class.getName(), "GrizzlyBears", false, GrizzlyBears::new);
    private static final CardPrinting WARDEN = new CardPrinting(
            "10E", "44", SoulWarden.class.getName(), "SoulWarden", false, SoulWarden::new);
    private static final CardPrinting ORATOR = new CardPrinting(
            "RNA", "12", ImpassionedOrator.class.getName(), "ImpassionedOrator", false, ImpassionedOrator::new);

    private ConjureCandidates conjureCandidates;

    @BeforeEach
    void startPinning() {
        conjureCandidates = ConjureCandidates.pinning();
    }

    @AfterEach
    void restoreRandomPicks() {
        conjureCandidates.restore();
    }

    private void castWithX(int x) {
        harness.setHand(player1, List.of(new OrnateImitations()));
        harness.addMana(player1, ManaColor.COLORLESS, x);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveSorcery(player1, 0, x);
    }

    @Test
    @DisplayName("Conjures one creature card of each mana value from 1 through X")
    void conjuresOneRandomCreatureForEachManaValueThroughX() {
        conjureCandidates.pin(CardType.CREATURE, 1, ELVES).pin(CardType.CREATURE, 2, BEARS);

        castWithX(2);

        List<Permanent> conjured = gd.playerBattlefields.get(player1.getId());
        assertThat(conjured).extracting(permanent -> permanent.getCard().getName())
                .containsExactlyInAnyOrder("Llanowar Elves", "Grizzly Bears");
        assertThat(conjured).noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("The conjured creatures enter together, so each sees the other enter")
    void conjuredCreaturesEnterTogether() {
        conjureCandidates.pin(CardType.CREATURE, 1, WARDEN).pin(CardType.CREATURE, 2, ORATOR);
        harness.setLife(player1, 20);

        castWithX(2);
        resolveAllTriggers();

        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Conjuring several creatures is one conjure event")
    void conjuringSeveralCreaturesTriggersConjureAbilityOnce() {
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        conjureCandidates.pin(CardType.CREATURE, 1, ELVES).pin(CardType.CREATURE, 2, BEARS);

        castWithX(2);
        resolveAllTriggers();

        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The conjured creature is an untapped, summoning-sick card its conjurer owns, not a token")
    void conjuredCreatureIsAnOwnedCard() {
        conjureCandidates.pin(CardType.CREATURE, 1, ELVES);

        castWithX(1);

        Permanent conjured = findPermanent(player1, "Llanowar Elves");
        assertThat(conjured.getCard().isToken()).isFalse();
        assertThat(conjured.getCard().getOwnerId()).isEqualTo(player1.getId());
        assertThat(conjured.isTapped()).isFalse();
        assertThat(conjured.isSummoningSick()).isTrue();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("X can't be 0")
    void cannotBeCastWithZeroX() {
        harness.setHand(player1, List.of(new OrnateImitations()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
    }
}
