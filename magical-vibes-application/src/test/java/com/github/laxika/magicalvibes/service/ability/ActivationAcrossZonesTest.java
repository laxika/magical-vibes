package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.cards.a.AnointedPeacekeeper;
import com.github.laxika.magicalvibes.cards.c.CityOfSolitude;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.p.PithingNeedle;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.cards.g.Gloom;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HauntedDead;
import com.github.laxika.magicalvibes.cards.s.SalvationColossus;
import com.github.laxika.magicalvibes.cards.s.SuppressionField;
import com.github.laxika.magicalvibes.cards.z.ZirdaTheDawnwaker;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.DiscardRandomCardCost;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.effect.ReduceActivationCostEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Activating an ability follows the same steps whatever zone its source is in (CR 602.2, 602.2b): every cost is
 * checked before any is paid, and every cost increase applies to it. A restriction on an ability's use ("Activate
 * only once each turn", "Activate only once") counts the activations of the object whose ability it is, in whatever
 * zone that object is (CR 602.5b), and a card that moves to another zone is a new object that may activate it again
 * (CR 400.7).
 */
class ActivationAcrossZonesTest extends BaseCardTest {

    /** A creature card with "{1}, Pay {E}{E}: You gain 1 life." that works only from its owner's graveyard. */
    private static Card graveyardEnergyCard() {
        Card card = new Card();
        card.setName("Test Energy Revenant");
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(CardColor.BLACK);
        card.setPower(1);
        card.setToughness(1);
        card.addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(false, "{1}",
                List.of(new PayEnergyCost(2), new GainLifeEffect(1)),
                "{1}, Pay {E}{E}: You gain 1 life."));
        return card;
    }

    /**
     * A card with "{0}: You gain 1 life." and "{0}: You gain 2 life. {@code limit}" that both work only from
     * {@code zones}; {@code limit} applies one of {@link ActivatedAbility}'s use restrictions.
     */
    private static Card limitedCard(AbilityZones zones, java.util.function.UnaryOperator<ActivatedAbility> limit,
                                    String limitText) {
        Card card = new Card();
        card.setName("Test Limited Relic");
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(CardColor.BLACK);
        card.setPower(1);
        card.setToughness(1);
        card.addActivatedAbility(zones, new ActivatedAbility(false, null,
                List.of(new GainLifeEffect(1)), "{0}: You gain 1 life."));
        card.addActivatedAbility(zones, limit.apply(new ActivatedAbility(false, null,
                List.of(new GainLifeEffect(2)), "{0}: You gain 2 life. " + limitText)));
        return card;
    }

    private static Card onceEachTurnCard(AbilityZones zones) {
        return limitedCard(zones, ability -> ability.withMaxActivationsPerTurn(1),
                "Activate only once each turn.");
    }

    /** A black creature card with only the graveyard ability {@code ability}. */
    private static Card graveyardAbilityCard(String name, ActivatedAbility ability) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{1}");
        card.setColor(CardColor.BLACK);
        card.setPower(2);
        card.setToughness(2);
        card.addActivatedAbility(AbilityZones.GRAVEYARD, ability);
        return card;
    }

    /** A sorcery card with no abilities. */
    private static Card sorceryCard(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.SORCERY);
        card.setManaCost("{1}");
        return card;
    }

    /**
     * A white enchantment card with "{@code manaCost}: You gain 1 life." that works only from {@code zones}; Gloom
     * taxes the abilities of white enchantments, which are permanents (CR 109.2), not this card's.
     */
    private static Card whiteEnchantmentCard(AbilityZones zones, String manaCost) {
        Card card = new Card();
        card.setName("Test Pale Charm");
        card.setType(CardType.ENCHANTMENT);
        card.setManaCost("{W}");
        card.setColor(CardColor.WHITE);
        ActivatedAbility ability = new ActivatedAbility(false, manaCost, List.of(new GainLifeEffect(1)),
                manaCost + ": You gain 1 life.");
        card.addActivatedAbility(zones, zones.equals(AbilityZones.HAND) ? ability.withSourceStaysInHand() : ability);
        return card;
    }

    private int manaLeft() {
        return gd.playerManaPools.get(player1.getId()).getTotal();
    }

    private int life() {
        return gd.playerLifeTotals.get(player1.getId());
    }

    @Nested
    @DisplayName("Graveyard")
    class Graveyard {

        @Test
        @DisplayName("An ability activated only during an opponent's turn is refused during your turn")
        void opponentsTurnOnlyAbilityRefusedOnYourTurn() {
            harness.setGraveyard(player1, List.of(graveyardAbilityCard("Test Night Haunt",
                    new ActivatedAbility(false, null, List.of(new GainLifeEffect(2)),
                            "{0}: You gain 2 life. Activate only during an opponent's turn.",
                            ActivationTimingRestriction.ONLY_DURING_OPPONENTS_TURN))));
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("opponent's turn");
            assertThat(gd.stack).isEmpty();
            assertThat(life()).isEqualTo(20);
        }

        @Test
        @DisplayName("An ability activated only once each turn is refused the second time that turn")
        void onceEachTurnRefusedSecondTime() {
            harness.setGraveyard(player1, List.of(onceEachTurnCard(AbilityZones.GRAVEYARD)));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, 1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(22);
        }

        @Test
        @DisplayName("An ability activated only once each turn may be activated again the next turn")
        void onceEachTurnAllowedNextTurn() {
            harness.setGraveyard(player1, List.of(onceEachTurnCard(AbilityZones.GRAVEYARD)));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            harness.beginTurnOf(player2);
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            assertThat(life()).isEqualTo(24);
        }

        @Test
        @DisplayName("Activating another ability of the card doesn't reset the once-each-turn count")
        void countSurvivesUnrelatedActivation() {
            harness.setGraveyard(player1, List.of(onceEachTurnCard(AbilityZones.GRAVEYARD)));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();
            harness.activateGraveyardAbility(player1, 0, 0);
            harness.passBothPriorities();

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, 1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(23);
        }

        @Test
        @DisplayName("A card that left the graveyard and returned is a new object that may activate it again")
        void cardThatReturnedMayActivateAgain() {
            Card card = onceEachTurnCard(AbilityZones.GRAVEYARD);
            harness.setGraveyard(player1, List.of(card));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            gd.playerGraveyards.get(player1.getId()).remove(card);
            gd.markGraveyardExit(card.getId());
            gd.playerGraveyards.get(player1.getId()).add(card);
            gd.markGraveyardEntry(card);
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            assertThat(life()).isEqualTo(24);
        }

        @Test
        @DisplayName("An ability activated only once is refused on a later turn")
        void onceRefusedOnLaterTurn() {
            harness.setGraveyard(player1, List.of(limitedCard(AbilityZones.GRAVEYARD,
                    ability -> ability.withMaxActivationsPerGame(1), "Activate only once.")));
            harness.activateGraveyardAbility(player1, 0, 1);
            harness.passBothPriorities();

            harness.beginTurnOf(player2);

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, 1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once");
            assertThat(life()).isEqualTo(22);
        }

        @Test
        @DisplayName("A refused graveyard activation keeps the mana it would have spent")
        void refusedActivationKeepsMana() {
            harness.setGraveyard(player1, List.of(graveyardEnergyCard()));
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("energy");

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("An ability's own cost reduction lowers the generic mana it costs from a graveyard")
        void ownCostReductionLowersGenericMana() {
            harness.setGraveyard(player1, List.of(graveyardAbilityCard("Test Thrifty Revenant",
                    new ActivatedAbility(false, "{3}{B}",
                            List.of(new ReduceActivationCostEffect(new Fixed(2)), new DrawCardEffect()),
                            "This ability costs {2} less to activate. {3}{B}: Draw a card."))));
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            harness.activateGraveyardAbility(player1, 0);

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A one-card exile cost asks among the matching graveyard cards and exiles the one chosen")
        void exileCostAsksAmongMatchingCards() {
            Card source = graveyardAbilityCard("Test Professor", new ActivatedAbility(false, "{1}{B}",
                    List.of(ExileCardsFromGraveyardCost.oneOf(CardType.INSTANT, CardType.SORCERY),
                            new DrawCardEffect()),
                    "{1}{B}, Exile an instant or sorcery card from your graveyard: Draw a card."));
            Card first = sorceryCard("Test Rift");
            Card second = sorceryCard("Test Rot");
            harness.setGraveyard(player1, List.of(source, first, second));
            harness.addMana(player1, ManaColor.BLACK, 2);

            harness.activateGraveyardAbility(player1, 0);

            PendingInteraction.GraveyardExileCostChoice choice = gd.interaction.activeInteraction(
                    PendingInteraction.GraveyardExileCostChoice.class);
            assertThat(choice.validIndices()).containsExactly(1, 2);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);

            harness.handleGraveyardCardChosen(player1, 1);

            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(source, second);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("An ability that targets a spell puts the spell on the stack as its target")
        void spellTargetRecordedOnStackEntry() {
            harness.setGraveyard(player1, List.of(graveyardAbilityCard("Test Echo Revenant",
                    new ActivatedAbility(false, "{U}",
                            List.of(new ExileSelfFromGraveyardCost(), CopySpellOrAbilityEffect.target()),
                            "{U}, Exile this card from your graveyard: Copy target spell."))));
            Card spell = sorceryCard("Test Spell");
            gd.stack.add(new StackEntry(StackEntryType.SORCERY_SPELL, spell, player2.getId(), spell.getName(),
                    List.of()));
            harness.addMana(player1, ManaColor.BLUE, 1);

            harness.activateGraveyardAbility(player1, 0, spell.getId());

            StackEntry abilityEntry = gd.stack.getLast();
            assertThat(abilityEntry.getTargetId()).isEqualTo(spell.getId());
            assertThat(abilityEntry.getTargetZone()).isEqualTo(Zone.STACK);
        }

        @Test
        @DisplayName("Nothing is paid until every card a discard cost takes is chosen")
        void discardCostPaidOnlyOnceEveryCardIsChosen() {
            harness.setGraveyard(player1, List.of(new HauntedDead()));
            Card first = new GrizzlyBears();
            Card second = new GrizzlyBears();
            harness.setHand(player1, List.of(first, second));
            harness.addMana(player1, ManaColor.BLACK, 2);

            harness.activateGraveyardAbility(player1, 0);
            harness.handleCardChosen(player1, 0);

            assertThat(gd.playerHands.get(player1.getId())).containsExactly(first, second);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardCostChoice.class).validIndices())
                    .containsExactly(1);

            harness.handleCardChosen(player1, 1);

            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A scavenge ability keeps its activation restrictions as its counters are fixed")
        void scavengeKeepsItsRestrictions() {
            harness.setGraveyard(player1, List.of(graveyardAbilityCard("Test Scavenger",
                    Card.scavengeAbility("{1}").withActivationCondition(
                            Conditions.anOpponent(Conditions.lostLifeThisTurn()),
                            "Activate only if an opponent lost life this turn."))));
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0, bears.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("opponent lost life");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        }

        @Test
        @DisplayName("Scavenge puts counters equal to the exiled card's power on the target")
        void scavengePutsCountersEqualToPower() {
            harness.setGraveyard(player1, List.of(graveyardAbilityCard("Test Scavenger", Card.scavengeAbility("{1}"))));
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            harness.activateGraveyardAbility(player1, 0, bears.getId());
            harness.passBothPriorities();

            assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        }

        @Test
        @DisplayName("Suppression Field's tax applies to a graveyard ability that has no mana cost")
        void activationTaxAppliesWithoutManaCost() {
            harness.addToBattlefield(player2, new SuppressionField());
            harness.setGraveyard(player1, List.of(new SalvationColossus()));
            gd.playerEnergyCounters.put(player1.getId(), 8);

            assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                    .isInstanceOf(IllegalStateException.class);

            assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(8);
            harness.assertInGraveyard(player1, "Salvation Colossus");
        }

        @Test
        @DisplayName("Paying Suppression Field's tax lets a graveyard ability without a mana cost be activated")
        void activationTaxIsPaidWithoutManaCost() {
            harness.addToBattlefield(player2, new SuppressionField());
            harness.setGraveyard(player1, List.of(new SalvationColossus()));
            gd.playerEnergyCounters.put(player1.getId(), 8);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            harness.activateGraveyardAbility(player1, 0);

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
            assertThat(gd.stack).hasSize(1);
        }
    }

    @Nested
    @DisplayName("Exile")
    class Exile {

        @Test
        @DisplayName("An ability with metalcraft of a card in exile is refused without three artifacts")
        void metalcraftAbilityRefusedWithoutThreeArtifacts() {
            Card card = new Card();
            card.setName("Test Exiled Smith");
            card.setType(CardType.CREATURE);
            card.setManaCost("{1}");
            card.setColor(CardColor.RED);
            card.setPower(1);
            card.setToughness(1);
            card.addActivatedAbility(AbilityZones.EXILE, new ActivatedAbility(false, null,
                    List.of(new GainLifeEffect(2)),
                    "{0}: You gain 2 life. Activate only if you control three or more artifacts.",
                    ActivationTimingRestriction.METALCRAFT));
            gd.addToExile(player1.getId(), card);

            assertThatThrownBy(() -> harness.activateExiledAbility(player1, card.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Metalcraft");
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("An ability of a card in exile activated only once each turn is refused the second time")
        void onceEachTurnRefusedSecondTime() {
            Card card = limitedCard(AbilityZones.EXILE, ability -> ability.withMaxActivationsPerTurn(1),
                    "Activate only once each turn.");
            gd.addToExile(player1.getId(), card);
            harness.ensurePriority(player1);
            gs.activateExiledAbility(gd, player1, card.getId(), 1, null, null);
            harness.passBothPriorities();

            harness.ensurePriority(player1);
            assertThatThrownBy(() -> gs.activateExiledAbility(gd, player1, card.getId(), 1, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(22);
        }

        @Test
        @DisplayName("A tax on abilities of white enchantments doesn't reach a white enchantment card in exile")
        void permanentTypeTaxDoesNotReachExiledCard() {
            harness.addToBattlefield(player2, new Gloom());
            Card card = whiteEnchantmentCard(AbilityZones.EXILE, "{1}");
            gd.addToExile(player1.getId(), card);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            harness.activateExiledAbility(player1, card.getId());

            assertThat(manaLeft()).isZero();
            harness.passBothPriorities();
            assertThat(life()).isEqualTo(21);
        }

        @Test
        @DisplayName("A tax on every activated ability reaches an ability of a card in exile")
        void taxOnEveryAbilityReachesExiledCard() {
            harness.addToBattlefield(player2, new SuppressionField());
            Card card = whiteEnchantmentCard(AbilityZones.EXILE, "{1}");
            gd.addToExile(player1.getId(), card);
            harness.addMana(player1, ManaColor.COLORLESS, 2);

            assertThatThrownBy(() -> harness.activateExiledAbility(player1, card.getId()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Not enough mana");
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.activateExiledAbility(player1, card.getId());

            assertThat(manaLeft()).isZero();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("Only the card's owner may activate an ability of a card in exile")
        void onlyOwnerMayActivate() {
            Card card = whiteEnchantmentCard(AbilityZones.EXILE, "{0}");
            gd.addToExile(player1.getId(), card);

            assertThatThrownBy(() -> harness.activateExiledAbility(player2, card.getId()))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
        }
    }

    @Nested
    @DisplayName("Command zone")
    class CommandZone {

        @Test
        @DisplayName("An ability of a card in the command zone activated only once each turn is refused the second time")
        void onceEachTurnRefusedSecondTime() {
            Card card = onceEachTurnCard(AbilityZones.COMMAND);
            gd.playerCommandZones.put(player1.getId(), new java.util.ArrayList<>(List.of(card)));
            harness.ensurePriority(player1);
            harness.activateCommandZoneAbility(player1, card.getId(), 1);
            harness.passBothPriorities();

            harness.ensurePriority(player1);
            assertThatThrownBy(() -> harness.activateCommandZoneAbility(player1, card.getId(), 1))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(22);
        }

        @Test
        @DisplayName("A command-zone ability isn't among the abilities its card offers on the battlefield")
        void notOfferedOnTheBattlefield() {
            Permanent permanent = harness.addToBattlefieldAndReturn(player1, onceEachTurnCard(AbilityZones.COMMAND));

            assertThat(gs.getEffectiveActivatedAbilities(gd, permanent)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Hand")
    class Hand {

        private Card handCard() {
            Card card = new Card();
            card.setName("Test Revealed Relic");
            card.setType(CardType.CREATURE);
            card.setManaCost("{1}");
            card.setColor(CardColor.WHITE);
            card.setPower(1);
            card.setToughness(1);
            card.addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, null,
                    List.of(new GainLifeEffect(2)), "{0}: You gain 2 life. Activate only once each turn.", 1)
                    .withSourceStaysInHand());
            return card;
        }

        /** A card with the hand ability "Reveal this card: You gain 2 life." restricted by {@code restrict}. */
        private Card restrictedHandCard(java.util.function.UnaryOperator<ActivatedAbility> restrict) {
            Card card = new Card();
            card.setName("Test Hidden Relic");
            card.setType(CardType.SORCERY);
            card.setManaCost("{1}");
            card.addActivatedAbility(AbilityZones.HAND, restrict.apply(new ActivatedAbility(false, null,
                    List.of(new GainLifeEffect(2)), "Reveal this card: You gain 2 life.")
                    .withRevealsSourceFromHand()));
            return card;
        }

        @Test
        @DisplayName("An ability activated only with one or fewer cards in hand is refused with more")
        void handSizeRestrictionRefusesFullerHand() {
            harness.setHand(player1, List.of(restrictedHandCard(ability -> ability.withMaxCardsInHand(1)),
                    sorceryCard("Test Spare Ritual")));

            assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("or fewer cards in your hand");
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("An ability activated only if an opponent lost life this turn is refused before one has")
        void activationConditionRefusedUntilMet() {
            harness.setHand(player1, List.of(restrictedHandCard(ability -> ability.withActivationCondition(
                    Conditions.anOpponent(Conditions.lostLifeThisTurn()),
                            "Activate only if an opponent lost life this turn."))));

            assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("opponent lost life");
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("An ability activated only during your upkeep is refused in your main phase")
        void upkeepOnlyAbilityRefusedInMainPhase() {
            Card card = new Card();
            card.setName("Test Forecaster");
            card.setType(CardType.SORCERY);
            card.setManaCost("{1}");
            card.addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, null,
                    List.of(new GainLifeEffect(2)),
                    "Reveal this card: You gain 2 life. Activate only during your upkeep.",
                    ActivationTimingRestriction.ONLY_DURING_YOUR_UPKEEP).withRevealsSourceFromHand());
            harness.setHand(player1, List.of(card));
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);

            assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("upkeep");
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Its own cost reduction lowers the generic mana of a hand ability that targets graveyard cards")
        void ownCostReductionAppliesToGraveyardTargetingHandAbility() {
            Card card = new Card();
            card.setName("Test Grave Faerie");
            card.setType(CardType.CREATURE);
            card.setManaCost("{1}");
            card.setColor(CardColor.BLACK);
            card.setPower(1);
            card.setToughness(1);
            card.addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{3}{B}",
                    List.of(new ReduceActivationCostEffect(new Fixed(2)), ExileCardsEffect.cards(
                            Subjects.targetGraveyardCards(null, GraveyardSearchScope.ALL_GRAVEYARDS, 2))),
                    "{3}{B}, Discard this card: Exile up to two target cards from graveyards. This ability costs {2}"
                            + " less to activate."));
            Card target = sorceryCard("Test Buried Ritual");
            harness.setHand(player1, List.of(card));
            harness.setGraveyard(player2, List.of(target));
            harness.addMana(player1, ManaColor.BLACK, 1);
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            harness.activateHandAbilityWithGraveyardTargets(player1, 0, List.of(target.getId()));

            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            harness.assertInGraveyard(player1, "Test Grave Faerie");
            harness.passBothPriorities();
            assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        }

        @Test
        @DisplayName("A tax on abilities of white enchantments doesn't reach a white enchantment card in a hand")
        void permanentTypeTaxDoesNotReachHandCard() {
            harness.addToBattlefield(player2, new Gloom());
            harness.setHand(player1, List.of(whiteEnchantmentCard(AbilityZones.HAND, "{1}")));
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            harness.activateHandAbility(player1, 0, null);

            assertThat(manaLeft()).isZero();
            harness.passBothPriorities();
            assertThat(life()).isEqualTo(21);
        }

        @Test
        @DisplayName("A reduction of every ability its player activates reaches a hand ability")
        void reductionOfEveryAbilityReachesHandCard() {
            harness.addToBattlefield(player1, new ZirdaTheDawnwaker());
            harness.setHand(player1, List.of(whiteEnchantmentCard(AbilityZones.HAND, "{3}")));
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            harness.activateHandAbility(player1, 0, null);

            assertThat(manaLeft()).isZero();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A hand ability activated only once each turn is refused the second time that turn")
        void onceEachTurnRefusedSecondTime() {
            harness.setHand(player1, List.of(handCard()));
            harness.activateHandAbility(player1, 0, null);
            harness.passBothPriorities();

            assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(22);
        }

        @Test
        @DisplayName("A card that left the hand and returned is a new object that may activate it again")
        void cardThatReturnedMayActivateAgain() {
            Card card = handCard();
            harness.setHand(player1, List.of(card));
            harness.activateHandAbility(player1, 0, null);
            harness.passBothPriorities();

            gd.playerHands.get(player1.getId()).remove(card);
            gd.addCardToHand(player1.getId(), card);
            harness.activateHandAbility(player1, 0, null);
            harness.passBothPriorities();

            assertThat(life()).isEqualTo(24);
        }
    }

    @Nested
    @DisplayName("Battlefield")
    class Battlefield {

        /** A creature card with "Discard a card: You gain 1 life." */
        private Card discardCreature() {
            Card card = new Card();
            card.setName("Test Discard Bear");
            card.setType(CardType.CREATURE);
            card.setManaCost("{1}");
            card.setPower(2);
            card.setToughness(2);
            card.addActivatedAbility(new ActivatedAbility(false, null,
                    List.of(new DiscardCardTypeCost(null, null), new GainLifeEffect(1)),
                    "Discard a card: You gain 1 life."));
            return card;
        }

        @Test
        @DisplayName("A permanent's discard cost is paid with the hand card the request names, without a prompt")
        void namedDiscardPaidWithoutPrompt() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, discardCreature());
            Card kept = sorceryCard("Test Kept");
            Card discarded = sorceryCard("Test Discarded");
            harness.setHand(player1, List.of(kept, discarded));

            gs.activate(gd, player1, ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                    .pay(CostPayment.handCard(CostKey.ability(0), 1))
                    .build());

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
            assertThat(gd.stack).hasSize(1);
        }

        /**
         * An artifact with "{0}: Exile {@code minTargets} to three target cards from a single graveyard." ("up to
         * three" when {@code minTargets} is 0).
         */
        private Card graveyardExiler(int minTargets) {
            Card card = new Card();
            card.setName("Test Graveyard Exiler");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{1}");
            card.addActivatedAbility(new ActivatedAbility(false, null,
                    List.of(ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                            GraveyardSearchScope.ALL_GRAVEYARDS, 3).fromASingleGraveyard())),
                    "{0}: Exile " + (minTargets == 0 ? "up to" : minTargets + " to")
                            + " three target cards from a single graveyard.",
                    null, minTargets, 3));
            return card;
        }

        @Test
        @DisplayName("An \"up to three target cards in graveyards\" ability may be activated with no target")
        void upToGraveyardTargetsAllowsZero() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, graveyardExiler(0));
            Card kept = sorceryCard("Test Kept");
            harness.setGraveyard(player2, List.of(kept));

            gs.activate(gd, player1, ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                    .targetZone(Zone.GRAVEYARD)
                    .build());

            assertThat(gd.stack).hasSize(1);
            harness.passBothPriorities();
            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(kept);
        }

        @Test
        @DisplayName("A graveyard ability that needs at least one target card is refused with none")
        void graveyardTargetsWithMinimumRefuseZero() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, graveyardExiler(1));
            harness.setGraveyard(player2, List.of(sorceryCard("Test Kept")));

            assertThatThrownBy(() -> gs.activate(gd, player1,
                    ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                            .targetZone(Zone.GRAVEYARD)
                            .build()))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
        }

        /** An artifact with "{1}, Sacrifice a creature: You gain 1 life." */
        private Card sacrificeOutlet() {
            Card card = new Card();
            card.setName("Test Sacrifice Outlet");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{1}");
            card.addActivatedAbility(new ActivatedAbility(false, "{1}",
                    List.of(SacrificePermanentCost.creature(), new GainLifeEffect(1)),
                    "{1}, Sacrifice a creature: You gain 1 life."));
            return card;
        }

        @Test
        @DisplayName("A permanent's sacrifice is chosen before its mana is paid, and paid with the creature chosen")
        void sacrificeChosenBeforeManaIsPaid() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, sacrificeOutlet());
            Permanent kept = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            gs.activate(gd, player1, ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId())).build());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNotNull();
            assertThat(gd.pendingActivation).isNotNull();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);

            harness.handlePermanentChosen(player1, sacrificed.getId());

            assertThat(gd.pendingActivation).isNull();
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(kept).doesNotContain(sacrificed);
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A permanent's sacrifice the request names is paid with that creature, without a prompt")
        void namedSacrificePaidWithoutPrompt() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, sacrificeOutlet());
            Permanent kept = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            gs.activate(gd, player1, ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                    .pay(CostPayment.permanent(CostKey.ability(0), sacrificed.getId()))
                    .build());

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(kept).doesNotContain(sacrificed);
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("One creature can't pay two sacrifice costs, and nothing is paid")
        void oneCreatureRefusedForTwoSacrificeCosts() {
            Card card = new Card();
            card.setName("Test Double Sacrifice Outlet");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{1}");
            card.addActivatedAbility(new ActivatedAbility(false, null,
                    List.of(SacrificePermanentCost.creature(), SacrificePermanentCost.creature(),
                            new GainLifeEffect(1)),
                    "Sacrifice a creature, Sacrifice a creature: You gain 1 life."));
            Permanent source = harness.addToBattlefieldAndReturn(player1, card);
            Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

            assertThatThrownBy(() -> gs.activate(gd, player1,
                    ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                            .pay(CostPayment.permanent(CostKey.ability(0), bears.getId()))
                            .pay(CostPayment.permanent(CostKey.ability(1), bears.getId()))
                            .build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("already pays another of the ability's costs");
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("A random discard is paid after the discard the request names, so it can't take that card")
        void randomDiscardPaidAfterNamedDiscard() {
            Card card = new Card();
            card.setName("Test Double Discard Artifact");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{1}");
            card.addActivatedAbility(new ActivatedAbility(false, null,
                    List.of(new DiscardRandomCardCost(1), new DiscardCardTypeCost(null, null),
                            new GainLifeEffect(1)),
                    "Discard a card at random, Discard a card: You gain 1 life."));
            Permanent source = harness.addToBattlefieldAndReturn(player1, card);
            Card named = sorceryCard("Test Named");
            Card other = sorceryCard("Test Other");
            harness.setHand(player1, List.of(named, other));

            gs.activate(gd, player1, ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                    .pay(CostPayment.handCard(CostKey.ability(1), 0))
                    .build());

            assertThat(gd.playerHands.get(player1.getId())).isEmpty();
            assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(named, other);
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A refused sacrifice choice leaves the creatures and the mana where they were")
        void sacrificeOfUncontrolledCreatureRefused() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, sacrificeOutlet());
            harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
            Permanent opponents = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            assertThatThrownBy(() -> gs.activate(gd, player1,
                    ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                            .pay(CostPayment.permanent(CostKey.ability(0), opponents.getId()))
                            .build()))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponents);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("The kind of counter the request names for a counter cost is removed without a prompt")
        void namedCounterKindRemovedWithoutPrompt() {
            Card card = new Card();
            card.setName("Test Counter Artifact");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            card.addActivatedAbility(new ActivatedAbility(false, null,
                    List.of(new RemoveCounterFromSourceCost(), new GainLifeEffect(1)),
                    "Remove a counter from this artifact: You gain 1 life."));
            Permanent source = harness.addToBattlefieldAndReturn(player1, card);
            source.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            source.setCounterCount(CounterType.CHARGE, 1);

            gs.activate(gd, player1, ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                    .chosenCounterTypes(List.of(CounterType.CHARGE))
                    .build());

            assertThat(gd.interaction.isAwaitingInput()).isFalse();
            assertThat(source.getCounterCount(CounterType.CHARGE)).isZero();
            assertThat(source.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A counter cost asks for the kind of counter, and removes the kind answered")
        void counterKindAskedThenRemoved() {
            Card card = new Card();
            card.setName("Test Counter Artifact");
            card.setType(CardType.ARTIFACT);
            card.setManaCost("{0}");
            card.addActivatedAbility(new ActivatedAbility(false, null,
                    List.of(new RemoveCounterFromSourceCost(), new GainLifeEffect(1)),
                    "Remove a counter from this artifact: You gain 1 life."));
            Permanent source = harness.addToBattlefieldAndReturn(player1, card);
            source.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
            source.setCounterCount(CounterType.CHARGE, 1);

            gs.activate(gd, player1, ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId())).build());

            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice).isNotNull();
            harness.handleListChoice(player1, ChoiceContext.AdjustChosenCounterTypeChoice.counterLabel(CounterType.PLUS_ONE_PLUS_ONE));

            assertThat(source.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
            assertThat(source.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A permanent's activation refuses a payment for a cost its ability doesn't have")
        void paymentForMissingCostRefused() {
            Permanent source = harness.addToBattlefieldAndReturn(player1, discardCreature());
            harness.setHand(player1, List.of(sorceryCard("Test Kept")));

            assertThatThrownBy(() -> gs.activate(gd, player1,
                    ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                            .pay(CostPayment.handCard(CostKey.ability(1), 0))
                            .build()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("has no cost");
            assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("A loyalty ability's discard is chosen before its loyalty cost is paid")
        void loyaltyPaidAfterDiscardChosen() {
            Card walker = new Card();
            walker.setName("Test Discarding Walker");
            walker.setType(CardType.PLANESWALKER);
            walker.setManaCost("{2}");
            walker.setLoyalty(3);
            walker.addActivatedAbility(new ActivatedAbility(1,
                    List.of(new DiscardCardTypeCost(null, null), new GainLifeEffect(1)),
                    "+1, Discard a card: You gain 1 life."));
            Permanent source = harness.addToBattlefieldAndReturn(player1, walker);
            source.setCounterCount(CounterType.LOYALTY, 3);
            harness.setHand(player1, List.of(sorceryCard("Test One"), sorceryCard("Test Two")));

            harness.activateAbility(player1, 0, null, null);

            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardCostChoice.class);
            assertThat(source.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);

            harness.handleCardChosen(player1, 1);

            assertThat(source.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
            assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getName).containsExactly("Test Two");
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A sacrifice's death replacement is asked before anything is paid, and the answer is used")
        void sacrificeDeathReplacementAskedBeforePayment() {
            harness.addToBattlefield(player2, new KalitasTraitorOfGhet());
            Permanent source = harness.addToBattlefieldAndReturn(player1, sacrificeOutlet());
            Permanent zombie = harness.addToBattlefieldAndReturn(player1, new GravebaneZombie());
            harness.addMana(player1, ManaColor.COLORLESS, 1);

            gs.activate(gd, player1, ActivationRequest.from(new ActivationSource.OnBattlefield(source.getId()))
                    .pay(CostPayment.permanent(CostKey.ability(0), zombie.getId()))
                    .build());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                    .containsExactly("Put it into its owner's library", "Kalitas, Traitor of Ghet");
            assertThat(gd.playerBattlefields.get(player1.getId())).contains(zombie);
            assertThat(manaLeft()).isEqualTo(1);
            assertThat(gd.stack).isEmpty();

            harness.handleListChoice(player1, "Put it into its owner's library");

            assertThat(gd.playerDecks.get(player1.getId()).getFirst().getId()).isEqualTo(zombie.getCard().getId());
            assertThat(manaLeft()).isZero();
            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY));
            assertThat(gd.interaction.isAwaitingInput()).isFalse();
        }
    }

    @Nested
    @DisplayName("Emblem")
    class EmblemAbilities {

        /** The name of the card that makes the test emblems; the emblems themselves have none (CR 114.3). */
        private static final String MAKER = "Test Emblem Maker";

        /** {@code player}'s emblem with {@code abilities}, made by a sorcery card named {@link #MAKER}. */
        private void giveEmblem(com.github.laxika.magicalvibes.model.Player player, ActivatedAbility... abilities) {
            gd.emblems.add(new Emblem(player.getId(), List.of(), sorceryCard(MAKER), List.of(abilities), 1L));
        }

        /** "{0}: You gain 1 life." */
        private static ActivatedAbility gainLife() {
            return new ActivatedAbility(false, null, List.of(new GainLifeEffect(1)), "{0}: You gain 1 life.");
        }

        @Test
        @DisplayName("An emblem's mana ability resolves at once, without using the stack")
        void manaAbilityResolvesAtOnce() {
            giveEmblem(player1, new ActivatedAbility(false, null, List.of(new AwardManaEffect(ManaColor.GREEN)),
                    "{0}: Add {G}."));

            harness.activateEmblemAbility(player1, 0, 0, null, null);

            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("An emblem's ability goes on the stack and resolves")
        void abilityUsesTheStack() {
            giveEmblem(player1, gainLife());

            harness.activateEmblemAbility(player1, 0, 0, null, null);

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.getSourceZone()).isEqualTo(Zone.COMMAND));
            harness.passBothPriorities();
            assertThat(life()).isEqualTo(21);
        }

        @Test
        @DisplayName("An emblem's ability activated only once each turn is refused the second time")
        void onceEachTurnRefusedSecondTime() {
            giveEmblem(player1, gainLife().withMaxActivationsPerTurn(1));
            harness.activateEmblemAbility(player1, 0, 0, null, null);
            harness.passBothPriorities();

            assertThatThrownBy(() -> harness.activateEmblemAbility(player1, 0, 0, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("only once each turn");
            assertThat(life()).isEqualTo(21);
        }

        @Test
        @DisplayName("A player locked by Sen Triplets can't activate an emblem's ability")
        void senTripletsStopsEmblemAbility() {
            giveEmblem(player1, gainLife());
            gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Sen Triplets", null, player2.getId(),
                    new SenTripletsUpkeepEffect(), player1.getId(), Duration.UNTIL_END_OF_TURN));

            assertThatThrownBy(() -> harness.activateEmblemAbility(player1, 0, 0, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("can't activate abilities");
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("City of Solitude stops an emblem's ability during another player's turn")
        void cityOfSolitudeStopsEmblemAbility() {
            harness.addToBattlefield(player1, new CityOfSolitude());
            giveEmblem(player2, gainLife());
            harness.forceActivePlayer(player1);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);

            assertThatThrownBy(() -> harness.activateEmblemAbility(player2, 0, 0, null, null))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("own turn");
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Pithing Needle naming the card that made an emblem doesn't stop the emblem's ability")
        void nameLockDoesNotReachEmblem() {
            harness.addToBattlefieldAndReturn(player2, new PithingNeedle()).setChosenName(MAKER);
            giveEmblem(player1, gainLife());

            harness.activateEmblemAbility(player1, 0, 0, null, null);

            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A tax on sources with a chosen name doesn't reach an emblem's ability")
        void chosenNameTaxDoesNotReachEmblem() {
            harness.addToBattlefieldAndReturn(player2, new AnointedPeacekeeper()).setChosenName(MAKER);
            giveEmblem(player1, gainLife());

            harness.activateEmblemAbility(player1, 0, 0, null, null);

            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("A tax on every activated ability reaches an emblem's ability")
        void suppressionFieldTaxesEmblem() {
            harness.addToBattlefield(player2, new SuppressionField());
            giveEmblem(player1, gainLife());

            assertThatThrownBy(() -> harness.activateEmblemAbility(player1, 0, 0, null, null))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();

            harness.addMana(player1, ManaColor.COLORLESS, 2);
            harness.activateEmblemAbility(player1, 0, 0, null, null);

            assertThat(manaLeft()).isZero();
            assertThat(gd.stack).hasSize(1);
        }
    }
}
