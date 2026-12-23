package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.r.RiseOfTheDarkRealms;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GolgariGraveTroll.class, GrizzlyBears.class, GiantSpider.class, Shock.class, Forest.class,
        HillGiant.class,
        RiseOfTheDarkRealms.class})
class GolgariGraveTrollTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with a +1/+1 counter for each creature card in its controller's graveyard")
    void entersWithCountersPerCreatureCard() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GiantSpider(), new Shock()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        castTroll();

        Permanent troll = findPermanent(player1, "Golgari Grave-Troll");
        assertThat(troll.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, troll)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, troll)).isEqualTo(2);
    }

    @Test
    @DisplayName("Removing a +1/+1 counter creates a regeneration shield")
    void removesCounterAndRegenerates() {
        Permanent troll = addReadyTroll(player1, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        prepareTurn();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(troll.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.regenerationShieldCount(troll.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Cannot activate without a +1/+1 counter")
    void cannotActivateWithoutCounter() {
        addReadyTroll(player1, 0);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        prepareTurn();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("May dredge six cards instead of drawing")
    void dredgesInsteadOfDrawing() {
        GolgariGraveTroll troll = new GolgariGraveTroll();
        List<Card> milled = List.of(
                new Forest(), new Forest(), new Forest(),
                new Forest(), new Forest(), new Forest());
        harness.setGraveyard(player1, List.of(troll));
        harness.setLibrary(player1, milled);

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).contains(troll);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(milled);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("May decline dredge and draw normally")
    void mayDeclineDredgeAndDrawNormally() {
        GolgariGraveTroll troll = new GolgariGraveTroll();
        List<Card> library = List.of(
                new Forest(), new Forest(), new Forest(),
                new Forest(), new Forest(), new Forest());
        harness.setGraveyard(player1, List.of(troll));
        harness.setLibrary(player1, library);

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).contains(library.getFirst());
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(troll);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(library.subList(1, library.size()));
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not offer dredge when the library has fewer than six cards")
    void doesNotOfferDredgeWithInsufficientLibrary() {
        GolgariGraveTroll troll = new GolgariGraveTroll();
        List<Card> library = List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest());
        harness.setGraveyard(player1, List.of(troll));
        harness.setLibrary(player1, library);

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(library.getFirst());
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(troll);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(library.subList(1, library.size()));
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Dies when it enters with no creature cards in its controller's graveyard")
    void diesWithoutEntryCounters() {
        harness.setGraveyard(player1, List.of(new Forest()));
        harness.setGraveyard(player2, List.of(new GolgariGraveTroll()));

        castTroll();

        assertThat(findPermanents(player1, "Golgari Grave-Troll")).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof GolgariGraveTroll);
    }

    @Test
    @DisplayName("Removing its last counter cannot regenerate a creature with zero toughness")
    void diesWhenLastCounterIsRemoved() {
        Permanent troll = addReadyTroll(player1, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        prepareTurn();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(troll);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(troll.getCard());
    }

    @Test
    @DisplayName("A resolved regeneration shield protects against later lethal damage")
    void regeneratesAfterLethalDamage() {
        Permanent troll = addReadyTroll(player1, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        prepareTurn();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, troll.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(troll);
        assertThat(troll.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gd.regenerationShieldCount(troll.getId())).isZero();
        assertThat(troll.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Removing a counter can make existing damage lethal before regeneration resolves")
    void diesFromExistingDamageWhenCounterIsRemoved() {
        Permanent troll = addReadyTroll(player1, 3);
        prepareTurn();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, troll.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(troll);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(troll);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(troll.getCard());
    }

    private void castTroll() {
        harness.castFromHand(player1, new GolgariGraveTroll(), "{4}{G}");

        harness.passBothPriorities();
    }

    private Permanent addReadyTroll(Player player, int counters) {
        Permanent troll = addCreatureReady(player, new GolgariGraveTroll());
        troll.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, counters);
        return troll;
    }

    private void prepareTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void resolveDraw() {
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
    }

    @Test
    @DisplayName("Returning with other creature cards, it counts itself and them, wherever it is in the graveyard")
    void countsItselfAndCreatureCardsReturningWithIt() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GolgariGraveTroll(), new HillGiant()));

        harness.castFromHand(player1, new RiseOfTheDarkRealms(), "{7}{B}{B}");
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Golgari Grave-Troll").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).singleElement()
                .isInstanceOf(RiseOfTheDarkRealms.class);
    }
}
