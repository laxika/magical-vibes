package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

public record CreateTokenEffect(
        CardType primaryType,
        DynamicAmount amount,
        String tokenName,
        DynamicAmount power,
        DynamicAmount toughness,
        CardColor color,
        Set<CardColor> colors,
        List<CardSubtype> subtypes,
        Set<Keyword> keywords,
        Set<CardType> additionalTypes,
        boolean tappedAndAttacking,
        boolean tapped,
        List<Ability> tokenEffects,
        List<ActivatedAbility> tokenAbilities,
        boolean exileAtEndOfCombat,
        boolean exileAtEndStep,
        boolean legendary,
        int initialPlusOnePlusOneCounters,
        Set<Keyword> grantedKeywordsUntilEndOfTurn,
        Set<CardSupertype> supertypes,
        TargetFilter tokenTargetFilter,
        boolean investigate,
        List<CreateTokenEffect> simultaneousTokens,
        boolean attackingUntapped,
        String manaCost,
        PlayerSubject controller,
        AttackTargetRestriction attackTarget
) implements TokenCreatingEffect {

    public CreateTokenEffect {
        simultaneousTokens = List.copyOf(simultaneousTokens);
        manaCost = manaCost == null ? "" : manaCost;
        controller = controller == null ? Subjects.you() : controller;
        if (attackTarget != null && (!tappedAndAttacking || attackTarget.planeswalkersTheyControl())) {
            throw new IllegalArgumentException("Only a token created attacking has a stated attack target, a player");
        }
        if (tokenTargetFilter != null && !subtypes.contains(CardSubtype.AURA)) {
            throw new IllegalArgumentException("Only an Aura token has a target filter, what it enchants; the \""
                    + tokenName + "\" token's abilities name their own (TriggeredAbility.withTargetFilter)");
        }
    }

    /** Compatibility constructor for a blueprint whose attacking tokens attack what their controller chooses. */
    public CreateTokenEffect(CardType primaryType, DynamicAmount amount, String tokenName,
            DynamicAmount power, DynamicAmount toughness, CardColor color, Set<CardColor> colors,
            List<CardSubtype> subtypes, Set<Keyword> keywords, Set<CardType> additionalTypes,
            boolean tappedAndAttacking, boolean tapped, List<Ability> tokenEffects,
            List<ActivatedAbility> tokenAbilities, boolean exileAtEndOfCombat, boolean exileAtEndStep,
            boolean legendary, int initialPlusOnePlusOneCounters,
            Set<Keyword> grantedKeywordsUntilEndOfTurn, Set<CardSupertype> supertypes,
            TargetFilter tokenTargetFilter, boolean investigate, List<CreateTokenEffect> simultaneousTokens,
            boolean attackingUntapped, String manaCost, PlayerSubject controller) {
        this(primaryType, amount, tokenName, power, toughness, color, colors, subtypes, keywords,
                additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities, exileAtEndOfCombat,
                exileAtEndStep, legendary, initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn,
                supertypes, tokenTargetFilter, investigate, simultaneousTokens, attackingUntapped, manaCost,
                controller, null);
    }

    /**
     * Copy of this attacking blueprint whose tokens attack only {@code player} ("a tapped token that's attacking that
     * player", "that's attacking that opponent"): the effect specifies what they attack (CR 508.4).
     */
    public CreateTokenEffect attacking(PlayerSubject player) {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color, colors,
                subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter,
                investigate, simultaneousTokens, attackingUntapped, manaCost, controller,
                AttackTargetRestriction.player(player));
    }

    /** Compatibility constructor for a blueprint whose tokens the effect's controller creates. */
    public CreateTokenEffect(CardType primaryType, DynamicAmount amount, String tokenName,
            DynamicAmount power, DynamicAmount toughness, CardColor color, Set<CardColor> colors,
            List<CardSubtype> subtypes, Set<Keyword> keywords, Set<CardType> additionalTypes,
            boolean tappedAndAttacking, boolean tapped, List<Ability> tokenEffects,
            List<ActivatedAbility> tokenAbilities, boolean exileAtEndOfCombat, boolean exileAtEndStep,
            boolean legendary, int initialPlusOnePlusOneCounters,
            Set<Keyword> grantedKeywordsUntilEndOfTurn, Set<CardSupertype> supertypes,
            TargetFilter tokenTargetFilter, boolean investigate, List<CreateTokenEffect> simultaneousTokens,
            boolean attackingUntapped, String manaCost) {
        this(primaryType, amount, tokenName, power, toughness, color, colors, subtypes, keywords,
                additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities, exileAtEndOfCombat,
                exileAtEndStep, legendary, initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn,
                supertypes, tokenTargetFilter, investigate, simultaneousTokens, attackingUntapped, manaCost,
                Subjects.you());
    }

    /**
     * Copy of this blueprint whose tokens {@code tokenController} creates and controls ("its controller creates a
     * token" after a removal step: {@code controllerOf(target())}). The "first time you would create tokens"
     * replacements (Mirrormind Crown, Moonlit Meditation, Esix) are offered to that player.
     */
    public CreateTokenEffect forController(PlayerSubject tokenController) {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color, colors,
                subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter,
                investigate, simultaneousTokens, attackingUntapped, manaCost, tokenController,
                attackTarget);
    }

    @Override
    public PlayerSubject tokenController() {
        return controller;
    }

    /** Compatibility constructor for blueprints without a mana cost (the token has no mana cost). */
    public CreateTokenEffect(CardType primaryType, DynamicAmount amount, String tokenName,
            DynamicAmount power, DynamicAmount toughness, CardColor color, Set<CardColor> colors,
            List<CardSubtype> subtypes, Set<Keyword> keywords, Set<CardType> additionalTypes,
            boolean tappedAndAttacking, boolean tapped, List<Ability> tokenEffects,
            List<ActivatedAbility> tokenAbilities, boolean exileAtEndOfCombat, boolean exileAtEndStep,
            boolean legendary, int initialPlusOnePlusOneCounters,
            Set<Keyword> grantedKeywordsUntilEndOfTurn, Set<CardSupertype> supertypes,
            TargetFilter tokenTargetFilter, boolean investigate, List<CreateTokenEffect> simultaneousTokens,
            boolean attackingUntapped) {
        this(primaryType, amount, tokenName, power, toughness, color, colors, subtypes, keywords,
                additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities, exileAtEndOfCombat,
                exileAtEndStep, legendary, initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn,
                supertypes, tokenTargetFilter, investigate, simultaneousTokens, attackingUntapped, "");
    }

    /**
     * Copy of this blueprint whose token has the given printed mana cost (a Tarmogoyf token is a
     * {1}{G} creature), so it has a mana value and contributes to devotion.
     */
    public CreateTokenEffect withManaCost(String newManaCost) {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color, colors,
                subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter,
                investigate, simultaneousTokens, attackingUntapped, newManaCost, controller,
                attackTarget);
    }

    /** Compatibility constructor for a single token blueprint. */
    public CreateTokenEffect(CardType primaryType,
            DynamicAmount amount,
            String tokenName,
            DynamicAmount power,
            DynamicAmount toughness,
            CardColor color,
            Set<CardColor> colors,
            List<CardSubtype> subtypes,
            Set<Keyword> keywords,
            Set<CardType> additionalTypes,
            boolean tappedAndAttacking,
            boolean tapped,
            List<Ability> tokenEffects,
            List<ActivatedAbility> tokenAbilities,
            boolean exileAtEndOfCombat,
            boolean exileAtEndStep,
            boolean legendary,
            int initialPlusOnePlusOneCounters,
            Set<Keyword> grantedKeywordsUntilEndOfTurn,
            Set<CardSupertype> supertypes,
            TargetFilter tokenTargetFilter,
            boolean investigate) {
        this(primaryType, amount, tokenName, power, toughness, color, colors, subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary, initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter, investigate, List.of());
    }

    /**
     * Compatibility constructor for blueprints that enter tapped and attacking (or untapped, when
     * {@code attackingUntapped} is set) with simultaneous tokens.
     */
    public CreateTokenEffect(CardType primaryType, DynamicAmount amount, String tokenName,
            DynamicAmount power, DynamicAmount toughness, CardColor color, Set<CardColor> colors,
            List<CardSubtype> subtypes, Set<Keyword> keywords, Set<CardType> additionalTypes,
            boolean tappedAndAttacking, boolean tapped, List<Ability> tokenEffects,
            List<ActivatedAbility> tokenAbilities, boolean exileAtEndOfCombat, boolean exileAtEndStep,
            boolean legendary, int initialPlusOnePlusOneCounters,
            Set<Keyword> grantedKeywordsUntilEndOfTurn, Set<CardSupertype> supertypes,
            TargetFilter tokenTargetFilter, boolean investigate, List<CreateTokenEffect> simultaneousTokens) {
        this(primaryType, amount, tokenName, power, toughness, color, colors, subtypes, keywords,
                additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities, exileAtEndOfCombat,
                exileAtEndStep, legendary, initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn,
                supertypes, tokenTargetFilter, investigate, simultaneousTokens, false);
    }

    /**
     * Copy of this blueprint that enters attacking without being tapped ("create a ... token that's
     * attacking", as opposed to "tapped and attacking"). Only meaningful with {@code tappedAndAttacking}.
     */
    public CreateTokenEffect withAttackingUntapped() {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color, colors,
                subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter,
                investigate, simultaneousTokens, true, manaCost, controller, attackTarget);
    }

    /**
     * This blueprint created attacking: "tapped and attacking" when it says so already, otherwise attacking and tapped
     * only if it is created tapped.
     */
    public CreateTokenEffect attacking() {
        return tappedAndAttacking ? this : new CreateTokenEffect(primaryType, amount, tokenName, power, toughness,
                color, colors, subtypes, keywords, additionalTypes, true, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter,
                investigate, simultaneousTokens, !tapped, manaCost, controller, attackTarget);
    }

    /** Other token profiles created simultaneously by this same instruction. */
    public CreateTokenEffect withSimultaneousTokens(List<CreateTokenEffect> otherTokens) {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color, colors, subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary, initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter, investigate, otherTokens, attackingUntapped, manaCost, controller, attackTarget);
    }

    @Override
    public DynamicAmount tokenAmount() {
        return amount;
    }

    @Override
    public TargetSpec targetSpec() {
        return amount instanceof PermanentCount count && count.scope() == CountScope.TARGET_PLAYER
                || controller.declaresTarget()
                ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }


    @Override
    public CardType tokenType() {
        return primaryType;
    }

    /** Printed power when fixed; dynamic power/toughness ("an X/X token") reports 0 to the AI estimators. */
    @Override
    public int tokenPower() {
        return power instanceof Fixed f ? f.value() : 0;
    }

    @Override
    public int tokenToughness() {
        return toughness instanceof Fixed f ? f.value() : 0;
    }

    /** Canonical shape with a fixed token count and printed power/toughness */
    public CreateTokenEffect(CardType primaryType, int amount, String tokenName, int power, int toughness,
                             CardColor color, Set<CardColor> colors, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<CardType> additionalTypes,
                             boolean tappedAndAttacking, boolean tapped,
                             List<Ability> tokenEffects, List<ActivatedAbility> tokenAbilities,
                             boolean exileAtEndOfCombat, boolean exileAtEndStep, boolean legendary,
                             int initialPlusOnePlusOneCounters, Set<Keyword> grantedKeywordsUntilEndOfTurn) {
        this(primaryType, new Fixed(amount), tokenName, new Fixed(power), new Fixed(toughness), color, colors,
                subtypes, keywords,
                additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities,
                exileAtEndOfCombat, exileAtEndStep, legendary, initialPlusOnePlusOneCounters,
                grantedKeywordsUntilEndOfTurn, Set.of(), null);
    }

    /** Canonical shape with a fixed token count and explicit supertypes. */
    public CreateTokenEffect(CardType primaryType, int amount, String tokenName, int power, int toughness,
                             CardColor color, Set<CardColor> colors, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<CardType> additionalTypes,
                             boolean tappedAndAttacking, boolean tapped,
                             List<Ability> tokenEffects, List<ActivatedAbility> tokenAbilities,
                             boolean exileAtEndOfCombat, boolean exileAtEndStep, boolean legendary,
                             int initialPlusOnePlusOneCounters, Set<Keyword> grantedKeywordsUntilEndOfTurn,
                             Set<CardSupertype> supertypes) {
        this(primaryType, new Fixed(amount), tokenName, new Fixed(power), new Fixed(toughness), color,
                colors, subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, null);
    }

    /** Compatibility constructor for token blueprints; Clue blueprints investigate by default. */
    public CreateTokenEffect(CardType primaryType, DynamicAmount amount, String tokenName,
                             DynamicAmount power, DynamicAmount toughness, CardColor color,
                             Set<CardColor> colors, List<CardSubtype> subtypes, Set<Keyword> keywords,
                             Set<CardType> additionalTypes, boolean tappedAndAttacking, boolean tapped,
                             List<Ability> tokenEffects, List<ActivatedAbility> tokenAbilities,
                             boolean exileAtEndOfCombat, boolean exileAtEndStep, boolean legendary,
                             int initialPlusOnePlusOneCounters, Set<Keyword> grantedKeywordsUntilEndOfTurn,
                             Set<CardSupertype> supertypes, TargetFilter tokenTargetFilter) {
        this(primaryType, amount, tokenName, power, toughness, color, colors, subtypes, keywords,
                additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities,
                exileAtEndOfCombat, exileAtEndStep, legendary, initialPlusOnePlusOneCounters,
                grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter,
                subtypes.contains(CardSubtype.CLUE));
    }

    /** Copy with explicit investigate semantics for effects that create Clues directly. */
    public CreateTokenEffect withInvestigate(boolean newInvestigate) {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color, colors,
                subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes,
                tokenTargetFilter, newInvestigate, List.of(), attackingUntapped, manaCost, controller, attackTarget);
    }
    /**
     * Copy with an Aura token's enchant restriction ("enchant creature"). What a triggered ability of the token
     * targets is said by the ability ({@code TriggeredAbility.withTargetFilter}).
     */
    public CreateTokenEffect withTokenTargetFilter(TargetFilter newTokenTargetFilter) {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color, colors,
                subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes,
                newTokenTargetFilter, investigate, simultaneousTokens, attackingUntapped, manaCost, controller, attackTarget);
    }

    /**
     * Copy of this blueprint whose token count is {@code newAmount}, evaluated as the effect resolves ("create a
     * token for each counter on it"), all other fields preserved.
     */
    public CreateTokenEffect withAmount(DynamicAmount newAmount) {
        return new CreateTokenEffect(primaryType, newAmount, tokenName, power, toughness, color,
                colors, subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter, investigate,
                simultaneousTokens, attackingUntapped, manaCost, controller, attackTarget);
    }

    /** Copy of this blueprint with a different (already-evaluated) token count, all other fields preserved. */
    public CreateTokenEffect withAmount(int newAmount) {
        return new CreateTokenEffect(primaryType, new Fixed(newAmount), tokenName, power, toughness, color,
                colors, subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter, investigate, List.of(), attackingUntapped, manaCost, controller, attackTarget);
    }

    /** Copy of this blueprint with a different number of initial +1/+1 counters. */
    public CreateTokenEffect withInitialPlusOnePlusOneCounters(int newCount) {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color,
                colors, subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary, newCount,
                grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter, investigate, List.of(), attackingUntapped, manaCost, controller, attackTarget);
    }

    /** Copy of this blueprint with a different tapped state, all other fields preserved. */
    public CreateTokenEffect withTapped(boolean newTapped) {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color,
                colors, subtypes, keywords, additionalTypes, tappedAndAttacking, newTapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter, investigate, List.of(), attackingUntapped, manaCost, controller, attackTarget);
    }

    /**
     * Copy of this blueprint with already-evaluated power/toughness, all other fields preserved.
     * Used where an "X/X token, where X is …" blueprint must be frozen before the value it counts
     * disappears (Phantasmal Sphere's counters, read as the creature leaves the battlefield).
     */
    public CreateTokenEffect withPowerToughness(int newPower, int newToughness) {
        return new CreateTokenEffect(primaryType, amount, tokenName, new Fixed(newPower), new Fixed(newToughness),
                color, colors, subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter, investigate, List.of(), attackingUntapped, manaCost, controller, attackTarget);
    }

    /** Copy of this blueprint with a different token name. */
    public CreateTokenEffect withTokenName(String newTokenName) {
        return new CreateTokenEffect(primaryType, amount, newTokenName, power, toughness,
                color, colors, subtypes, keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects,
                tokenAbilities, exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter, investigate, List.of(), attackingUntapped, manaCost, controller, attackTarget);
    }

    /**
     * Copy of this blueprint with a different token effect map, all other fields preserved. Used to
     * bake a runtime id into an authored token effect (Tatsumasa's death-return, which must know the
     * exiled card it brings back).
     */
    public CreateTokenEffect withTokenEffects(List<Ability> newTokenEffects) {
        return new CreateTokenEffect(primaryType, amount, tokenName, power, toughness, color, colors, subtypes,
                keywords, additionalTypes, tappedAndAttacking, tapped, newTokenEffects, tokenAbilities,
                exileAtEndOfCombat, exileAtEndStep, legendary,
                initialPlusOnePlusOneCounters, grantedKeywordsUntilEndOfTurn, supertypes, tokenTargetFilter, investigate, List.of(), attackingUntapped, manaCost, controller, attackTarget);
    }

    /** Canonical shape with a dynamic token count and printed power/toughness */
    public CreateTokenEffect(CardType primaryType, DynamicAmount amount, String tokenName, int power, int toughness,
                             CardColor color, Set<CardColor> colors, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<CardType> additionalTypes,
                             boolean tappedAndAttacking, boolean tapped,
                             List<Ability> tokenEffects, List<ActivatedAbility> tokenAbilities,
                             boolean exileAtEndOfCombat, boolean exileAtEndStep, boolean legendary,
                             int initialPlusOnePlusOneCounters, Set<Keyword> grantedKeywordsUntilEndOfTurn) {
        this(primaryType, amount, tokenName, new Fixed(power), new Fixed(toughness), color, colors, subtypes,
                keywords, additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities,
                exileAtEndOfCombat, exileAtEndStep, legendary, initialPlusOnePlusOneCounters,
                grantedKeywordsUntilEndOfTurn, Set.of(), null);
    }

    /** Backward-compatible canonical shape for dynamic power and toughness without supertypes. */
    public CreateTokenEffect(CardType primaryType, DynamicAmount amount, String tokenName,
                             DynamicAmount power, DynamicAmount toughness, CardColor color,
                             Set<CardColor> colors, List<CardSubtype> subtypes, Set<Keyword> keywords,
                             Set<CardType> additionalTypes, boolean tappedAndAttacking, boolean tapped,
                             List<Ability> tokenEffects,
                             List<ActivatedAbility> tokenAbilities, boolean exileAtEndOfCombat,
                             boolean exileAtEndStep, boolean legendary, int initialPlusOnePlusOneCounters,
                             Set<Keyword> grantedKeywordsUntilEndOfTurn) {
        this(primaryType, amount, tokenName, power, toughness, color, colors, subtypes, keywords,
                additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities,
                exileAtEndOfCombat, exileAtEndStep, legendary, initialPlusOnePlusOneCounters,
                grantedKeywordsUntilEndOfTurn, Set.of(), null);
    }

    /** Backward-compatible canonical shape for dynamic power and toughness with supertypes. */
    public CreateTokenEffect(CardType primaryType, DynamicAmount amount, String tokenName,
                             DynamicAmount power, DynamicAmount toughness, CardColor color,
                             Set<CardColor> colors, List<CardSubtype> subtypes, Set<Keyword> keywords,
                             Set<CardType> additionalTypes, boolean tappedAndAttacking, boolean tapped,
                             List<Ability> tokenEffects,
                             List<ActivatedAbility> tokenAbilities, boolean exileAtEndOfCombat,
                             boolean exileAtEndStep, boolean legendary, int initialPlusOnePlusOneCounters,
                             Set<Keyword> grantedKeywordsUntilEndOfTurn, Set<CardSupertype> supertypes) {
        this(primaryType, amount, tokenName, power, toughness, color, colors, subtypes, keywords,
                additionalTypes, tappedAndAttacking, tapped, tokenEffects, tokenAbilities,
                exileAtEndOfCombat, exileAtEndStep, legendary, initialPlusOnePlusOneCounters,
                grantedKeywordsUntilEndOfTurn, supertypes, null);
    }

    /** Single-color creature token (existing pattern) */
    public CreateTokenEffect(String tokenName, int power, int toughness,
                             CardColor color, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<CardType> additionalTypes) {
        this(CardType.CREATURE, 1, tokenName, power, toughness, color, null, subtypes, keywords, additionalTypes, false, false, List.of(), List.of(), false, false, false, 0, Set.of(), Set.of());
    }

    /** Single-color creature token with amount */
    public CreateTokenEffect(int amount, String tokenName, int power, int toughness,
                             CardColor color, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<CardType> additionalTypes) {
        this(CardType.CREATURE, amount, tokenName, power, toughness, color, null, subtypes, keywords, additionalTypes, false, false, List.of(), List.of(), false, false, false, 0, Set.of(), Set.of());
    }

    /** Single-color creature token with a dynamically computed count ("for each …" wordings) */
    public CreateTokenEffect(DynamicAmount amount, String tokenName, int power, int toughness,
                             CardColor color, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<CardType> additionalTypes) {
        this(CardType.CREATURE, amount, tokenName, new Fixed(power), new Fixed(toughness), color, null, subtypes, keywords, additionalTypes, false, false, List.of(), List.of(), false, false, false, 0, Set.of(), Set.of());
    }

    /** Single creature token with dynamically computed power/toughness ("an X/X … token, where X is …") */
    public CreateTokenEffect(String tokenName, DynamicAmount power, DynamicAmount toughness,
                             CardColor color, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<CardType> additionalTypes) {
        this(CardType.CREATURE, new Fixed(1), tokenName, power, toughness, color, null, subtypes, keywords, additionalTypes, false, false, List.of(), List.of(), false, false, false, 0, Set.of(), Set.of());
    }

    /** Multi-color creature token */
    public CreateTokenEffect(int amount, String tokenName, int power, int toughness,
                             CardColor color, Set<CardColor> colors,
                             List<CardSubtype> subtypes) {
        this(CardType.CREATURE, amount, tokenName, power, toughness, color, colors, subtypes, Set.of(), Set.of(), false, false, List.of(), List.of(), false, false, false, 0, Set.of(), Set.of());
    }

    /** Multi-color creature token with innate keywords and keywords granted until end of turn */
    public CreateTokenEffect(int amount, String tokenName, int power, int toughness,
                             CardColor color, Set<CardColor> colors, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<Keyword> grantedKeywordsUntilEndOfTurn) {
        this(CardType.CREATURE, amount, tokenName, power, toughness, color, colors, subtypes, keywords, Set.of(), false, false, List.of(), List.of(), false, false, false, 0, grantedKeywordsUntilEndOfTurn, Set.of());
    }

    /** Multi-color creature token (single) */
    public CreateTokenEffect(String tokenName, int power, int toughness,
                             CardColor color, Set<CardColor> colors,
                             List<CardSubtype> subtypes) {
        this(CardType.CREATURE, 1, tokenName, power, toughness, color, colors, subtypes, Set.of(), Set.of(), false, false, List.of(), List.of(), false, false, false, 0, Set.of(), Set.of());
    }

    /** Multi-color creature token with +1/+1 counters on creation */
    public CreateTokenEffect(String tokenName, int power, int toughness,
                             CardColor color, Set<CardColor> colors,
                             List<CardSubtype> subtypes, int initialPlusOnePlusOneCounters) {
        this(CardType.CREATURE, 1, tokenName, power, toughness, color, colors, subtypes, Set.of(), Set.of(), false, false, List.of(), List.of(), false, false, false, initialPlusOnePlusOneCounters, Set.of(), Set.of());
    }

    /** Single-color creature token, tapped and attacking */
    public CreateTokenEffect(int amount, String tokenName, int power, int toughness,
                             CardColor color, List<CardSubtype> subtypes,
                             boolean tappedAndAttacking) {
        this(CardType.CREATURE, amount, tokenName, power, toughness, color, null, subtypes, Set.of(), Set.of(), tappedAndAttacking, false, List.of(), List.of(), false, false, false, 0, Set.of(), Set.of());
    }

    /** Single-color creature token with keywords, tapped and attacking, exile at end of combat */
    public CreateTokenEffect(int amount, String tokenName, int power, int toughness,
                             CardColor color, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, boolean tappedAndAttacking,
                             boolean exileAtEndOfCombat) {
        this(CardType.CREATURE, amount, tokenName, power, toughness, color, null, subtypes, keywords, Set.of(), tappedAndAttacking, false, List.of(), List.of(), exileAtEndOfCombat, false, false, 0, Set.of(), Set.of());
    }

    /** Single-color creature token with amount and token effects */
    public CreateTokenEffect(int amount, String tokenName, int power, int toughness,
                             CardColor color, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<CardType> additionalTypes,
                             List<Ability> tokenEffects) {
        this(CardType.CREATURE, amount, tokenName, power, toughness, color, null, subtypes, keywords, additionalTypes, false, false, tokenEffects, List.of(), false, false, false, 0, Set.of(), Set.of());
    }

    /** Single-color creature token, enters tapped (not attacking) */
    public CreateTokenEffect(int amount, String tokenName, int power, int toughness,
                             CardColor color, List<CardSubtype> subtypes,
                             Set<Keyword> keywords, Set<CardType> additionalTypes,
                             boolean tapped) {
        this(CardType.CREATURE, amount, tokenName, power, toughness, color, null, subtypes, keywords, additionalTypes, false, tapped, List.of(), List.of(), false, false, false, 0, Set.of(), Set.of());
    }

    /** Non-creature token with activated abilities (e.g. Treasure, Clue, Food) */
    public static CreateTokenEffect ofArtifactToken(int amount, String tokenName,
                                                     List<CardSubtype> subtypes,
                                                     List<ActivatedAbility> abilities) {
        return new CreateTokenEffect(CardType.ARTIFACT, amount, tokenName, 0, 0, null, null, subtypes, Set.of(), Set.of(), false, false, List.of(), abilities, false, false, false, 0, Set.of());
    }

    /** Non-creature artifact token with activated abilities and explicit supertypes. */
    public static CreateTokenEffect ofArtifactToken(int amount, String tokenName,
                                                     List<CardSubtype> subtypes,
                                                     List<ActivatedAbility> abilities,
                                                     Set<CardSupertype> supertypes) {
        return new CreateTokenEffect(CardType.ARTIFACT, amount, tokenName, 0, 0, null, null,
                subtypes, Set.of(), Set.of(), false, false, List.of(), abilities,
                false, false, false, 0, Set.of(), supertypes);
    }

    /** Colorless snow artifact token with a supplied activated ability list. */
    public static CreateTokenEffect ofSnowArtifactToken(int amount, String tokenName,
                                                         List<CardSubtype> subtypes,
                                                         List<ActivatedAbility> abilities) {
        return ofArtifactToken(amount, tokenName, subtypes, abilities, Set.of(CardSupertype.SNOW));
    }

    /** Non-creature artifact token with a dynamically computed count. */
    public static CreateTokenEffect ofArtifactToken(DynamicAmount amount, String tokenName,
                                                     List<CardSubtype> subtypes,
                                                     List<ActivatedAbility> abilities) {
        return new CreateTokenEffect(CardType.ARTIFACT, amount, tokenName, 0, 0, null, null, subtypes, Set.of(), Set.of(), false, false, List.of(), abilities, false, false, false, 0, Set.of());
    }

    /** Colorless Powerstone artifact token with the standard restricted colorless-mana ability. */
    public static CreateTokenEffect ofPowerstoneToken(DynamicAmount amount) {
        return new CreateTokenEffect(CardType.ARTIFACT, amount, "Powerstone", 0, 0, null, null,
                List.of(CardSubtype.POWERSTONE), Set.of(), Set.of(), false, true, List.of(),
                List.of(new ActivatedAbility(
                        true, null,
                        List.of(new AwardRestrictedManaEffect(ManaColor.COLORLESS, 1, new ManaRestriction.Powerstone())),
                        "{T}: Add {C}. This mana can't be spent to cast a nonartifact spell."
                )), false, false, false, 0, Set.of());
    }

    /** 1/1 white Spirit creature token with flying */
    public static CreateTokenEffect whiteSpirit(int amount) {
        return new CreateTokenEffect(CardType.CREATURE, amount, "Spirit", 1, 1, CardColor.WHITE, null,
                List.of(CardSubtype.SPIRIT), Set.of(Keyword.FLYING), Set.of(), false, false, List.of(), List.of(), false, false, false, 0, Set.of());
    }


    /** 1/1 blue Spirit creature token with flying */
    public static CreateTokenEffect blueSpirit(int amount) {
        return new CreateTokenEffect(CardType.CREATURE, amount, "Spirit", 1, 1, CardColor.BLUE, null,
                List.of(CardSubtype.SPIRIT), Set.of(Keyword.FLYING), Set.of(), false, false, List.of(), List.of(), false, false, false, 0, Set.of());
    }

    /** 2/2 black Zombie creature token */
    public static CreateTokenEffect blackZombie(int amount) {
        return new CreateTokenEffect(CardType.CREATURE, amount, "Zombie", 2, 2, CardColor.BLACK, null,
                List.of(CardSubtype.ZOMBIE), Set.of(), Set.of(), false, false, List.of(), List.of(), false, false, false, 0, Set.of());
    }

    /**
     * 2/2 black Zombie creature token with decayed (can't block; sacrifice at end of combat when it attacks).
     */
    public static CreateTokenEffect blackZombieWithDecayed(int amount) {
        return new CreateTokenEffect(CardType.CREATURE, amount, "Zombie", 2, 2, CardColor.BLACK, null,
                List.of(CardSubtype.ZOMBIE), Set.of(Keyword.DECAYED), Set.of(), false, false,
                List.of(StaticAbility.of(new CantBlockEffect())),
                List.of(), false, false, false, 0, Set.of());
    }

    /** 1/1 white Soldier creature token */
    public static CreateTokenEffect whiteSoldier(int amount) {
        return new CreateTokenEffect(CardType.CREATURE, amount, "Soldier", 1, 1, CardColor.WHITE, null,
                List.of(CardSubtype.SOLDIER), Set.of(), Set.of(), false, false, List.of(), List.of(), false, false, false, 0, Set.of());
    }

    /** 1/1 white Human Soldier creature token */
    public static CreateTokenEffect whiteHumanSoldier(int amount) {
        return new CreateTokenEffect(CardType.CREATURE, amount, "Soldier", 1, 1, CardColor.WHITE, null,
                List.of(CardSubtype.HUMAN, CardSubtype.SOLDIER), Set.of(), Set.of(), false, false, List.of(), List.of(), false, false, false, 0, Set.of());
    }

    /** 1/1 white Soldier creature token(s) with a dynamically computed count ("create X … Soldier tokens"). */
    public static CreateTokenEffect whiteSoldier(DynamicAmount amount) {
        return new CreateTokenEffect(CardType.CREATURE, amount, "Soldier", 1, 1, CardColor.WHITE, null,
                List.of(CardSubtype.SOLDIER), Set.of(), Set.of(), false, false, List.of(), List.of(), false, false, false, 0, Set.of());
    }

    /** Treasure token: colorless artifact with "{T}, Sacrifice this artifact: Add one mana of any color." */
    public static CreateTokenEffect ofTreasureToken(int amount) {
        return ofArtifactToken(amount, "Treasure", List.of(CardSubtype.TREASURE),
                List.of(new ActivatedAbility(
                        true, null,
                        List.of(new SacrificeSelfCost(), new AwardAnyColorManaEffect()),
                        "{T}, Sacrifice this artifact: Add one mana of any color."
                )));
    }

    /** Treasure tokens with an explicit tapped state. */
    public static CreateTokenEffect ofTreasureToken(int amount, boolean tapped) {
        return ofTreasureToken(new Fixed(amount), tapped);
    }

    /** Tapped Treasure token. */
    public static CreateTokenEffect ofTappedTreasureToken(int amount) {
        return new CreateTokenEffect(CardType.ARTIFACT, amount, "Treasure", 0, 0, null, null,
                List.of(CardSubtype.TREASURE), Set.of(), Set.of(), false, true, List.of(),
                List.of(new ActivatedAbility(
                        true, null,
                        List.of(new SacrificeSelfCost(), new AwardAnyColorManaEffect()),
                        "{T}, Sacrifice this artifact: Add one mana of any color."
                )), false, false, false, 0, Set.of());
    }

    /** Tapped Treasure tokens with a dynamically computed count. */
    public static CreateTokenEffect ofTappedTreasureToken(DynamicAmount amount) {
        return new CreateTokenEffect(CardType.ARTIFACT, amount, "Treasure", 0, 0, null, null,
                List.of(CardSubtype.TREASURE), Set.of(), Set.of(), false, true, List.of(),
                List.of(new ActivatedAbility(
                        true, null,
                        List.of(new SacrificeSelfCost(), new AwardAnyColorManaEffect()),
                        "{T}, Sacrifice this artifact: Add one mana of any color."
                )), false, false, false, 0, Set.of());
    }

    /** Treasure token with a dynamically computed count. */
    public static CreateTokenEffect ofTreasureToken(DynamicAmount amount) {
        return ofTreasureToken(amount, false);
    }

    /** Treasure token with a dynamically computed count and an explicit tapped state. */
    public static CreateTokenEffect ofTreasureToken(DynamicAmount amount, boolean tapped) {
        return new CreateTokenEffect(CardType.ARTIFACT, amount, "Treasure", 0, 0, null, null,
                List.of(CardSubtype.TREASURE), Set.of(), Set.of(), false, tapped, List.of(),
                List.of(new ActivatedAbility(
                        true, null,
                        List.of(new SacrificeSelfCost(), new AwardAnyColorManaEffect()),
                        "{T}, Sacrifice this artifact: Add one mana of any color."
                )), false, false, false, 0, Set.of());
    }

    /** Heartwood token: red and green Heartwood artifact with "{T}: Add {R} or {G}." */
    public static CreateTokenEffect ofHeartwoodToken(int amount) {
        return new CreateTokenEffect(CardType.ARTIFACT, amount, "Heartwood", 0, 0, CardColor.RED,
                Set.of(CardColor.RED, CardColor.GREEN), List.of(CardSubtype.HEARTWOOD), Set.of(), Set.of(), false, false, List.of(),
                List.of(new ActivatedAbility(
                        true, null,
                        List.of(new AwardManaOfColorsEffect(List.of(ManaColor.RED, ManaColor.GREEN))),
                        "{T}: Add {R} or {G}."
                )), false, false, false, 0, Set.of());
    }

    /** Clue token: colorless artifact with "{2}, Sacrifice this token: Draw a card." */
    public static CreateTokenEffect ofClueToken(int amount) {
        return ofClueToken(new Fixed(amount));
    }

    /** Clue tokens with a dynamically computed count. */
    public static CreateTokenEffect ofClueToken(DynamicAmount amount) {
        return ofArtifactToken(amount, "Clue", List.of(CardSubtype.CLUE),
                List.of(new ActivatedAbility(
                        false, "{2}",
                        List.of(new SacrificeSelfCost(), new DrawCardEffect()),
                        "{2}, Sacrifice this token: Draw a card."
                )));
    }

    /** Food token: colorless artifact with "{2}, {T}, Sacrifice this token: You gain 3 life." */
    public static CreateTokenEffect ofFoodToken(int amount) {
        return ofArtifactToken(amount, "Food", List.of(CardSubtype.FOOD),
                List.of(new ActivatedAbility(
                        true, "{2}",
                        List.of(new SacrificeSelfCost(), new GainLifeEffect(3)),
                        "{2}, {T}, Sacrifice this token: You gain 3 life."
                )));
    }

    /**
     * Blood token: colorless artifact with
     * "{1}, {T}, Discard a card, Sacrifice this token: Draw a card."
     */
    public static CreateTokenEffect ofBloodToken(int amount) {
        return ofBloodToken(new Fixed(amount));
    }

    /** Dynamically many Blood tokens, with the standard Blood activated ability. */
    public static CreateTokenEffect ofBloodToken(DynamicAmount amount) {
        return ofArtifactToken(amount, "Blood", List.of(CardSubtype.BLOOD),
                List.of(new ActivatedAbility(
                        true, "{1}",
                        List.of(new DiscardCardTypeCost(null, null), new SacrificeSelfCost(), new DrawCardEffect()),
                        "{1}, {T}, Discard a card, Sacrifice this token: Draw a card."
                )));
    }

    /** Map token: colorless artifact with a sorcery-speed ability to make a creature explore. */
    public static CreateTokenEffect ofMapToken(int amount) {
        return ofMapToken(new Fixed(amount));
    }

    /** Map token with a dynamically computed count. */
    public static CreateTokenEffect ofMapToken(DynamicAmount amount) {
        return ofArtifactToken(amount, "Map", List.of(CardSubtype.MAP),
                List.of(new ActivatedAbility(
                        true,
                        "{1}",
                        List.of(new SacrificeSelfCost(), new ExploreEffect(true)),
                        "{1}, {T}, Sacrifice this token: Target creature you control explores. Activate only as a sorcery.",
                        TargetFilters.creatureYouControl(),
                        null,
                        null,
                        ActivationTimingRestriction.SORCERY_SPEED
                )));
    }
}
