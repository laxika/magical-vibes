package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.Juggernaut;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CraftMaterialCost;
import com.github.laxika.magicalvibes.model.effect.ExertSelfCost;
import com.github.laxika.magicalvibes.model.effect.ExileArtifactsWithTotalManaValueCost;
import com.github.laxika.magicalvibes.model.effect.ExileInstantOrSorcerySpellCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.RevealTwoCardsSharingColorCost;
import com.github.laxika.magicalvibes.model.effect.RevealXCardsFromHandCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The handlers of costs only an activated ability has: exert, a spell exiled from the stack, cards revealed from hand,
 * artifacts exiled for their total mana value and craft materials. Covers what each can pay, what it refuses and what
 * paying it does.
 */
@CardUsed({GrizzlyBears.class, LlanowarElves.class, GiantGrowth.class, Shock.class, SerraAngel.class,
        Ornithopter.class, SolRing.class, Juggernaut.class})
@DisplayName("Ability-only cost handlers")
class AbilityOnlyCostHandlersTest extends BaseCardTest {

    private final CostHandlerRegistry registry = GameTestEngineContext.get().getBean(CostHandlerRegistry.class);

    private <C extends CostEffect> CostHandler<C> handler(C cost) {
        return registry.handlerFor(cost);
    }

    /** Pays {@code cost} through its handler inside the game's mutation scope, as every engine payment is. */
    private <C extends CostEffect> PaidCost pay(C cost, CostContext context, int xValue, CostObjects objects) {
        AtomicReference<PaidCost> paid = new AtomicReference<>();
        harness.inMutationScope(() -> {
            GameActionException.throwIfPresent(handler(cost).check(context, cost, xValue, objects));
            paid.set(handler(cost).pay(context, cost, xValue, objects));
        });
        return paid.get();
    }

    private CostContext activation(Permanent source) {
        return CostContext.activation(gd, player1, source.getCard(), source.getId());
    }

    private List<String> log() {
        return gd.gameLog.stream().map(GameLogEntry::plainText).toList();
    }

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Nested
    @DisplayName("Exert this permanent")
    class ExertSelf {

        @Test
        @DisplayName("Exerts the source so it won't untap during its controller's next untap step")
        void exertsTheSource() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            pay(new ExertSelfCost(), activation(bears), 0, CostObjects.NONE);

            assertThat(gd.nextUntapStepSkips(bears.getId(), player1.getId())).hasSize(1);
            assertThat(gd.nextUntapStepSkips(bears.getId(), player2.getId())).isEmpty();
            assertThat(log()).anyMatch(line -> line.contains("exerts Grizzly Bears"));
        }

        @Test
        @DisplayName("Can't be paid when the source isn't on the battlefield")
        void cantBePaidOffTheBattlefield() {
            CostContext fromHand = CostContext.activation(gd, player1, new GrizzlyBears(), null);

            assertThat(handler(new ExertSelfCost()).canPay(fromHand, new ExertSelfCost(), 0)).isFalse();
        }
    }

    @Nested
    @DisplayName("Exile an instant or sorcery spell")
    class ExileSpell {

        @Test
        @DisplayName("Exiles the chosen instant or sorcery spell its payer controls from the stack")
        void exilesTheSpell() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Card shock = new Shock();
            StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, shock, player1.getId(), "Shock",
                    List.of());
            gd.stack.add(spell);
            gd.stack.add(new StackEntry(new SerraAngel(), player1.getId()));
            CostObjects candidates = handler(new ExileInstantOrSorcerySpellCost())
                    .candidates(activation(bears), new ExileInstantOrSorcerySpellCost(), 0);

            PaidCost paid = pay(new ExileInstantOrSorcerySpellCost(), activation(bears), 0, candidates);

            assertThat(candidates.stackCards()).extracting(Card::getName).containsExactly("Shock");
            assertThat(gd.stack).doesNotContain(spell);
            assertThat(gd.findExiledCard(shock.getId())).isNotNull();
            assertThat(paid.cards()).extracting(Card::getName).containsExactly("Shock");
        }

        @Test
        @DisplayName("Can't be paid with an opponent's spell")
        void refusesAnOpponentsSpell() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Card shock = new Shock();
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, shock, player2.getId(), "Shock", List.of()));

            assertThat(handler(new ExileInstantOrSorcerySpellCost())
                    .canPay(activation(bears), new ExileInstantOrSorcerySpellCost(), 0)).isFalse();
            assertThat(handler(new ExileInstantOrSorcerySpellCost()).check(activation(bears),
                    new ExileInstantOrSorcerySpellCost(), 0, CostObjects.stackCards(List.of(shock))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("no longer on the stack"));
        }
    }

    @Nested
    @DisplayName("Reveal cards from hand")
    class RevealFromHand {

        @Test
        @DisplayName("Reveals exactly X matching cards and keeps them in hand")
        void revealsXMatchingCards() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Card elves = new LlanowarElves();
            Card growth = new GiantGrowth();
            harness.setHand(player1, List.of(elves, growth, new Shock()));
            RevealXCardsFromHandCost cost = new RevealXCardsFromHandCost(new CardColorPredicate(CardColor.GREEN));

            assertThat(handler(cost).canPay(activation(bears), cost, 3)).isFalse();
            assertThat(handler(cost).check(activation(bears), cost, 2,
                    CostObjects.handCards(List.of(elves))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("Must select exactly 2 cards to reveal"));

            pay(cost, activation(bears), 2, CostObjects.handCards(List.of(elves, growth)));

            assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
            assertThat(log()).anyMatch(line -> line.contains("reveals Llanowar Elves, Giant Growth as a cost."));
        }

        @Test
        @DisplayName("Reveals one matching card and gives its mana value as X when the cost tracks it")
        void revealsOneMatchingCard() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            CostContext context = CostContext.turningFaceUp(gd, player1, bears);
            Card angel = new SerraAngel();
            Card shock = new Shock();
            harness.setHand(player1, List.of(angel, shock));
            RevealCardFromHandCost cost = new RevealCardFromHandCost(
                    new CardColorPredicate(CardColor.WHITE), "white", true);

            assertThat(handler(cost).candidates(context, cost, 0).handCards()).containsExactly(angel);
            assertThat(handler(cost).check(context, cost, 0, CostObjects.NONE).map(GameText::renderPublic))
                    .contains("Must reveal white card");
            assertThat(handler(cost).check(context, cost, 0, CostObjects.handCards(List.of(shock)))
                    .map(GameText::renderPublic)).contains("Revealed card must be white card");

            PaidCost paid = pay(cost, context, 0, CostObjects.handCards(List.of(angel)));

            assertThat(paid.xValue()).isEqualTo(5);
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(angel, shock);
            assertThat(log()).anyMatch(line -> line.contains(
                    "reveals Serra Angel from their hand to turn Grizzly Bears face up."));
        }

        @Test
        @DisplayName("The spell being cast can't be the card revealed, and an optional reveal needs none")
        void spellCannotRevealItself() {
            Card growth = new GiantGrowth();
            harness.setHand(player1, List.of(growth));
            CostContext context = CostContext.spellCast(gd, player1, growth);
            RevealCardFromHandCost cost = new RevealCardFromHandCost(new CardColorPredicate(CardColor.GREEN), "green");
            RevealCardFromHandCost optional = RevealCardFromHandCost.optional(cost.predicate(), cost.label());

            assertThat(handler(cost).canPay(context, cost, 0)).isFalse();
            assertThat(handler(cost).check(context, cost, 0, CostObjects.NONE).map(GameText::renderPublic))
                    .contains("Must reveal green card to cast Giant Growth");
            assertThat(handler(optional).canPay(context, optional, 0)).isTrue();
            assertThat(handler(optional).check(context, optional, 0, CostObjects.NONE)).isEmpty();
        }

        @Test
        @DisplayName("Reveals two cards that share a color and refuses two that don't")
        void revealsTwoCardsSharingAColor() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Card elves = new LlanowarElves();
            Card growth = new GiantGrowth();
            Card shock = new Shock();
            harness.setHand(player1, List.of(elves, shock, growth));
            RevealTwoCardsSharingColorCost cost = new RevealTwoCardsSharingColorCost();

            assertThat(handler(cost).check(activation(bears), cost, 0,
                    CostObjects.handCards(List.of(elves, shock))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("share a color"));

            pay(cost, activation(bears), 0, CostObjects.handCards(List.of(elves, growth)));

            assertThat(log()).anyMatch(line -> line.contains("reveals Llanowar Elves and Giant Growth as a cost."));
        }
    }

    @Nested
    @DisplayName("Exile artifacts with total mana value")
    class ExileArtifacts {

        @Test
        @DisplayName("Exiles the chosen artifacts together and gives their total mana value as X")
        void exilesArtifactsAndGivesTheirTotalManaValue() {
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent solRing = harness.addToBattlefieldAndReturn(player1, new SolRing());
            Permanent juggernaut = harness.addToBattlefieldAndReturn(player1, new Juggernaut());
            ExileArtifactsWithTotalManaValueCost cost = new ExileArtifactsWithTotalManaValueCost();

            PaidCost paid = pay(cost, activation(bears), 0,
                    CostObjects.permanents(List.of(solRing.getId(), juggernaut.getId())));

            assertThat(paid.xValue()).isEqualTo(5);
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bears);
            assertThat(gd.findExiledCard(solRing.getCard().getId())).isNotNull();
            assertThat(gd.findExiledCard(juggernaut.getCard().getId())).isNotNull();
        }

        @Test
        @DisplayName("Refuses a creature that isn't an artifact")
        void refusesANonArtifact() {
            Permanent ornithopter = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            ExileArtifactsWithTotalManaValueCost cost = new ExileArtifactsWithTotalManaValueCost();

            assertThat(handler(cost).check(activation(ornithopter), cost, 0,
                    CostObjects.permanents(List.of(bears.getId()))).map(GameText::renderPublic))
                    .hasValueSatisfying(reason -> assertThat(reason).contains("no longer another artifact you control"));
        }
    }

    @Nested
    @DisplayName("Craft materials")
    class Craft {

        @Test
        @DisplayName("Exiles another artifact and an artifact card from the graveyard as craft materials")
        void exilesMaterialsFromBattlefieldAndGraveyard() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new SolRing());
            Permanent ornithopter = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
            Card juggernaut = new Juggernaut();
            harness.setGraveyard(player1, List.of(juggernaut));
            CraftMaterialCost cost = new CraftMaterialCost(2, CardType.ARTIFACT,
                    false, false);
            CraftMaterialCostHandler craft = (CraftMaterialCostHandler) handler(cost);

            assertThat(craft.candidateCards(activation(source), cost)).extracting(Card::getName)
                    .containsExactly("Ornithopter", "Juggernaut");

            PaidCost paid = pay(cost, activation(source), 0,
                    craft.materialsNamed(activation(source), List.of(ornithopter.getCard().getId(), juggernaut.getId())));

            assertThat(paid.cards()).extracting(Card::getName).containsExactlyInAnyOrder("Ornithopter", "Juggernaut");
            assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
            assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(source);
        }

        @Test
        @DisplayName("Can't be paid without enough materials")
        void cantBePaidWithoutEnoughMaterials() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, new SolRing());
            harness.setGraveyard(player1, List.of());
            CraftMaterialCost cost = new CraftMaterialCost(2, CardType.ARTIFACT,
                    false, false);

            assertThat(handler(cost).canPay(activation(source), cost, 0)).isFalse();
            assertThat(((CraftMaterialCostHandler) handler(cost)).cannotPayMessage(cost))
                    .isEqualTo("Must have at least 2 artifacts to exile as craft materials");
        }
    }
}
