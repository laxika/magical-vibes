package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.TokenInstructions;
import com.github.laxika.magicalvibes.model.TokenProfile;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;
import java.util.Set;

/**
 * "Create [amount] [token]s": one token by default. Start from a factory for the kind of token ({@link #creature},
 * {@link #colorlessCreature}, {@link #artifact}, {@link #noncreature}, or a named token such as {@link #ofTreasureToken})
 * and chain the rest: {@code creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN).withAmount(2)
 * .withKeywords(Keyword.HASTE).tapped()}.
 *
 * @param amount             how many tokens, evaluated as the effect resolves
 * @param profile            what each token is: its characteristics
 * @param instructions       how the tokens enter, what they gain and what happens to them later
 * @param controller         who creates and controls them; each player of a set creates that many
 * @param investigate        whether this is the keyword action investigate (CR 701.16a), done once per token, rather
 *                           than an effect that says to create a Clue token
 * @param simultaneousTokens other tokens the same instruction creates at the same time
 */
public record CreateTokenEffect(
        DynamicAmount amount,
        TokenProfile profile,
        TokenInstructions instructions,
        PlayerSubject controller,
        boolean investigate,
        List<CreateTokenEffect> simultaneousTokens
) implements TokenCreatingEffect {

    public CreateTokenEffect {
        simultaneousTokens = List.copyOf(simultaneousTokens);
        if (!instructions.gainedAbilities().isEmpty()) {
            throw new IllegalArgumentException("A token created with its own characteristics has its abilities in its "
                    + "profile; only a token copy gains some");
        }
    }

    /** One token with {@code profile}, which you create. */
    public static CreateTokenEffect of(TokenProfile profile) {
        return new CreateTokenEffect(new Fixed(1), profile, TokenInstructions.NONE, Subjects.you(), false, List.of());
    }

    /** "Create a 1/1 white Soldier creature token." */
    public static CreateTokenEffect creature(String name, int power, int toughness, CardColor color,
                                             CardSubtype... subtypes) {
        return of(TokenProfile.of(CardType.CREATURE, name, new Fixed(power), new Fixed(toughness), List.of(color),
                List.of(subtypes)));
    }

    /** "Create a 2/2 green and white Cat creature token"; the first color is the one its art is looked up by. */
    public static CreateTokenEffect creature(String name, int power, int toughness, List<CardColor> colors,
                                             CardSubtype... subtypes) {
        return of(TokenProfile.of(CardType.CREATURE, name, new Fixed(power), new Fixed(toughness), colors,
                List.of(subtypes)));
    }

    /** "Create an X/X green Ooze creature token, where X is {@code size}." */
    public static CreateTokenEffect creature(String name, DynamicAmount size, CardColor color,
                                             CardSubtype... subtypes) {
        return of(TokenProfile.of(CardType.CREATURE, name, size, size, List.of(color), List.of(subtypes)));
    }

    /** "Create an X/X blue and red Elemental creature token, where X is {@code size}." */
    public static CreateTokenEffect creature(String name, DynamicAmount size, List<CardColor> colors,
                                             CardSubtype... subtypes) {
        return of(TokenProfile.of(CardType.CREATURE, name, size, size, colors, List.of(subtypes)));
    }

    /** "Create a 1/1 colorless Thopter creature token"; an artifact creature also {@link #withTypes}. */
    public static CreateTokenEffect colorlessCreature(String name, int power, int toughness, CardSubtype... subtypes) {
        return of(TokenProfile.of(CardType.CREATURE, name, new Fixed(power), new Fixed(toughness), List.of(),
                List.of(subtypes)));
    }

    /** "Create an X/X colorless Construct creature token, where X is {@code size}." */
    public static CreateTokenEffect colorlessCreature(String name, DynamicAmount size, CardSubtype... subtypes) {
        return of(TokenProfile.of(CardType.CREATURE, name, size, size, List.of(), List.of(subtypes)));
    }

    /** A colorless artifact token that isn't a creature, its abilities given by {@link #withActivatedAbilities}. */
    public static CreateTokenEffect artifact(String name, CardSubtype... subtypes) {
        return noncreature(CardType.ARTIFACT, name, subtypes);
    }

    /** A colorless token that isn't a creature. */
    public static CreateTokenEffect noncreature(CardType type, String name, CardSubtype... subtypes) {
        return noncreature(type, name, List.of(), subtypes);
    }

    /** A token of {@code colors} that isn't a creature. */
    public static CreateTokenEffect noncreature(CardType type, String name, List<CardColor> colors,
                                                CardSubtype... subtypes) {
        return of(TokenProfile.of(type, name, new Fixed(0), new Fixed(0), colors, List.of(subtypes)));
    }

    /** This effect creating {@code newAmount} tokens, counted as the effect resolves. */
    public CreateTokenEffect withAmount(DynamicAmount newAmount) {
        return new CreateTokenEffect(newAmount, profile, instructions, controller, investigate, simultaneousTokens);
    }

    /** This effect creating {@code newAmount} tokens. */
    public CreateTokenEffect withAmount(int newAmount) {
        return withAmount(new Fixed(newAmount));
    }

    /** This effect creating tokens with {@code newProfile}. */
    public CreateTokenEffect withProfile(TokenProfile newProfile) {
        return new CreateTokenEffect(amount, newProfile, instructions, controller, investigate, simultaneousTokens);
    }

    /** This effect with {@code newInstructions} for its tokens. */
    public CreateTokenEffect withInstructions(TokenInstructions newInstructions) {
        return new CreateTokenEffect(amount, profile, newInstructions, controller, investigate, simultaneousTokens);
    }

    /**
     * This effect, its tokens created and controlled by {@code tokenController} ("its controller creates a token"
     * after a removal step: {@code controllerOf(target())}). The "first time you would create tokens" replacements
     * (Mirrormind Crown, Moonlit Meditation, Esix) are offered to that player.
     */
    public CreateTokenEffect forController(PlayerSubject tokenController) {
        return new CreateTokenEffect(amount, profile, instructions, tokenController, investigate, simultaneousTokens);
    }

    /** This effect, {@code otherTokens} created at the same time by the same instruction. */
    public CreateTokenEffect withSimultaneousTokens(List<CreateTokenEffect> otherTokens) {
        return new CreateTokenEffect(amount, profile, instructions, controller, investigate, otherTokens);
    }

    public CreateTokenEffect withTokenName(String newName) {
        return withProfile(profile.withName(newName));
    }

    /**
     * This effect, its tokens' power and toughness already measured: for an "X/X token" whose value has to be read
     * before what it counts disappears (Phantasmal Sphere's counters, as the creature leaves the battlefield).
     */
    public CreateTokenEffect withPowerToughness(int power, int toughness) {
        return withPowerToughness(new Fixed(power), new Fixed(toughness));
    }

    /** This effect creating {@code power}/{@code toughness} tokens, each measured as the effect resolves. */
    public CreateTokenEffect withPowerToughness(DynamicAmount power, DynamicAmount toughness) {
        return withProfile(profile.withPowerToughness(power, toughness));
    }

    /** This effect creating tokens with {@code keywords}. */
    public CreateTokenEffect withKeywords(Keyword... keywords) {
        return withProfile(profile.withKeywords(Set.of(keywords)));
    }

    /** This effect creating tokens that are {@code additionalTypes} too ("artifact creature token"). */
    public CreateTokenEffect withTypes(CardType... additionalTypes) {
        return withProfile(profile.withAdditionalTypes(Set.of(additionalTypes)));
    }

    /** This effect creating tokens with {@code supertypes} ("a snow artifact token", "a basic land token"). */
    public CreateTokenEffect withSupertypes(CardSupertype... supertypes) {
        return withProfile(profile.withSupertypes(Set.of(supertypes)));
    }

    /** This effect creating a legendary token. */
    public CreateTokenEffect legendary() {
        return withSupertypes(CardSupertype.LEGENDARY);
    }

    /** This effect creating tokens with {@code abilities}, static and triggered ones. */
    public CreateTokenEffect withAbilities(List<Ability> abilities) {
        return withProfile(profile.withAbilities(abilities));
    }

    /** This effect creating tokens with {@code abilities}. */
    public CreateTokenEffect withActivatedAbilities(List<ActivatedAbility> abilities) {
        return withProfile(profile.withActivatedAbilities(abilities));
    }

    /** This effect creating an Aura token that enchants what {@code filter} names ("with enchant creature"). */
    public CreateTokenEffect enchanting(TargetFilter filter) {
        return withProfile(profile.enchanting(filter));
    }

    /** This effect creating tokens with a mana cost (a Tarmogoyf token is a {1}{G} creature). */
    public CreateTokenEffect withManaCost(String manaCost) {
        return withProfile(profile.withManaCost(manaCost));
    }

    /** This effect creating tapped tokens. */
    public CreateTokenEffect tapped() {
        return withInstructions(instructions.withTapped(true));
    }

    /** This effect, its tokens entering attacking, and tapped only if they are created tapped. */
    public CreateTokenEffect attacking() {
        return withInstructions(instructions.withAttacking(true));
    }

    /** This effect, its tokens entering tapped and attacking what their controller chooses (CR 508.4). */
    public CreateTokenEffect tappedAndAttacking() {
        return tapped().attacking();
    }

    /** This effect, its tokens entering attacking {@code player} ("that's attacking that player", CR 508.4). */
    public CreateTokenEffect attacking(PlayerSubject player) {
        return withInstructions(instructions.attacking(player));
    }

    /** This effect, each token entering with {@code count} +1/+1 counters. */
    public CreateTokenEffect withPlusOnePlusOneCounters(int count) {
        return withPlusOnePlusOneCounters(new Fixed(count));
    }

    /**
     * This effect, each token entering with {@code count} +1/+1 counters, counted before the token is created ("enters
     * with X +1/+1 counters on it", "incubate X", CR 701.53a).
     */
    public CreateTokenEffect withPlusOnePlusOneCounters(DynamicAmount count) {
        return withInstructions(instructions.withCounters(CounterType.PLUS_ONE_PLUS_ONE, count));
    }

    /** This effect, its tokens gaining {@code keywords} until end of turn ("they gain haste until end of turn"). */
    public CreateTokenEffect gainingUntilEndOfTurn(Keyword... keywords) {
        return withInstructions(instructions.gaining(Set.of(keywords), Duration.UNTIL_END_OF_TURN));
    }

    /** This effect, its tokens exiled at the beginning of the next end step. */
    public CreateTokenEffect exiledAtNextEndStep() {
        return withInstructions(instructions.withLater(DelayedPermanentActionKind.EXILE_AT_END_STEP));
    }

    /** This effect, its tokens exiled at end of combat. */
    public CreateTokenEffect exiledAtEndOfCombat() {
        return withInstructions(instructions.withLater(DelayedPermanentActionKind.EXILE_AT_END_OF_COMBAT));
    }

    @Override
    public PlayerSubject tokenController() {
        return controller;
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
        return profile.type();
    }

    /** Printed power when fixed; dynamic power/toughness ("an X/X token") reports 0 to the AI estimators. */
    @Override
    public int tokenPower() {
        return profile.fixedPower();
    }

    @Override
    public int tokenToughness() {
        return profile.fixedToughness();
    }

    /** 1/1 white Spirit creature tokens with flying. */
    public static CreateTokenEffect whiteSpirit(int amount) {
        return creature("Spirit", 1, 1, CardColor.WHITE, CardSubtype.SPIRIT).withAmount(amount)
                .withKeywords(Keyword.FLYING);
    }

    /** 1/1 blue Spirit creature tokens with flying. */
    public static CreateTokenEffect blueSpirit(int amount) {
        return creature("Spirit", 1, 1, CardColor.BLUE, CardSubtype.SPIRIT).withAmount(amount)
                .withKeywords(Keyword.FLYING);
    }

    /** 2/2 black Zombie creature tokens. */
    public static CreateTokenEffect blackZombie(int amount) {
        return creature("Zombie", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE).withAmount(amount);
    }

    /**
     * 2/2 black Zombie creature tokens with decayed (can't block; sacrifice at end of combat when it attacks).
     */
    public static CreateTokenEffect blackZombieWithDecayed(int amount) {
        return blackZombie(amount).withKeywords(Keyword.DECAYED)
                .withAbilities(List.of(StaticAbility.of(new CantBlockEffect())));
    }

    /** 1/1 white Soldier creature tokens. */
    public static CreateTokenEffect whiteSoldier(int amount) {
        return whiteSoldier(new Fixed(amount));
    }

    /** 1/1 white Soldier creature tokens with a count evaluated as the effect resolves. */
    public static CreateTokenEffect whiteSoldier(DynamicAmount amount) {
        return creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER).withAmount(amount);
    }

    /** 1/1 white Human Soldier creature tokens. */
    public static CreateTokenEffect whiteHumanSoldier(int amount) {
        return creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.HUMAN, CardSubtype.SOLDIER).withAmount(amount);
    }

    /** Powerstone tokens: colorless artifacts with "{T}: Add {C}. This mana can't be spent to cast a nonartifact spell." */
    public static CreateTokenEffect ofPowerstoneToken(DynamicAmount amount) {
        return artifact("Powerstone", CardSubtype.POWERSTONE).withAmount(amount).tapped()
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        true, null,
                        List.of(new AwardRestrictedManaEffect(ManaColor.COLORLESS, 1, new ManaRestriction.Powerstone())),
                        "{T}: Add {C}. This mana can't be spent to cast a nonartifact spell."
                )));
    }

    /** Treasure tokens: colorless artifacts with "{T}, Sacrifice this artifact: Add one mana of any color." */
    public static CreateTokenEffect ofTreasureToken(int amount) {
        return ofTreasureToken(new Fixed(amount));
    }

    /** Treasure tokens with a count evaluated as the effect resolves. */
    public static CreateTokenEffect ofTreasureToken(DynamicAmount amount) {
        return artifact("Treasure", CardSubtype.TREASURE).withAmount(amount)
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        true, null,
                        List.of(new SacrificeSelfCost(), new AwardAnyColorManaEffect()),
                        "{T}, Sacrifice this artifact: Add one mana of any color."
                )));
    }

    /** Heartwood tokens: red and green artifacts with "{T}: Add {R} or {G}." */
    public static CreateTokenEffect ofHeartwoodToken(int amount) {
        return noncreature(CardType.ARTIFACT, "Heartwood", List.of(CardColor.RED, CardColor.GREEN),
                CardSubtype.HEARTWOOD).withAmount(amount)
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        true, null,
                        List.of(new AwardManaOfColorsEffect(List.of(ManaColor.RED, ManaColor.GREEN))),
                        "{T}: Add {R} or {G}."
                )));
    }

    /** "Investigate" that many times (CR 701.16a): each creates a Clue token. */
    public static CreateTokenEffect investigate(int times) {
        return investigate(new Fixed(times));
    }

    /** "Investigate" that many times, counted as the effect resolves. */
    public static CreateTokenEffect investigate(DynamicAmount times) {
        return new CreateTokenEffect(times, ofClueToken(1).profile(), TokenInstructions.NONE, Subjects.you(), true,
                List.of());
    }

    /**
     * Clue tokens: colorless artifacts with "{2}, Sacrifice this token: Draw a card." For an effect that says to create
     * them; "investigate" is {@link #investigate(int)}.
     */
    public static CreateTokenEffect ofClueToken(int amount) {
        return ofClueToken(new Fixed(amount));
    }

    /** Clue tokens with a count evaluated as the effect resolves. */
    public static CreateTokenEffect ofClueToken(DynamicAmount amount) {
        return artifact("Clue", CardSubtype.CLUE).withAmount(amount)
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        false, "{2}",
                        List.of(new SacrificeSelfCost(), new DrawCardEffect()),
                        "{2}, Sacrifice this token: Draw a card."
                )));
    }

    /** Food tokens: colorless artifacts with "{2}, {T}, Sacrifice this token: You gain 3 life." */
    public static CreateTokenEffect ofFoodToken(int amount) {
        return artifact("Food", CardSubtype.FOOD).withAmount(amount)
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        true, "{2}",
                        List.of(new SacrificeSelfCost(), new GainLifeEffect(3)),
                        "{2}, {T}, Sacrifice this token: You gain 3 life."
                )));
    }

    /**
     * Blood tokens: colorless artifacts with "{1}, {T}, Discard a card, Sacrifice this token: Draw a card."
     */
    public static CreateTokenEffect ofBloodToken(int amount) {
        return ofBloodToken(new Fixed(amount));
    }

    /** Blood tokens with a count evaluated as the effect resolves. */
    public static CreateTokenEffect ofBloodToken(DynamicAmount amount) {
        return artifact("Blood", CardSubtype.BLOOD).withAmount(amount)
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        true, "{1}",
                        List.of(new DiscardCardTypeCost(null, null), new SacrificeSelfCost(), new DrawCardEffect()),
                        "{1}, {T}, Discard a card, Sacrifice this token: Draw a card."
                )));
    }

    /** Map tokens: colorless artifacts with a sorcery-speed ability to make a creature explore. */
    public static CreateTokenEffect ofMapToken(int amount) {
        return ofMapToken(new Fixed(amount));
    }

    /** Map tokens with a count evaluated as the effect resolves. */
    public static CreateTokenEffect ofMapToken(DynamicAmount amount) {
        return artifact("Map", CardSubtype.MAP).withAmount(amount)
                .withActivatedAbilities(List.of(new ActivatedAbility(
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
