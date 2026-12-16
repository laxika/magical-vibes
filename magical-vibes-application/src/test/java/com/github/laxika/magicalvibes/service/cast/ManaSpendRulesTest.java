package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ManaSpendRulesTest {

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private ManaSpendRules rules;
    private GameData gd;
    private UUID playerId;
    private ManaPool pool;
    private Card spell;

    @BeforeEach
    void setUp() {
        rules = new ManaSpendRules(gameQueryService, predicateEvaluationService);
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        pool = new ManaPool();
        gd.playerManaPools.put(playerId, pool);
        spell = new Card();
    }

    private void spellHasTypes(CardType... types) {
        for (CardType type : CardType.values()) {
            boolean has = List.of(types).contains(type);
            lenient().when(gameQueryService.cardHasType(spell, type, gd, playerId)).thenReturn(has);
        }
    }

    private static ManaPayment spent(ManaRider rider, int amount) {
        return new ManaPayment(Map.of(new ManaUnit(ManaColor.RED, null, Set.of(rider),
                ManaProvenance.NONE, ManaExpiry.STEP), amount));
    }

    @Nested
    @DisplayName("Restricted mana a spell accepts")
    class AcceptedRestrictions {

        @Test
        @DisplayName("Accepts each restriction in the pool whose spell predicate the spell matches")
        void acceptsMatchingRestrictions() {
            ManaRestriction legendary = new ManaRestriction.LegendarySpells();
            ManaRestriction elves = new ManaRestriction.SubtypeCreatureSpells(CardSubtype.ELF);
            legendary.applyTo(pool, ManaColor.WHITE, 1);
            elves.applyTo(pool, ManaColor.GREEN, 1);
            when(predicateEvaluationService.matchesCardPredicate(eq(spell),
                    eq(((ManaRestriction.SpellRestriction) legendary).spellPredicate()), any(), eq(gd), eq(playerId)))
                    .thenReturn(true);
            when(predicateEvaluationService.matchesCardPredicate(eq(spell),
                    eq(((ManaRestriction.SpellRestriction) elves).spellPredicate()), any(), eq(gd), eq(playerId)))
                    .thenReturn(false);

            assertThat(rules.acceptedForSpell(gd, playerId, spell)).containsExactly(legendary);
        }

        @Test
        @DisplayName("Accepts nothing when the pool holds no restricted mana")
        void acceptsNothingWithoutRestrictedMana() {
            pool.add(ManaColor.WHITE, 2);

            assertThat(rules.acceptedForSpell(gd, playerId, spell)).isEmpty();
        }
    }

    @Nested
    @DisplayName("Restricted mana a payment accepts")
    class PaymentAcceptance {

        private final ManaPaidFor activatedAbility =
                new ManaPaidFor.Ability(new Card(), null, ManaPaidFor.AbilityKind.ACTIVATED);

        @Test
        @DisplayName("Spell-only mana pays a spell and nothing else")
        void spellOnlyManaPaysOnlySpells() {
            ManaRestriction spells = new ManaRestriction.Spells();

            assertThat(rules.accepts(gd, playerId, spells, new ManaPaidFor.Spell(spell))).isTrue();
            assertThat(rules.accepts(gd, playerId, spells, activatedAbility)).isFalse();
            assertThat(rules.accepts(gd, playerId, spells, new ManaPaidFor.SpecialAction())).isFalse();
            assertThat(rules.accepts(gd, playerId, spells, new ManaPaidFor.ResolutionCost())).isFalse();
        }

        @Test
        @DisplayName("Ability-only mana pays any activated ability but not a spell or special action")
        void abilityOnlyManaPaysAbilities() {
            ManaRestriction abilities = new ManaRestriction.Abilities();

            assertThat(rules.accepts(gd, playerId, abilities, activatedAbility)).isTrue();
            assertThat(rules.accepts(gd, playerId, abilities, new ManaPaidFor.Ability(new Card(), null,
                    ManaPaidFor.AbilityKind.POWER_UP))).isTrue();
            assertThat(rules.accepts(gd, playerId, abilities, new ManaPaidFor.Spell(spell))).isFalse();
            assertThat(rules.accepts(gd, playerId, abilities, new ManaPaidFor.SpecialAction())).isFalse();
        }

        @Test
        @DisplayName("Mana that can't be spent on spells pays abilities, special actions and resolution costs")
        void spellProhibitedManaPaysEverythingButSpells() {
            ManaRestriction notSpells = new ManaRestriction.SpellsProhibited();

            assertThat(rules.accepts(gd, playerId, notSpells, activatedAbility)).isTrue();
            assertThat(rules.accepts(gd, playerId, notSpells, new ManaPaidFor.SpecialAction())).isTrue();
            assertThat(rules.accepts(gd, playerId, notSpells, new ManaPaidFor.ResolutionCost())).isTrue();
            assertThat(rules.accepts(gd, playerId, notSpells, new ManaPaidFor.Spell(spell))).isFalse();
        }

        @Test
        @DisplayName("Power-up mana pays only a power-up ability")
        void powerUpManaPaysOnlyPowerUp() {
            ManaRestriction powerUp = new ManaRestriction.PowerUpAbilities();

            assertThat(rules.accepts(gd, playerId, powerUp, new ManaPaidFor.Ability(new Card(), null,
                    ManaPaidFor.AbilityKind.POWER_UP))).isTrue();
            assertThat(rules.accepts(gd, playerId, powerUp, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Land-ability mana pays only an ability whose source is a land")
        void landAbilityManaPaysOnlyLandAbilities() {
            ManaRestriction landAbilities = new ManaRestriction.LandAbilities();
            Permanent land = new Permanent(new Card());
            Permanent artifact = new Permanent(new Card());
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(land), any())).thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), eq(artifact), any())).thenReturn(false);

            assertThat(rules.accepts(gd, playerId, landAbilities, ManaPaidFor.ability(land, false))).isTrue();
            assertThat(rules.accepts(gd, playerId, landAbilities, ManaPaidFor.ability(artifact, false))).isFalse();
            assertThat(rules.accepts(gd, playerId, landAbilities, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Commander-only mana pays only for casting its player's own commander")
        void commanderManaPaysOnlyOwnCommander() {
            ManaRestriction commander = new ManaRestriction.CommanderSpells();
            gd.playerCommanders.put(playerId, List.of(spell));

            assertThat(rules.accepts(gd, playerId, commander, new ManaPaidFor.Spell(spell))).isTrue();
            assertThat(rules.accepts(gd, playerId, commander, new ManaPaidFor.Spell(new Card()))).isFalse();
            assertThat(rules.accepts(gd, playerId, commander, activatedAbility)).isFalse();
        }

        @Test
        @DisplayName("Opening a payment lets the pool spend exactly the restricted mana that payment accepts")
        void openPaymentSetsAcceptance() {
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.Abilities().applyTo(pool, ManaColor.BLUE, 1);
            Set<ManaRestriction> previous = Set.of(new ManaRestriction.CommanderSpells());
            pool.setPaymentAcceptance(previous);

            assertThat(rules.openPayment(gd, playerId, pool, activatedAbility)).isEqualTo(previous);
            assertThat(pool.getPaymentAcceptance()).containsExactly(new ManaRestriction.Abilities());
        }

        @Test
        @DisplayName("A resolution-cost context accepts only the restricted mana resolution costs may spend")
        void resolutionCostContext() {
            new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);
            new ManaRestriction.SpellsProhibited().applyTo(pool, ManaColor.COLORLESS, 1);

            ManaSpendContext context = rules.contextFor(gd, playerId, new ManaPaidFor.ResolutionCost());

            assertThat(context.purpose()).isEqualTo(ManaSpendContext.Purpose.RESOLUTION_COST);
            assertThat(context.accepts(new ManaRestriction.SpellsProhibited())).isTrue();
            assertThat(context.accepts(new ManaRestriction.Spells())).isFalse();
        }
    }

    @Nested
    @DisplayName("Riders that fire")
    class FiringRiders {

        @Test
        @DisplayName("A haste rider fires for a creature spell and not for a sorcery")
        void hasteFiresForCreatures() {
            pool.add(ManaColor.RED, 1);
            pool.addRider(ManaColor.RED, 1, new ManaRider.Haste(null, true));

            spellHasTypes(CardType.CREATURE);
            assertThat(rules.firingForSpell(gd, playerId, spell)).containsExactly(new ManaRider.Haste(null, true));

            spellHasTypes(CardType.SORCERY);
            assertThat(rules.firingForSpell(gd, playerId, spell)).isEmpty();
        }

        @Test
        @DisplayName("A subtype haste rider fires only for a creature spell with that subtype")
        void subtypeHasteNeedsSubtype() {
            ManaRider dragonHaste = new ManaRider.Haste(CardSubtype.DRAGON, true);
            spellHasTypes(CardType.CREATURE);
            when(gameQueryService.cardHasSubtype(spell, CardSubtype.DRAGON, gd, playerId)).thenReturn(false);

            assertThat(rules.firesForSpell(gd, playerId, spell, dragonHaste)).isFalse();
        }

        @Test
        @DisplayName("A red instant-or-sorcery copy rider fires only for a red instant or sorcery")
        void redCopyRiderNeedsRedInstantOrSorcery() {
            ManaRider redCopy = new ManaRider.Copy(ManaCopyRider.RED_INSTANT_OR_SORCERY_SPELL);
            spellHasTypes(CardType.INSTANT);
            when(gameQueryService.getEffectiveCardColors(gd, spell)).thenReturn(Set.of(CardColor.BLUE));

            assertThat(rules.firesForSpell(gd, playerId, spell, redCopy)).isFalse();

            when(gameQueryService.getEffectiveCardColors(gd, spell)).thenReturn(Set.of(CardColor.RED));
            assertThat(rules.firesForSpell(gd, playerId, spell, redCopy)).isTrue();
        }

        @Test
        @DisplayName("A non-Human counter rider doesn't fire for a Human creature spell")
        void nonHumanCounterSkipsHumans() {
            spellHasTypes(CardType.CREATURE);
            when(gameQueryService.cardHasSubtype(spell, CardSubtype.HUMAN, gd, playerId)).thenReturn(true);

            assertThat(rules.firesForSpell(gd, playerId, spell,
                    new ManaRider.AdditionalCounter(ManaRider.CounterSpells.NON_HUMAN_CREATURE))).isFalse();
        }

        @Test
        @DisplayName("Only a spell-or-ability copy rider fires for an ability, and none for a mana ability")
        void abilityFiresOnlySpellOrAbilityCopies() {
            ManaRider copy = new ManaRider.Copy(ManaCopyRider.SPELL_OR_ABILITY);
            pool.add(ManaColor.BLUE, 2);
            pool.addRider(ManaColor.BLUE, 1, copy);
            pool.addRider(ManaColor.BLUE, 1, new ManaRider.Riot());

            assertThat(ManaSpendRules.firingForAbility(pool, false)).containsExactly(copy);
            assertThat(ManaSpendRules.firingForAbility(pool, true)).isEmpty();
        }

        @Test
        @DisplayName("Spending firing riders first sets them on the pool and returns the previous ones")
        void spendFiringRidersFirstSetsPool() {
            ManaRider riot = new ManaRider.Riot();
            pool.add(ManaColor.GREEN, 1);
            pool.addRider(ManaColor.GREEN, 1, riot);
            spellHasTypes(CardType.CREATURE);

            assertThat(rules.spendFiringRidersFirst(gd, playerId, spell)).isEmpty();
            assertThat(pool.getFiringRiders()).containsExactly(riot);
        }
    }

    @Nested
    @DisplayName("Applying the riders of spent mana")
    class ApplyingRiders {

        @Test
        @DisplayName("Each spent unit of counter mana gives the creature spell one more counter")
        void eachCounterUnitAddsOneCounter() {
            spellHasTypes(CardType.CREATURE);

            rules.applySpellRiders(gd, playerId, spell,
                    spent(new ManaRider.AdditionalCounter(ManaRider.CounterSpells.CREATURE), 2));

            assertThat(gd.spellAdditionalEnterCounters).containsEntry(spell.getId(), 2);
        }

        @Test
        @DisplayName("Haste mana with no duration grants lasting haste; riot mana grants riot")
        void hasteAndRiotMarkTheSpell() {
            spellHasTypes(CardType.CREATURE);

            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.Haste(null, false), 1));
            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.Riot(), 1));

            assertThat(gd.spellsGrantedHasteOnEntry).contains(spell.getId());
            assertThat(gd.spellsGrantedPermanentHasteOnEntry).contains(spell.getId());
            assertThat(gd.spellsGrantedRiotOnEntry).contains(spell.getId());
        }

        @Test
        @DisplayName("Instant-or-sorcery can't-be-countered mana doesn't make a creature spell uncounterable")
        void uncounterableRiderNeedsInstantOrSorcery() {
            spellHasTypes(CardType.CREATURE);

            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.CantBeCountered(true), 1));
            assertThat(gd.spellsMadeUncounterable).doesNotContain(spell.getId());

            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.CantBeCountered(false), 1));
            assertThat(gd.spellsMadeUncounterable).contains(spell.getId());
        }

        @Test
        @DisplayName("Commander counter mana spent on a card that isn't its caster's commander does nothing")
        void commanderCountersNeedOwnCommander() {
            rules.applySpellRiders(gd, playerId, spell, spent(new ManaRider.CommanderCounters(), 3));

            assertThat(gd.spellAdditionalEnterCounters).doesNotContainKey(spell.getId());
        }
    }
}
