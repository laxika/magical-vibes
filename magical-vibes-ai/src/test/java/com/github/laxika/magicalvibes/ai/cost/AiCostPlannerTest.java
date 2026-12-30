package com.github.laxika.magicalvibes.ai.cost;

import com.github.laxika.magicalvibes.cards.d.DargoTheShipwrecker;
import com.github.laxika.magicalvibes.cards.g.GlitteringStockpile;
import com.github.laxika.magicalvibes.cards.d.DeadlyDispute;
import com.github.laxika.magicalvibes.cards.m.MirroredLotus;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LivingLands;
import com.github.laxika.magicalvibes.cards.b.BenevolentRiverSpirit;
import com.github.laxika.magicalvibes.cards.p.PhyrexianAltar;
import com.github.laxika.magicalvibes.cards.s.ShrapnelBlast;
import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.c.CallerOfTheHunt;
import com.github.laxika.magicalvibes.cards.c.ChampionOfThePath;
import com.github.laxika.magicalvibes.cards.c.CloseEncounter;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.ai.AiManaManager;
import com.github.laxika.magicalvibes.ai.BoardEvaluator;
import com.github.laxika.magicalvibes.ai.SpellEvaluator;
import com.github.laxika.magicalvibes.cards.b.BeastMode;
import com.github.laxika.magicalvibes.cards.b.BurnAtTheStake;
import com.github.laxika.magicalvibes.cards.c.CatharticReunion;
import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.e.ExtractAConfession;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InfernalHarvest;
import com.github.laxika.magicalvibes.cards.j.JoinTheMaestros;
import com.github.laxika.magicalvibes.cards.m.MarchOfSwirlingMist;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.ShivanDragon;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TasigurTheGoldenFang;
import com.github.laxika.magicalvibes.cards.t.TreasureCruise;
import com.github.laxika.magicalvibes.cards.v.Vivisection;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.service.spell.CostCandidates;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
class AiCostPlannerTest {

    /** A key none of the spells under test has, so the planner judges the cost by its candidates alone. */
    private static final CostKey UNKNOWN_KEY = CostKey.of(CostKey.Group.ADDITIONAL, 9);

    private GameTestHarness harness;
    private GameData gd;
    private Player player1;
    private AiCostPlanner planner;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        harness.skipMulligan();
        gd = harness.getGameData();
        player1 = harness.getPlayer1();
        planner = plannerValuing(Map.of());
    }

    @Test
    @DisplayName("A sacrifice spares an artifact that sacrifices itself for mana the spell needs")
    void sacrificeSparesNeededMana() {
        harness.addToBattlefield(player1, new LotusPetal());
        Permanent spared = harness.addToBattlefieldAndReturn(player1, new LotusPetal());
        Permanent stone = harness.addToBattlefieldAndReturn(player1, new MindStone());
        Card blast = castFromHand(new ShrapnelBlast());

        assertThat(choose(blast)).hasSize(1).doesNotContain(stone.getId());

        gd.playerBattlefields.get(player1.getId()).remove(spared);
        assertThat(choose(blast)).containsExactly(stone.getId());
    }

    @Test
    @DisplayName("A sacrifice spares an artifact that exiles itself for mana the spell needs")
    void sacrificeSparesManaOfAnArtifactThatExilesItself() {
        Permanent lotus = harness.addToBattlefieldAndReturn(player1, new MirroredLotus());
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        Card dispute = castFromHand(new DeadlyDispute());

        assertThat(choose(dispute)).containsExactly(angel.getId());

        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());
        assertThat(choose(dispute)).containsExactly(lotus.getId());
    }

    @Test
    @DisplayName("A cost reduction sacrifices the artifact that can be tapped for mana first")
    void reductionSacrificesAnArtifactTappedForManaFirst() {
        addMountains(4);
        Permanent stockpile = harness.addToBattlefieldAndReturn(player1, new GlitteringStockpile());

        assertThat(choose(castFromHand(new DargoTheShipwrecker()))).containsExactly(stockpile.getId());
    }

    @Test
    @DisplayName("A cost reduction spares an artifact whose own sacrifice makes mana the rest of the cost needs")
    void reductionSparesNeededMana() {
        addMountains(4);
        Permanent petal = harness.addToBattlefieldAndReturn(player1, new LotusPetal());
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        Card dargo = castFromHand(new DargoTheShipwrecker());

        assertThat(choose(dargo)).containsExactly(angel.getId());

        addMountains(1);
        assertThat(choose(dargo)).containsExactly(petal.getId());

        addMountains(2);
        assertThat(choose(dargo)).isEmpty();
    }

    private void addMountains(int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, new Mountain());
        }
    }

    @Test
    @DisplayName("A single sacrifice takes the least valuable creature")
    void singleSacrificeTakesTheLeastValuableCreature() {
        harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card vivisection = castFromHand(new Vivisection());

        assertThat(choose(vivisection)).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("A cost tapping any number of creatures taps every untapped one")
    void tapAnyNumberTapsEveryCreature() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        Card burn = castFromHand(new BurnAtTheStake());

        assertThat(choose(burn)).containsExactlyInAnyOrder(first.getId(), second.getId());
    }

    @Test
    @DisplayName("A cost returning any number of Swamps returns every one")
    void returnAnyNumberReturnsEverySwamp() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Swamp());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Swamp());
        Card harvest = castFromHand(new InfernalHarvest());

        assertThat(choose(harvest)).containsExactlyInAnyOrder(first.getId(), second.getId());
    }

    @Test
    @DisplayName("Teamwork taps the least valuable creature reaching its power")
    void teamworkTapsTheCheapestCreatureReachingItsPower() {
        harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        Permanent vanguard = harness.addToBattlefieldAndReturn(player1, new EliteVanguard());
        Card beastMode = castFromHand(new BeastMode());

        assertThat(choose(beastMode)).containsExactly(vanguard.getId());
    }

    @Test
    @DisplayName("A teamwork-like cost whose power the creatures can't reach is declined")
    void unreachablePowerIsDeclined() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        CostCandidates part = new CostCandidates(UNKNOWN_KEY, CostAction.TAP, List.of(bears.getId()), List.of(),
                null, List.of(), List.of(), 0, Integer.MAX_VALUE, 5, null, "");

        assertThat(planner.choose(gd, player1.getId(), new GrizzlyBears(), part)).isEmpty();
    }

    @Test
    @DisplayName("A cost by card types takes few cards, the ones with the most types")
    void cardTypesTakeTheCardsWithTheMostTypes() {
        Card thopter = new Ornithopter();
        Card land = new Swamp();
        CostCandidates part = new CostCandidates(UNKNOWN_KEY, CostAction.EXILE_FROM_GRAVEYARD, List.of(),
                List.of(new GrizzlyBears(), new SerraAngel(), land, thopter), Zone.GRAVEYARD, List.of(), List.of(), 1,
                Integer.MAX_VALUE, 0, null, 3, "");

        assertThat(planner.choose(gd, player1.getId(), new GrizzlyBears(), part))
                .containsExactlyInAnyOrder(thopter.getId(), land.getId());
    }

    @Test
    @DisplayName("An optional sacrifice with nothing scaling with it is declined")
    void optionalSacrificeIsDeclined() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        CostCandidates part = CostCandidates.ofPermanents(UNKNOWN_KEY, CostAction.SACRIFICE, List.of(bears.getId()),
                0, 1, "");

        assertThat(planner.choose(gd, player1.getId(), new GrizzlyBears(), part)).isEmpty();
    }

    @Test
    @DisplayName("A cost needing more objects than are offered can't be paid")
    void tooFewCandidatesCantPay() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        CostCandidates part = CostCandidates.ofPermanents(UNKNOWN_KEY, CostAction.SACRIFICE, List.of(bears.getId()),
                2, 2, "");

        assertThat(planner.choose(gd, player1.getId(), new GrizzlyBears(), part)).isNull();
    }

    @Test
    @DisplayName("Evidence exiles the cheapest graveyard cards reaching its total mana value")
    void evidenceExilesTheCheapestCardsReachingItsTotal() {
        GrizzlyBears firstBears = new GrizzlyBears();
        GrizzlyBears secondBears = new GrizzlyBears();
        GrizzlyBears thirdBears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(new ShivanDragon(), firstBears, secondBears, thirdBears,
                new EliteVanguard()));
        Card confession = castFromHand(new ExtractAConfession());

        assertThat(choose(confession))
                .containsExactlyInAnyOrder(firstBears.getId(), secondBears.getId(), thirdBears.getId());
    }

    @Test
    @DisplayName("A discard cost discards the hand cards its valuation rates lowest")
    void discardCostDiscardsTheLowestValuedCards() {
        GrizzlyBears bears = new GrizzlyBears();
        SerraAngel angel = new SerraAngel();
        EliteVanguard vanguard = new EliteVanguard();
        Card reunion = new CatharticReunion();
        harness.setHand(player1, List.of(reunion, bears, angel, vanguard));
        planner = plannerValuing(Map.of(bears.getId(), 5.0, angel.getId(), 1.0, vanguard.getId(), 2.0));

        assertThat(choose(reunion)).containsExactly(angel.getId(), vanguard.getId());
    }

    @Test
    @DisplayName("A March exiles no hand card when the mana needs no reduction")
    void marchExilesNothingWhenNotNeeded() {
        harness.addMana(player1, ManaColor.BLUE, 3);
        Card march = castFromHand(new MarchOfSwirlingMist());
        harness.setHand(player1, List.of(march, new SerraAngel()));

        assertThat(choose(march)).isEmpty();
    }

    @Test
    @DisplayName("A hand exile the mana needs takes the lowest-valued hand cards, as few as it must")
    void handExileTakesTheFewestLowestValuedCards() {
        SerraAngel angel = new SerraAngel();
        GrizzlyBears bears = new GrizzlyBears();
        CostCandidates part = CostCandidates.ofCards(UNKNOWN_KEY, CostAction.EXILE_FROM_HAND, Zone.HAND,
                List.of(angel, bears), 1, Integer.MAX_VALUE, "");
        planner = plannerValuing(Map.of(angel.getId(), 4.0, bears.getId(), 1.0));

        assertThat(planner.choose(gd, player1.getId(), new MarchOfSwirlingMist(), part))
                .containsExactly(bears.getId());
    }

    @Test
    @DisplayName("Delve exiles only the cards the mana needs, the lowest mana value first")
    void delveExilesTheFewestCheapestCards() {
        GrizzlyBears firstBears = new GrizzlyBears();
        GrizzlyBears secondBears = new GrizzlyBears();
        EliteVanguard vanguard = new EliteVanguard();
        harness.setGraveyard(player1, List.of(new ShivanDragon(), firstBears, secondBears, new GrizzlyBears(),
                vanguard));
        harness.addMana(player1, ManaColor.BLUE, 5);
        Card cruise = castFromHand(new TreasureCruise());

        assertThat(choose(cruise)).containsExactly(vanguard.getId(), firstBears.getId(), secondBears.getId());
    }

    @Test
    @DisplayName("Delve exiles a card more than the engine asks when only a sacrificed creature's mana would pay for it")
    void delveDoesNotCountManaTheAiCannotMake() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new Swamp());
        }
        harness.addToBattlefield(player1, new PhyrexianAltar());
        harness.addToBattlefield(player1, new Ornithopter());
        GrizzlyBears firstBears = new GrizzlyBears();
        GrizzlyBears secondBears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(new ShivanDragon(), firstBears, secondBears));
        Card tasigur = castFromHand(new TasigurTheGoldenFang());

        assertThat(candidates(tasigur).getFirst().minimum()).isEqualTo(1);
        assertThat(choose(tasigur)).containsExactly(firstBears.getId(), secondBears.getId());
    }

    @Test
    @DisplayName("Delve exiles a card for mana only a sacrificed creature would pay, though the engine asks none")
    void delveExilesThoughTheEngineAsksForNone() {
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new Swamp());
        }
        harness.addToBattlefield(player1, new PhyrexianAltar());
        harness.addToBattlefield(player1, new Ornithopter());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(new ShivanDragon(), bears));
        Card tasigur = castFromHand(new TasigurTheGoldenFang());

        assertThat(candidates(tasigur).getFirst().minimum()).isZero();
        assertThat(choose(tasigur)).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("A hand exile that reduces the cost doesn't count mana only a sacrificed creature would make")
    void handExileDoesNotCountManaTheAiCannotMake() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Swamp());
        }
        harness.addToBattlefield(player1, new PhyrexianAltar());
        harness.addToBattlefield(player1, new Ornithopter());
        Card march = new Card();
        march.setName("March Creature");
        march.setType(CardType.CREATURE);
        march.setManaCost("{3}{B}");
        march.addCastingCost(ExileCardFromHandCost.anyNumber(new CardTypePredicate(CardType.CREATURE), 2));
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(march, bears));

        assertThat(candidates(march).getFirst().minimum()).isZero();
        assertThat(choose(march)).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("A forage exiles the three cheapest graveyard cards when it can")
    void forageExilesTheThreeCheapestCards() {
        Permanent food = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        ShivanDragon dragon = new ShivanDragon();
        GrizzlyBears bears = new GrizzlyBears();
        EliteVanguard vanguard = new EliteVanguard();
        SerraAngel angel = new SerraAngel();
        CostCandidates part = new CostCandidates(UNKNOWN_KEY, CostAction.FORAGE, List.of(food.getId()),
                List.of(dragon, bears, vanguard, angel), Zone.GRAVEYARD, List.of(), List.of(), 1, 3, 0, null, "");

        assertThat(planner.choose(gd, player1.getId(), new GrizzlyBears(), part))
                .containsExactly(vanguard.getId(), bears.getId(), angel.getId());
    }

    @Test
    @DisplayName("A forage with fewer than three graveyard cards sacrifices a Food")
    void forageWithoutThreeCardsSacrificesAFood() {
        Permanent food = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        CostCandidates part = new CostCandidates(UNKNOWN_KEY, CostAction.FORAGE, List.of(food.getId()),
                List.of(new GrizzlyBears()), Zone.GRAVEYARD, List.of(), List.of(), 1, 3, 0, null, "");

        assertThat(planner.choose(gd, player1.getId(), new GrizzlyBears(), part)).containsExactly(food.getId());
    }

    @Test
    @DisplayName("A plain behold reveals a hand card before naming a permanent")
    void beholdRevealsAHandCardFirst() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        SerraAngel angel = new SerraAngel();
        CostCandidates part = new CostCandidates(UNKNOWN_KEY, CostAction.BEHOLD, List.of(bears.getId()),
                List.of(angel), Zone.HAND, List.of(), List.of(), 1, 1, 0, null, "");

        assertThat(planner.choose(gd, player1.getId(), new GrizzlyBears(), part)).containsExactly(angel.getId());
    }

    @Test
    @DisplayName("A behold that exiles takes a hand card before a permanent that stays on the battlefield")
    void beholdAndExileTakesAHandCardFirst() {
        harness.addToBattlefieldAndReturn(player1, new AirElemental());
        ChampionOfThePath champion = new ChampionOfThePath();
        AirElemental inHand = new AirElemental();
        harness.setHand(player1, List.of(champion, inHand));
        CostCandidates offered = harness.getCastingCostService().costCandidates(gd, player1.getId(),
                champion.getId(), new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false), 0).getFirst();
        CostCandidates part = new CostCandidates(offered.key(), offered.action(), offered.permanents(),
                List.of(inHand), offered.cardZone(), List.of(), List.of(), 1, 1, 0, null, "");

        assertThat(planner.choose(gd, player1.getId(), champion, part)).containsExactly(inHand.getId());
    }

    @Test
    @DisplayName("A cost whose spell reads the chosen creature's power takes the greatest power")
    void chosenPowerCostTakesTheGreatestPower() {
        harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elemental = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Card closeEncounter = castFromHand(new CloseEncounter());

        assertThat(choose(closeEncounter)).containsExactly(elemental.getId());
    }

    @Test
    @DisplayName("A creature type choice names the type most of its caster's creatures have, not the board's most common")
    void creatureTypeChoiceNamesTheMostCommonOwnType() {
        harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        harness.addToBattlefieldAndReturn(harness.getPlayer2(), new EliteVanguard());
        harness.addToBattlefieldAndReturn(harness.getPlayer2(), new EliteVanguard());
        Card caller = castFromHand(new CallerOfTheHunt());
        List<CostCandidates> parts = harness.getCastingCostService().costCandidates(gd, player1.getId(),
                caller.getId(), new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false), 0);

        assertThat(parts.getFirst().creatureTypes().getFirst()).isEqualTo(CardSubtype.HUMAN);
        assertThat(planner.chooseCreatureType(gd, player1.getId(), parts.getFirst().creatureTypes()))
                .isEqualTo(CardSubtype.ELF);
    }

    @Test
    @DisplayName("Casualty sacrifices a creature worth less than the copy of its spell")
    void casualtyIsPaidWithACreatureWorthLessThanTheSpell() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card maestros = castFromHand(new JoinTheMaestros());

        assertThat(choose(maestros)).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("Casualty is declined when every creature it could sacrifice is worth more than the copy")
    void casualtyIsDeclinedWhenEveryCreatureIsWorthMore() {
        harness.addToBattlefieldAndReturn(player1, new ShivanDragon());
        Card maestros = castFromHand(new JoinTheMaestros());

        assertThat(choose(maestros)).isEmpty();
    }

    @Test
    @DisplayName("Answers nothing when no cast is stopped")
    void answersNothingWithoutAStoppedCast() {
        assertThat(planner.answer(gd, player1.getId(), null, null)).isNull();
    }

    /** {@code card} put into player 1's hand, as the card their cast casts. */
    private Card castFromHand(Card card) {
        harness.setHand(player1, List.of(card));
        return card;
    }

    /** The objects the planner names for the first cost of player 1's cast of {@code spell}, in their hand. */
    private List<UUID> choose(Card spell) {
        return planner.choose(gd, player1.getId(), spell, candidates(spell).getFirst());
    }

    /** What the costs of player 1's cast of {@code spell}, in their hand, may take. */
    private List<CostCandidates> candidates(Card spell) {
        List<CostCandidates> parts = harness.getCastingCostService().costCandidates(gd, player1.getId(),
                spell.getId(), new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false), 0);
        assertThat(parts).isNotEmpty();
        return parts;
    }

    /**
     * A planner judging costs by the default valuation, hand cards valued from {@code handValues} where they are named
     * there.
     */
    private AiCostPlanner plannerValuing(Map<UUID, Double> handValues) {
        CostValuation defaults = CostValuation.byValue(new SpellEvaluator(harness.getGameQueryService(),
                new BoardEvaluator(harness.getGameQueryService()), harness.getValidTargetService()));
        CostValuation valuation = new CostValuation() {
            @Override
            public double handCardValue(GameData gameData, UUID playerId, Card card) {
                Double value = handValues.get(card.getId());
                return value != null ? value : defaults.handCardValue(gameData, playerId, card);
            }

            @Override
            public boolean worthPaying(GameData gameData, UUID playerId, Card spell, CostCandidates part,
                                       Object cost) {
                return defaults.worthPaying(gameData, playerId, spell, part, cost);
            }
        };
        return new AiCostPlanner(harness.getGameQueryService(), harness.getCastingCostService(),
                new AiManaManager(harness.getGameQueryService(),
                        harness.getGameActionAvailabilityService().potentialManaService(),
                        harness.getGameActionAvailabilityService().manaSpendRules()), valuation);
    }

    @Test
    @DisplayName("Waterbend taps creatures that make no mana before an animated Forest whose mana the spell needs")
    void waterbendSparesNeededMana() {
        harness.addToBattlefield(player1, new LivingLands());
        for (Card land : List.of(new Island(), new Island(), new Mountain(), new Forest())) {
            harness.addToBattlefieldAndReturn(player1, land).setSummoningSick(false);
        }
        List<UUID> bears = List.of(harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId(),
                harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId(),
                harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId());
        Card spirit = castFromHand(new BenevolentRiverSpirit());

        assertThat(choose(spirit)).containsExactlyInAnyOrderElementsOf(bears);
    }
}
