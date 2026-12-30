package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.t.TreasureCruise;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/** The handlers of the costs a spell pays by beholding or choosing an object, and delve's. */
@CardUsed({Forest.class, GrizzlyBears.class, LlanowarElves.class, TreasureCruise.class})
@DisplayName("Behold, choice and delve cost handlers")
class BeholdCostHandlersTest extends BaseCardTest {

    private final CostHandlerRegistry registry = GameTestEngineContext.get().getBean(CostHandlerRegistry.class);
    private final Card spell = new TreasureCruise();
    private final Card bearCard = new GrizzlyBears();
    private final Card elfCard = new LlanowarElves();
    private Permanent bear;
    private Permanent elf;

    @BeforeEach
    void setUp() {
        bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        elf = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(spell, bearCard, elfCard, new Forest()));
    }

    private CostContext cast() {
        return CostContext.spellCast(gd, player1, spell);
    }

    private <C extends CostEffect> CostObjects candidates(C cost) {
        return registry.handlerFor(cost).candidates(cast(), cost, 0);
    }

    private <C extends CostEffect> boolean accepts(C cost, CostObjects objects) {
        return registry.handlerFor(cost).check(cast(), cost, 0, objects).isEmpty();
    }

    private <C extends CostEffect> PaidCost pay(C cost, CostObjects objects) {
        AtomicReference<PaidCost> paid = new AtomicReference<>();
        harness.inMutationScope(() -> paid.set(registry.handlerFor(cost).pay(cast(), cost, 0, objects)));
        return paid.get();
    }

    private List<String> log() {
        return gd.gameLog.stream().map(GameLogEntry::plainText).toList();
    }

    @Test
    @DisplayName("A behold offers its caster's own permanents and hand cards of its quality (CR 701.4a)")
    void beholdOffersItsQuality() {
        CostObjects offered = candidates(new BeholdCost(CardSubtype.BEAR, 1));

        assertThat(offered.permanentIds()).containsExactly(bear.getId());
        assertThat(offered.handCards()).containsExactly(bearCard);
    }

    @Test
    @DisplayName("A behold of two takes a permanent and a hand card, but not one card twice")
    void beholdCountsDistinctObjects() {
        BeholdCost two = new BeholdCost(CardSubtype.BEAR, 2);

        assertThat(accepts(two, new CostObjects(List.of(bear.getId()), List.of(bearCard), List.of()))).isTrue();
        assertThat(accepts(two, CostObjects.handCards(List.of(bearCard, bearCard)))).isFalse();
        assertThat(accepts(two, CostObjects.permanents(List.of(bear.getId(), bear.getId())))).isFalse();
        assertThat(accepts(two, CostObjects.permanents(List.of(bear.getId())))).isFalse();
        assertThat(accepts(two, CostObjects.permanents(List.of(bear.getId(), elf.getId())))).isFalse();
    }

    @Test
    @DisplayName("Beholding reveals a hand card and moves nothing")
    void beholdMovesNothing() {
        pay(new BeholdCost(CardSubtype.BEAR, 1), CostObjects.handCards(List.of(bearCard)));

        assertThat(gd.playerHands.get(player1.getId())).contains(bearCard);
        assertThat(log()).contains(player1.getUsername() + " reveals Grizzly Bears from their hand to cast "
                + spell.getName() + ".");
    }

    @Test
    @DisplayName("An optional behold may name nothing, one of a chosen creature type only while no type is chosen")
    void optionalBeholdMayBeDeclined() {
        BeholdCost ofChosenType = BeholdCost.optionalChosenCreatureType(2);

        assertThat(accepts(BeholdCost.optional(CardSubtype.BEAR), CostObjects.NONE)).isTrue();
        assertThat(accepts(ofChosenType, CostObjects.NONE)).isTrue();
        assertThat(candidates(ofChosenType).isEmpty()).isTrue();
        assertThat(accepts(ofChosenType.ofType(CardSubtype.ELF), CostObjects.NONE)).isFalse();
        assertThat(accepts(ofChosenType.ofType(CardSubtype.ELF),
                new CostObjects(List.of(elf.getId()), List.of(elfCard), List.of()))).isTrue();
    }

    @Test
    @DisplayName("Behold and exile exiles the permanent or the hand card beheld")
    void beholdAndExileExiles() {
        BeholdAndExileCost cost = new BeholdAndExileCost(CardSubtype.BEAR);

        pay(cost, CostObjects.permanents(List.of(bear.getId())));
        pay(cost, CostObjects.handCards(List.of(bearCard)));

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(bear);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bearCard);
        assertThat(gd.findExiledCard(bear.getOriginalCard().getId())).isNotNull();
        assertThat(gd.findExiledCard(bearCard.getId())).isNotNull();
    }

    @Test
    @DisplayName("Choosing a creature or revealing a creature card gives its power as X")
    void chosenCreatureGivesItsPower() {
        ChooseCreatureOrRevealCreatureCardCost cost = new ChooseCreatureOrRevealCreatureCardCost();

        assertThat(candidates(cost).handCards()).containsExactly(bearCard, elfCard);
        assertThat(pay(cost, CostObjects.permanents(List.of(elf.getId()))).xValue()).isEqualTo(1);
        assertThat(pay(cost, CostObjects.handCards(List.of(bearCard))).xValue()).isEqualTo(2);
        assertThat(accepts(cost, new CostObjects(List.of(elf.getId()), List.of(bearCard), List.of()))).isFalse();
    }

    @Test
    @DisplayName("A creature or a warped creature card is chosen from the battlefield or from exile")
    void warpedCardIsChosenFromExile() {
        ChooseCreatureOrWarpedCardCost cost = new ChooseCreatureOrWarpedCardCost();
        Card warped = new GrizzlyBears();
        Card exiled = new GrizzlyBears();
        harness.inMutationScope(() -> {
            gd.addToExile(player1.getId(), warped);
            gd.addToExile(player1.getId(), exiled);
        });
        gd.warpExileEntryVersions.put(warped.getId(), gd.exileEntryVersions.getOrDefault(warped.getId(), 0L));

        assertThat(candidates(cost).permanentIds()).containsExactly(bear.getId(), elf.getId());
        assertThat(candidates(cost).exiledCards()).containsExactly(warped);
        assertThat(accepts(cost, CostObjects.exiledCards(List.of(warped)))).isTrue();
        assertThat(accepts(cost, CostObjects.exiledCards(List.of(exiled)))).isFalse();
        assertThat(accepts(cost, CostObjects.NONE)).isFalse();
    }

    @Test
    @DisplayName("Delve exiles any of its caster's graveyard cards but the spell itself")
    void delveExilesGraveyardCards() {
        Card first = new Forest();
        Card second = new Forest();
        harness.setGraveyard(player1, List.of(spell, first, second));
        DelveCost cost = new DelveCost();

        assertThat(candidates(cost).graveyardCards()).containsExactly(first, second);
        assertThat(accepts(cost, CostObjects.NONE)).isTrue();
        assertThat(accepts(cost, CostObjects.graveyardCards(List.of(first, first)))).isFalse();
        assertThat(accepts(cost, CostObjects.graveyardCards(List.of(spell)))).isFalse();

        pay(cost, CostObjects.graveyardCards(List.of(second)));

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spell, first);
        assertThat(gd.findExiledCard(second.getId())).isNotNull();
    }
}
