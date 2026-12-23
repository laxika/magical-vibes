package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.trigger.PlayerRelation;
import com.github.laxika.magicalvibes.model.trigger.SpellTrigger;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.effect.TextChangedEffects;
import com.github.laxika.magicalvibes.model.effect.SpecializeEffect;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.TextReplacement;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.StateTrigger;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedEffect;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCount;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.OfTargetGroup;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.effect.AllLandsAreCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentBecomesTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantNonAbilityEffectEffect;
import com.github.laxika.magicalvibes.model.effect.NonbasicLandsBecomeTypeEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.SpellFilter;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Word-rewriting rules of the layer-3 text-change transform (CR 612 / 613.1c). Behavior through
 * the engine (Mind Bend on Goblin King / Blood Moon / auras) is pinned by
 * {@code SevenLayerTest.Layer3Text}; this covers the transformer's own contract.
 */
class TextChangeTransformerTest {

    private static final TextReplacement BLACK_TO_BLUE = new TextReplacement("black", "blue");
    private static final TextReplacement MOUNTAIN_TO_ISLAND = new TextReplacement("Mountain", "Island");

    @Test
    @DisplayName("A color word replacement rewrites protection colors and keeps the others")
    void colorReplacementRewritesProtectionColors() {
        ProtectionFromColorsEffect protection =
                new ProtectionFromColorsEffect(Set.of(CardColor.BLACK, CardColor.RED));

        CardEffect result = TextChangeTransformer.transform(protection, List.of(BLACK_TO_BLUE));

        assertThat(result).isInstanceOf(ProtectionFromColorsEffect.class);
        assertThat(((ProtectionFromColorsEffect) result).colors())
                .containsExactlyInAnyOrder(CardColor.BLUE, CardColor.RED);
    }

    @Test
    @DisplayName("A color word replacement rewrites a granted color")
    void colorReplacementRewritesGrantedColor() {
        GrantColorEffect grant = new GrantColorEffect(CardColor.BLACK, Subjects.attachedCreature(), true);

        CardEffect result = TextChangeTransformer.transform(grant, List.of(BLACK_TO_BLUE));

        assertThat(result).isEqualTo(new GrantColorEffect(CardColor.BLUE, Subjects.attachedCreature(), true));
    }

    @Test
    @DisplayName("A color word replacement preserves a grant's permanent filter")
    void colorReplacementPreservesGrantedColorFilter() {
        PermanentHasSubtypePredicate filter = new PermanentHasSubtypePredicate(CardSubtype.GOBLIN);
        GrantColorEffect grant = new GrantColorEffect(
                CardColor.BLACK, Subjects.otherCreatures(), false, filter);

        CardEffect result = TextChangeTransformer.transform(grant, List.of(BLACK_TO_BLUE));

        assertThat(result).isEqualTo(new GrantColorEffect(
                CardColor.BLUE, Subjects.otherCreatures(), false, filter));
    }

    @Test
    @DisplayName("A color word replacement rewrites the card filter of a grant's reach past the battlefield")
    void colorReplacementRewritesGrantReachFilter() {
        GrantColorEffect grant = new GrantColorEffect(CardColor.WHITE, Subjects.permanentsYouControl(), true, null,
                false, Subjects.cardsOutsideTheBattlefield(Subjects.you(), Subjects.you(),
                new CardColorPredicate(CardColor.BLACK)));

        CardEffect result = TextChangeTransformer.transform(grant, List.of(BLACK_TO_BLUE));

        assertThat(result).isEqualTo(new GrantColorEffect(CardColor.WHITE, Subjects.permanentsYouControl(), true, null,
                false, Subjects.cardsOutsideTheBattlefield(Subjects.you(), Subjects.you(),
                new CardColorPredicate(CardColor.BLUE))));
    }

    @Test
    @DisplayName("A land type replacement rewrites a type grant's permanent filter and its library card filter")
    void landTypeReplacementRewritesCardTypeGrantFilters() {
        GrantCardTypeEffect grant = new GrantCardTypeEffect(CardType.ARTIFACT, Subjects.permanentsYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN),
                Subjects.cardsInYourLibrary(new CardSubtypePredicate(CardSubtype.MOUNTAIN)));

        CardEffect result = TextChangeTransformer.transform(grant, List.of(MOUNTAIN_TO_ISLAND));

        assertThat(result).isEqualTo(new GrantCardTypeEffect(CardType.ARTIFACT, Subjects.permanentsYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.ISLAND),
                Subjects.cardsInYourLibrary(new CardSubtypePredicate(CardSubtype.ISLAND))));
    }

    @Test
    @DisplayName("A supertype grant whose filters hold no changed word comes back as the same instance")
    void unchangedSupertypeGrantIsTheSameInstance() {
        GrantSupertypeEffect grant = new GrantSupertypeEffect(CardSupertype.BASIC, Subjects.landsYouControl(), null,
                Subjects.cardsInYourLibrary(new CardTypePredicate(CardType.LAND)));

        assertThat(TextChangeTransformer.transform(grant, List.of(BLACK_TO_BLUE, MOUNTAIN_TO_ISLAND))).isSameAs(grant);
    }

    @Test
    @DisplayName("A land type replacement rewrites a landwalk keyword, keeping boost and filter")
    void landTypeReplacementRewritesLandwalk() {
        PermanentHasAnySubtypePredicate filter = new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.GOBLIN));
        StaticBoostEffect boost = new StaticBoostEffect(1, 1, Set.of(Keyword.MOUNTAINWALK),
                Subjects.otherCreatures(), filter);

        CardEffect result = TextChangeTransformer.transform(boost, List.of(MOUNTAIN_TO_ISLAND));

        StaticBoostEffect rewritten = (StaticBoostEffect) result;
        assertThat(rewritten.grantedKeywords()).containsExactly(Keyword.ISLANDWALK);
        assertThat(rewritten.powerBoost()).isEqualTo(1);
        assertThat(rewritten.filter()).isSameAs(filter);
    }

    @Test
    @DisplayName("A land type replacement rewrites land-type-setting effects")
    void landTypeReplacementRewritesTypeSetters() {
        assertThat(TextChangeTransformer.transform(
                new EnchantedPermanentBecomesTypeEffect(CardSubtype.MOUNTAIN), List.of(MOUNTAIN_TO_ISLAND)))
                .isEqualTo(new EnchantedPermanentBecomesTypeEffect(CardSubtype.ISLAND));
        assertThat(TextChangeTransformer.transform(
                new NonbasicLandsBecomeTypeEffect(CardSubtype.MOUNTAIN), List.of(MOUNTAIN_TO_ISLAND)))
                .isEqualTo(new NonbasicLandsBecomeTypeEffect(CardSubtype.ISLAND));
    }

    @Test
    @DisplayName("A land type replacement rewrites a basic land type predicate inside a filter")
    void landTypeReplacementRewritesFilterPredicate() {
        GrantKeywordEffect grant = new GrantKeywordEffect(Set.of(Keyword.FEAR), Subjects.otherCreatures(),
                new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN), Duration.UNTIL_END_OF_TURN, null);

        CardEffect result = TextChangeTransformer.transform(grant, List.of(MOUNTAIN_TO_ISLAND));

        assertThat(((GrantKeywordEffect) result).filter())
                .isEqualTo(new PermanentHasSubtypePredicate(CardSubtype.ISLAND));
    }

    @Test
    @DisplayName("Replacements compose in application order")
    void replacementsComposeInOrder() {
        StaticBoostEffect boost = new StaticBoostEffect(1, 1, Set.of(Keyword.MOUNTAINWALK),
                Subjects.otherCreatures(), null);

        CardEffect result = TextChangeTransformer.transform(boost, List.of(
                MOUNTAIN_TO_ISLAND, new TextReplacement("Island", "Forest")));

        assertThat(((StaticBoostEffect) result).grantedKeywords()).containsExactly(Keyword.FORESTWALK);
    }

    @Test
    @DisplayName("A replacement that matches nothing returns the same effect instance")
    void nonMatchingReplacementPreservesIdentity() {
        StaticBoostEffect boost = new StaticBoostEffect(1, 1, Set.of(Keyword.MOUNTAINWALK),
                Subjects.otherCreatures(), new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.GOBLIN)));

        assertThat(TextChangeTransformer.transform(boost, List.of(
                new TextReplacement("Swamp", "Forest"), BLACK_TO_BLUE))).isSameAs(boost);
    }

    @Test
    @DisplayName("A color word replacement recurses into a granted effect")
    void colorReplacementRecursesIntoGrantedEffect() {
        GrantEffectEffect grant = new GrantEffectEffect(
                new ProtectionFromColorsEffect(Set.of(CardColor.BLACK)), Subjects.otherCreaturesYouControl());

        CardEffect result = TextChangeTransformer.transform(grant, List.of(BLACK_TO_BLUE));

        assertThat(((GrantEffectEffect) result).effect())
                .isEqualTo(new ProtectionFromColorsEffect(Set.of(CardColor.BLUE)));
    }

    @Test
    @DisplayName("A color word replacement recurses into a non-ability rule and keeps it a non-ability rule")
    void colorReplacementRecursesIntoNonAbilityRule() {
        GrantNonAbilityEffectEffect rule = new GrantNonAbilityEffectEffect(
                new ProtectionFromColorsEffect(Set.of(CardColor.BLACK)), Subjects.creaturesYouControl());

        CardEffect result = TextChangeTransformer.transform(rule, List.of(BLACK_TO_BLUE));

        assertThat(result).isEqualTo(new GrantNonAbilityEffectEffect(
                new ProtectionFromColorsEffect(Set.of(CardColor.BLUE)), Subjects.creaturesYouControl()));
    }

    @Test
    @DisplayName("A cast trigger's spell filter is rewritten by the own replacements, then the global ones")
    void colorReplacementRewritesACastTriggersSpellFilter() {
        SpellFilter filter = SpellFilter.ANY.withSpell(new CardColorPredicate(CardColor.BLACK)).withNthThisTurn(2);
        TextReplacement blueToRed = new TextReplacement("blue", "red", false, 0L);

        assertThat(readSpellFilter(filter, List.of(BLACK_TO_BLUE), List.of(blueToRed)))
                .isEqualTo(SpellFilter.ANY.withSpell(new CardColorPredicate(CardColor.RED)).withNthThisTurn(2));
        // A timestamped own change made after the global rewrite applies after it (CR 613.7).
        TextReplacement laterRedToGreen = new TextReplacement("red", "green", false, 2L);
        TextReplacement globalBlackToRed = new TextReplacement("black", "red", false, 1L);
        assertThat(readSpellFilter(filter, List.of(laterRedToGreen),
                List.of(globalBlackToRed)))
                .isEqualTo(SpellFilter.ANY.withSpell(new CardColorPredicate(CardColor.GREEN)).withNthThisTurn(2));
    }

    @Test
    @DisplayName("A cast trigger's spell filter without the replaced word, or without a spell, is returned unchanged")
    void untouchedSpellFilterKeepsIdentity() {
        SpellFilter red = SpellFilter.ANY.withSpell(new CardColorPredicate(CardColor.RED));

        assertThat(readSpellFilter(red, List.of(BLACK_TO_BLUE, MOUNTAIN_TO_ISLAND),
                List.of())).isSameAs(red);
        assertThat(readSpellFilter(SpellFilter.ANY, List.of(BLACK_TO_BLUE), List.of()))
                .isSameAs(SpellFilter.ANY);
    }

    /** {@code filter} as a cast trigger with it reads after the replacements. */
    private static SpellFilter readSpellFilter(SpellFilter filter, List<TextReplacement> own,
                                               List<TextReplacement> global) {
        TriggeredAbility ability = new TriggeredAbility(
                new SpellTrigger(SpellTrigger.SpellEvent.CAST, PlayerRelation.YOU, filter), new GainLifeEffect(1));
        TriggeredAbility read = TextChangeTransformer.transformTriggeredAbility(ability, own, global);
        return ((SpellTrigger) read.conditions().getFirst().trigger()).filter();
    }

    @Test
    @DisplayName("A replacement rewrites the land type and color of an all-lands animation, keeping identity otherwise")
    void replacementRewritesAllLandsAnimation() {
        AllLandsAreCreaturesEffect bell = new AllLandsAreCreaturesEffect(1, 1, CardSubtype.MOUNTAIN, CardColor.BLACK);

        assertThat(TextChangeTransformer.transform(bell, List.of(MOUNTAIN_TO_ISLAND, BLACK_TO_BLUE)))
                .isEqualTo(new AllLandsAreCreaturesEffect(1, 1, CardSubtype.ISLAND, CardColor.BLUE));
        AllLandsAreCreaturesEffect revolt = new AllLandsAreCreaturesEffect(2, 2);
        assertThat(TextChangeTransformer.transform(revolt, List.of(MOUNTAIN_TO_ISLAND, BLACK_TO_BLUE)))
                .isSameAs(revolt);
    }

    @Test
    @DisplayName("A land type replacement rewrites a self boost's count, through a scaling amount")
    void replacementRewritesSelfBoostCount() {
        PermanentCount mountains = new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN),
                CountScope.CONTROLLER);
        BoostEffect boost = BoostEffect.self(new Scaled(mountains, -1), mountains);

        PermanentCount islands = new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.ISLAND),
                CountScope.CONTROLLER);
        assertThat(TextChangeTransformer.transform(boost, List.of(MOUNTAIN_TO_ISLAND)))
                .isEqualTo(BoostEffect.self(new Scaled(islands, -1), islands));
    }

    @Test
    @DisplayName("A land type replacement rewrites a count read against another target group")
    void replacementRewritesCountOfAnotherTargetGroup() {
        BoostEffect boost = BoostEffect.target(new Scaled(new OfTargetGroup(0, new PermanentCount(
                new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN), CountScope.TARGET_PLAYER)), -1), new Fixed(0));

        assertThat(TextChangeTransformer.transform(boost, List.of(MOUNTAIN_TO_ISLAND)))
                .isEqualTo(BoostEffect.target(new Scaled(new OfTargetGroup(0, new PermanentCount(
                        new PermanentHasSubtypePredicate(CardSubtype.ISLAND), CountScope.TARGET_PLAYER)), -1),
                        new Fixed(0)));
    }

    @Test
    @DisplayName("A color word replacement rewrites a mass boost's set, keeping identity otherwise")
    void replacementRewritesMassBoostSet() {
        BoostEffect boost = BoostEffect.allCreatures(2, 0, new PermanentColorInPredicate(Set.of(CardColor.BLACK)));

        assertThat(TextChangeTransformer.transform(boost, List.of(BLACK_TO_BLUE)))
                .isEqualTo(BoostEffect.allCreatures(2, 0, new PermanentColorInPredicate(Set.of(CardColor.BLUE))));
        assertThat(TextChangeTransformer.transform(boost, List.of(MOUNTAIN_TO_ISLAND))).isSameAs(boost);
    }

    @Test
    @DisplayName("A land type replacement rewrites a permanent-target boost's filter")
    void replacementRewritesPermanentTargetBoostFilter() {
        BoostEffect boost = BoostEffect.targetPermanent(1, 1, new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN));

        assertThat(TextChangeTransformer.transform(boost, List.of(MOUNTAIN_TO_ISLAND)))
                .isEqualTo(BoostEffect.targetPermanent(1, 1, new PermanentHasSubtypePredicate(CardSubtype.ISLAND)));
    }

    @Test
    @DisplayName("A land type replacement rewrites a non-ability rule's set filter")
    void landTypeReplacementRewritesANonAbilityRulesFilter() {
        GrantNonAbilityEffectEffect rule = new GrantNonAbilityEffectEffect(new CantBeBlockedEffect(),
                Subjects.creaturesYouControl(), new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN));

        CardEffect result = TextChangeTransformer.transform(rule, List.of(MOUNTAIN_TO_ISLAND));

        assertThat(result).isEqualTo(new GrantNonAbilityEffectEffect(new CantBeBlockedEffect(),
                Subjects.creaturesYouControl(), new PermanentHasSubtypePredicate(CardSubtype.ISLAND)));
    }

    @Test
    @DisplayName("A triggered ability's state trigger and intervening if are rewritten, its unchanged parts kept")
    void triggeredAbilityTriggerConditionAndInterveningIfAreRewritten() {
        TriggeredAbility stateAbility = new TriggeredAbility(
                Triggers.battlefieldHasAtMost(0, new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN)),
                new SacrificeSelfEffect());
        TriggeredAbility upkeepAbility = new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(
                        new ControlsPermanentCount(2, new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN))),
                new GainLifeEffect(1));

        TriggeredAbility changedState = TextChangeTransformer.transformTriggeredAbility(
                stateAbility, List.of(MOUNTAIN_TO_ISLAND), List.of());
        TriggeredAbility changedUpkeep = TextChangeTransformer.transformTriggeredAbility(
                upkeepAbility, List.of(MOUNTAIN_TO_ISLAND), List.of());

        assertThat(((StateTrigger) changedState.conditions().getFirst().trigger()).battlefieldPredicate())
                .isEqualTo(new PermanentHasSubtypePredicate(CardSubtype.ISLAND));
        assertThat(changedState.effects()).isSameAs(stateAbility.effects());
        assertThat(changedUpkeep.options().interveningIf())
                .isEqualTo(new ControlsPermanentCount(2, new PermanentHasSubtypePredicate(CardSubtype.ISLAND)));
        assertThat(TextChangeTransformer.transformTriggeredAbility(
                upkeepAbility, List.of(BLACK_TO_BLUE), List.of())).isSameAs(upkeepAbility);
    }

    @Test
    @DisplayName("A land type replacement in an exile-all keeps the exile linked to the source")
    void landTypeReplacementKeepsExileAllSourceLink() {
        ExileTargetPermanentEffect exile = ExileTargetPermanentEffect.all(
                new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN)).withSource();

        CardEffect result = TextChangeTransformer.transform(exile, List.of(MOUNTAIN_TO_ISLAND));

        assertThat(result).isEqualTo(ExileTargetPermanentEffect.all(
                new PermanentHasSubtypePredicate(CardSubtype.ISLAND)).withSource());
    }

    @Test
    @DisplayName("A color word replacement reaches the permanents an effect taps and a sum inside its amount")
    void colorReplacementReachesSubjectsAndNestedAmounts() {
        CardEffect tap = new TapPermanentsEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                new PermanentColorInPredicate(Set.of(CardColor.BLACK))));
        CardEffect gainLife = new GainLifeEffect(new Sum(new Fixed(1),
                new PermanentCount(new PermanentColorInPredicate(Set.of(CardColor.BLACK)), CountScope.ANY_PLAYER)));

        assertThat(TextChangeTransformer.transform(tap, List.of(BLACK_TO_BLUE))).isEqualTo(new TapPermanentsEffect(
                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentColorInPredicate(Set.of(CardColor.BLUE)))));
        assertThat(TextChangeTransformer.transform(gainLife, List.of(BLACK_TO_BLUE))).isEqualTo(new GainLifeEffect(
                new Sum(new Fixed(1), new PermanentCount(
                        new PermanentColorInPredicate(Set.of(CardColor.BLUE)), CountScope.ANY_PLAYER))));
    }

    @Test
    @DisplayName("A color word replacement rewrites the restriction on a target spell")
    void colorReplacementRewritesTargetSpellRestriction() {
        StackEntryPredicateTargetFilter filter = new StackEntryPredicateTargetFilter(
                new StackEntryColorInPredicate(Set.of(CardColor.BLACK)), "Target must be a black spell");

        TargetFilter result = TextChangeTransformer.transformTargetFilter(filter, List.of(BLACK_TO_BLUE));

        assertThat(((StackEntryPredicateTargetFilter) result).predicate())
                .isEqualTo(new StackEntryColorInPredicate(Set.of(CardColor.BLUE)));
    }

    @Test
    @DisplayName("Every color together is no color word, so a replacement leaves it alone")
    void everyColorIsNotAColorWord() {
        ProtectionFromColorsEffect protection = new ProtectionFromColorsEffect(Set.of(CardColor.values()));

        assertThat(TextChangeTransformer.transform(protection, List.of(BLACK_TO_BLUE))).isSameAs(protection);
    }

    @Test
    @DisplayName("Four colors read as a color other than the missing one, which is the word replaced")
    void fourColorsAreAColorOtherThanTheMissingOne() {
        ProtectionFromColorsEffect otherThanBlack = new ProtectionFromColorsEffect(
                Set.of(CardColor.WHITE, CardColor.BLUE, CardColor.RED, CardColor.GREEN));
        ProtectionFromColorsEffect otherThanWhite = new ProtectionFromColorsEffect(
                Set.of(CardColor.BLACK, CardColor.BLUE, CardColor.RED, CardColor.GREEN));

        CardEffect result = TextChangeTransformer.transform(otherThanBlack, List.of(BLACK_TO_BLUE));

        assertThat(((ProtectionFromColorsEffect) result).colors())
                .containsExactlyInAnyOrder(CardColor.WHITE, CardColor.BLACK, CardColor.RED, CardColor.GREEN);
        assertThat(TextChangeTransformer.transform(otherThanWhite, List.of(BLACK_TO_BLUE))).isSameAs(otherThanWhite);
    }

    @Test
    @DisplayName("A description that quotes the rules text is reworded with the filter it describes")
    void quotedRulesTextIsReworded() {
        CanBeBlockedOnlyByFilterEffect effect = new CanBeBlockedOnlyByFilterEffect(
                new PermanentColorInPredicate(Set.of(CardColor.BLACK)), "artifact creatures and/or black creatures");

        assertThat(TextChangeTransformer.transform(effect, List.of(BLACK_TO_BLUE)))
                .isEqualTo(new CanBeBlockedOnlyByFilterEffect(
                        new PermanentColorInPredicate(Set.of(CardColor.BLUE)), "artifact creatures and/or blue creatures"));
    }

    @Test
    @DisplayName("A color that is no word of the rules text is not replaced")
    void colorThatIsNoWordIsKept() {
        SpecializeEffect specialize = new SpecializeEffect(CardColor.BLACK, (color, face) -> List.of());

        assertThat(TextChangeTransformer.transform(specialize, List.of(BLACK_TO_BLUE))).isSameAs(specialize);
    }

    @Test
    @DisplayName("A rewritten effect is traced to its printed one, through several changes and inside a wrapper")
    void rewrittenEffectIsTracedToThePrintedOne() {
        CardEffect inner = new ProtectionFromColorsEffect(Set.of(CardColor.BLACK));
        CardEffect wrapper = new GrantEffectEffect(inner, Subjects.otherCreaturesYouControl());

        CardEffect once = TextChangeTransformer.transform(wrapper, List.of(BLACK_TO_BLUE));
        CardEffect twice = TextChangeTransformer.transform(once, List.of(new TextReplacement("blue", "red")));

        assertThat(TextChangedEffects.printed(twice)).isSameAs(wrapper);
        assertThat(TextChangedEffects.printed(((GrantEffectEffect) twice).effect())).isSameAs(inner);
        assertThat(TextChangedEffects.printed(wrapper)).isSameAs(wrapper);
    }

    @Test
    @DisplayName("A rewritten effect keeps the target group its printed one is bound to")
    void rewrittenEffectKeepsItsTargetGroup() {
        CardEffect boundFirst = new GainLifeEffect(1);
        CardEffect boundSecond = new GrantColorEffect(CardColor.BLACK, Subjects.attachedCreature(), true);
        Card card = new Card();
        card.target(null).addSpellEffect(boundFirst);
        card.target(null).addSpellEffect(boundSecond);

        CardEffect rewritten = TextChangeTransformer.transform(boundSecond, List.of(BLACK_TO_BLUE));

        assertThat(rewritten).isNotSameAs(boundSecond);
        assertThat(card.getEffectTargetIndex(rewritten)).isEqualTo(1);
    }

    @Test
    @DisplayName("An activated ability's cost, target and restriction are rewritten, and it is traced to the printed one")
    void activatedAbilityIsRewritten() {
        PermanentHasSubtypePredicate mountain = new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN);
        PermanentHasSubtypePredicate island = new PermanentHasSubtypePredicate(CardSubtype.ISLAND);
        ActivatedAbility printed = new ActivatedAbility(true, null,
                List.of(new SacrificePermanentCost(mountain, "Sacrifice a Mountain"), new GainLifeEffect(1)),
                "{T}, Sacrifice a Mountain: You gain 1 life.",
                new PermanentPredicateTargetFilter(mountain, "Target must be a Mountain"))
                .withRequiredControlledPermanents(mountain, 1, "Mountain");

        ActivatedAbility read = TextChangeTransformer.transformActivatedAbilities(
                List.of(printed), List.of(MOUNTAIN_TO_ISLAND)).getFirst();

        assertThat(read.getEffects()).containsExactly(
                new SacrificePermanentCost(island, "Sacrifice a Island"), new GainLifeEffect(1));
        assertThat(((PermanentPredicateTargetFilter) read.getTargetFilter()).predicate()).isEqualTo(island);
        assertThat(read.getRequiredControlledPermanentPredicate()).isEqualTo(island);
        assertThat(read.getRequiredControlledPermanentDescription()).isEqualTo("Island");
        assertThat(read.isRequiresTap()).isTrue();
        assertThat(read.asPrinted()).isSameAs(printed);
        assertThat(printed.asPrinted()).isSameAs(printed);
    }

    @Test
    @DisplayName("An activated ability without the replaced word is returned as the same instance")
    void activatedAbilityWithoutTheWordIsUnchanged() {
        ActivatedAbility printed = new ActivatedAbility(true, null, List.of(new GainLifeEffect(1)),
                "{T}: You gain 1 life.");

        assertThat(TextChangeTransformer.transformActivatedAbilities(List.of(printed), List.of(MOUNTAIN_TO_ISLAND)))
                .containsExactly(printed);
    }
}
