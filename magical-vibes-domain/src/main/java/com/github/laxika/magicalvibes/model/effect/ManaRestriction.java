package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPaymentPredicate;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasExactlyNColorsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasNoAbilitiesPredicate;
import com.github.laxika.magicalvibes.model.filter.CardHasXInManaCostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsColorlessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;

/**
 * What produced mana may be spent on (CR 106.6), as cards such as {@link AwardRestrictedManaEffect} describe it.
 * Each {@link UnitRestriction} is carried by the mana units it restricts and says which payments they can pay
 * ({@link UnitRestriction#payments()}); a {@link SpellRestriction} is one judged by the spell's characteristics.
 * The engine's {@code ManaSpendRules} decides which restrictions a payment accepts. {@link ProducedByLifeLossAbility}
 * restricts nothing: it records the mana's source.
 */
public sealed interface ManaRestriction {

    /** Adds {@code amount} mana of {@code color} with this restriction to {@code pool}. */
    void applyTo(ManaPool pool, ManaColor color, int amount);

    /** Adds {@code amount} mana of {@code color} with this restriction, produced by a source with {@code provenance}. */
    default void applyTo(ManaPool pool, ManaColor color, int amount, ManaProvenance provenance) {
        applyTo(pool, color, amount);
    }

    default void applyTo(ManaPool pool, ManaColor color, int amount, CardSubtype sourceChosenSubtype) {
        applyTo(pool, color, amount);
    }

    /**
     * Adds {@code amount} mana of {@code color} produced by a source with {@code provenance} whose chosen
     * creature type is {@code sourceChosenSubtype} ({@code null} when it has none).
     */
    default void applyTo(ManaPool pool, ManaColor color, int amount, ManaProvenance provenance,
                         CardSubtype sourceChosenSubtype) {
        applyTo(pool, color, amount, sourceChosenSubtype);
    }

    /** Short human-readable description of the restriction, used in game log lines. */
    String description();

    /**
     * A restriction carried by the mana units it restricts: the mana can be spent only on the payments
     * {@link #payments()} accepts. The engine decides whether a payment is accepted; the pool only stores the units.
     */
    sealed interface UnitRestriction extends ManaRestriction {

        /** The payments this mana can be spent on. */
        ManaPaymentPredicate payments();

        /** The riders every unit of this mana carries. */
        default Set<ManaRider> riders() {
            return Set.of();
        }

        /**
         * Whether this mana pays only colored and {C} symbols, never generic mana: not {X}, the generic half of a
         * hybrid symbol, {S} or a legendary-source symbol (Jegantha, the Wellspring's rulings).
         */
        default boolean coloredSymbolsOnly() {
            return false;
        }

        /** The restriction the units carry; restrictions that differ only in their riders share it. */
        default UnitRestriction unitRestriction() {
            return this;
        }

        @Override
        default void applyTo(ManaPool pool, ManaColor color, int amount) {
            applyTo(pool, color, amount, ManaProvenance.NONE);
        }

        @Override
        default void applyTo(ManaPool pool, ManaColor color, int amount, ManaProvenance provenance) {
            pool.add(new ManaUnit(color, unitRestriction(), riders(), provenance, ManaExpiry.STEP), amount);
        }

        @Override
        default void applyTo(ManaPool pool, ManaColor color, int amount, CardSubtype sourceChosenSubtype) {
            applyTo(pool, color, amount, ManaProvenance.NONE);
        }

        @Override
        default void applyTo(ManaPool pool, ManaColor color, int amount, ManaProvenance provenance,
                             CardSubtype sourceChosenSubtype) {
            applyTo(pool, color, amount, provenance);
        }
    }

    /** A {@link UnitRestriction} whose mana can be spent only to cast a spell matching {@link #spellPredicate()}. */
    sealed interface SpellRestriction extends UnitRestriction {

        /** The spells this mana can be spent to cast. */
        CardPredicate spellPredicate();

        @Override
        default ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.Spells(spellPredicate());
        }

        @Override
        default SpellRestriction unitRestriction() {
            return this;
        }
    }

    /** "Spend this mana only to cast spells" (Leyline Immersion, lands tapped through Piracy). */
    record Spells() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.Spells(null);
        }

        @Override
        public String description() {
            return "spells only";
        }
    }

    /** "Spend this mana only to cast your commander" (Jeweled Lotus). */
    record CommanderSpells() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.CommanderSpells();
        }

        @Override
        public String description() {
            return "your commander only";
        }
    }

    /**
     * Mana spendable only to cast spells of one of the given card types: instants and sorceries (Vodalian Arcanist),
     * creatures and artifacts (Geosurge).
     */
    record SpellTypes(Set<CardType> allowedSpellTypes) implements SpellRestriction {
        public SpellTypes {
            allowedSpellTypes = Set.copyOf(allowedSpellTypes);
        }

        @Override
        public CardPredicate spellPredicate() {
            return new CardAnyOfPredicate(allowedSpellTypes.stream()
                    .sorted()
                    .<CardPredicate>map(CardTypePredicate::new)
                    .toList());
        }

        @Override
        public String description() {
            return allowedSpellTypes + " spells only";
        }
    }

    /** Mana spendable only to cast instant or sorcery spells or to gain a Class level (Sorcerer Class). */
    record InstantSorceryOrClassLevel() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(
                    new SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY)).payments(),
                    new ManaPaymentPredicate.Abilities(ManaPaidFor.AbilityKind.CLASS_LEVEL, null)));
        }

        @Override
        public String description() {
            return "instant or sorcery spells or Class levels only";
        }
    }

    /** Mana spendable only to cast noncreature spells (Narset of the Ancient Way). */
    record NoncreatureSpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardNotPredicate(new CardTypePredicate(CardType.CREATURE));
        }

        @Override
        public String description() {
            return "noncreature spells only";
        }
    }

    /** Mana spendable only to cast spells with exactly three colors (Meeting of the Five). */
    record ExactlyThreeColorSpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardHasExactlyNColorsPredicate(3);
        }

        @Override
        public String description() {
            return "spells with exactly three colors only";
        }
    }

    /** Mana spendable only to cast multicolored spells. */
    record MulticoloredSpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardIsMulticoloredPredicate();
        }

        @Override
        public String description() {
            return "multicolored spells only";
        }
    }

    /**
     * Mana spendable only to cast monocolored spells of {@code color}, the color of the mana (Throne of Eldraine). Its
     * producer names no color; each unit added carries the restriction for its own color, and colorless mana, which
     * has none, can't be spent on any spell.
     */
    record MonocoloredSpells(CardColor color) implements SpellRestriction {
        /** The restriction a producer names, which takes its color from the mana it is put on. */
        public MonocoloredSpells() {
            this(null);
        }

        @Override
        public CardPredicate spellPredicate() {
            return color == null ? new CardNotPredicate(new CardTruePredicate())
                    : new CardAllOfPredicate(List.of(new CardHasExactlyNColorsPredicate(1),
                    new CardColorPredicate(color)));
        }

        @Override
        public void applyTo(ManaPool pool, ManaColor manaColor, int amount, ManaProvenance provenance) {
            CardColor unitColor = manaColor == ManaColor.COLORLESS ? null : CardColor.valueOf(manaColor.name());
            pool.add(new ManaUnit(manaColor, new MonocoloredSpells(unitColor), riders(), provenance,
                    ManaExpiry.STEP), amount);
        }

        @Override
        public String description() {
            return "monocolored spells of this color only";
        }
    }

    /** Mana spendable only to cast creature spells (Ancient Ziggurat, the Villages). */
    record CreatureSpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardTypePredicate(CardType.CREATURE);
        }

        @Override
        public String description() {
            return "creature spells only";
        }
    }

    /**
     * Mana spendable only to cast creature spells with no abilities (Jasmine Boreal of the Seven). An ability an
     * effect gives the spell counts.
     */
    record CreatureSpellsWithoutAbilities() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE),
                    new CardHasNoAbilitiesPredicate()));
        }

        @Override
        public String description() {
            return "creature spells with no abilities only";
        }
    }

    /** Mana spendable only to cast blue creature spells (Oyaminartok, Polar Werebear). */
    record BlueCreatureSpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE),
                    new CardColorPredicate(CardColor.BLUE)));
        }

        @Override
        public String description() {
            return "blue creature spells only";
        }
    }

    /** Mana spendable only to cast creature or enchantment spells. */
    record CreatureOrEnchantmentSpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new SpellTypes(Set.of(CardType.CREATURE, CardType.ENCHANTMENT)).spellPredicate();
        }

        @Override
        public String description() {
            return "creature or enchantment spells only";
        }
    }

    /**
     * Mana spendable only to activate abilities of creatures (Tazri, Stalwart Survivor), or of creature sources, creature
     * cards in any zone included, when {@code creatureSources} (Shang-Chi, Master of Kung Fu; CR 109.2).
     */
    record CreatureAbilities(boolean creatureSources) implements UnitRestriction {
        public CreatureAbilities() {
            this(false);
        }

        @Override
        public ManaPaymentPredicate payments() {
            return creatureSources ? new ManaPaymentPredicate.SourceAbilities(new PermanentIsCreaturePredicate(),
                    new CardTypePredicate(CardType.CREATURE))
                    : new ManaPaymentPredicate.Abilities(null, new PermanentIsCreaturePredicate());
        }

        @Override
        public String description() {
            return "creature abilities only";
        }
    }

    /** Mana spendable only to cast spells with mana value 4 or greater, X counted on the stack. */
    record ManaValueAtLeastFourSpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardMinManaValuePredicate(4, true);
        }

        @Override
        public String description() {
            return "spells with mana value 4 or greater only";
        }
    }

    /** Mana spendable only to cast creature spells with mana value 4 or greater or with {X} in their mana costs. */
    record CreatureSpellsManaValueAtLeastFourOrX() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE),
                    new CardAnyOfPredicate(List.of(new CardMinManaValuePredicate(4, true),
                            new CardHasXInManaCostPredicate()))));
        }

        @Override
        public String description() {
            return "creature spells with mana value 4 or greater or {X} in their mana costs only";
        }
    }

    /**
     * Ordinary mana, spendable on anything, that is tagged as produced by an ability that caused you to lose
     * life. Only a graveyard permission that demands such mana (Yawgmoth's Day Planner) looks at the tag.
     */
    record ProducedByLifeLossAbility() implements ManaRestriction {
        @Override
        public void applyTo(ManaPool pool, ManaColor color, int amount) {
            applyTo(pool, color, amount, ManaProvenance.NONE);
        }

        @Override
        public void applyTo(ManaPool pool, ManaColor color, int amount, ManaProvenance provenance) {
            pool.add(color, amount, provenance.with(ManaSourceTrait.LIFE_LOSS_ABILITY));
        }

        @Override
        public String description() {
            return "from an ability that caused life loss";
        }
    }

    /** Mana spendable only to cast spells from the controller's graveyard (Lord of the Forsaken, Rootcoil Creeper). */
    record GraveyardSpells() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.SpellsCastFrom(Zone.GRAVEYARD, true);
        }

        @Override
        public String description() {
            return "graveyard spells only";
        }
    }

    /** Mana spendable only to cast instant/sorcery spells or spells with one of the given subtypes (Séance Board). */
    record InstantSorceryOrSubtypes(Set<CardSubtype> subtypes) implements SpellRestriction {
        public InstantSorceryOrSubtypes {
            subtypes = Set.copyOf(subtypes);
        }

        @Override
        public CardPredicate spellPredicate() {
            List<CardPredicate> options = new ArrayList<>(List.of(new CardTypePredicate(CardType.INSTANT),
                    new CardTypePredicate(CardType.SORCERY)));
            subtypes.stream().sorted().map(CardSubtypePredicate::new).forEach(options::add);
            return new CardAnyOfPredicate(options);
        }

        @Override
        public String description() {
            return "instant, sorcery, or " + subtypes + " spells only";
        }
    }

    /**
     * Mana that can't be spent to cast spells from the controller's hand; any other payment may use it (Karolina
     * Dean, Archaeomancer's Spade).
     */
    record NonHandSpells() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.Not(new ManaPaymentPredicate.SpellsCastFrom(Zone.HAND, true));
        }

        @Override
        public String description() {
            return "can't cast spells from hand";
        }
    }

    /** Mana spendable only to cast spells from anywhere other than the controller's hand (Mm'menon, the Right Hand). */
    record NonHandSpellsOnly() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AllOf(List.of(new ManaPaymentPredicate.Spells(null),
                    new NonHandSpells().payments()));
        }

        @Override
        public String description() {
            return "spells cast from outside hand only";
        }
    }

    /** Mana spendable only to cast spells the controller doesn't own (Thieving Varmint). */
    record NonOwnedSpells() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AllOf(List.of(new ManaPaymentPredicate.Spells(null),
                    new ManaPaymentPredicate.Not(new ManaPaymentPredicate.OwnedSpells())));
        }

        @Override
        public String description() {
            return "spells you don't own only";
        }
    }

    /** Mana spendable only to foretell a card or cast an instant or sorcery spell (Karfell Harbinger). */
    record ForetellOrInstantSorcery() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new ManaPaymentPredicate.Foretelling(),
                    new SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY)).payments()));
        }

        @Override
        public String description() {
            return "foretell or instant/sorcery spells only";
        }
    }

    /** Mana spendable only to pay a disturb cost or cast an instant or sorcery spell (Unblinking Observer). */
    record DisturbOrInstantSorcery() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new ManaPaymentPredicate.DisturbSpells(),
                    new SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY)).payments()));
        }

        @Override
        public String description() {
            return "disturb or instant/sorcery spells only";
        }
    }

    /** Mana spendable only to foretell cards or cast spells that have foretell (Niko Defies Destiny). */
    record ForetellSpells() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new ManaPaymentPredicate.Foretelling(),
                    new ManaPaymentPredicate.ForetellSpells()));
        }

        @Override
        public String description() {
            return "foretell cards or spells with foretell only";
        }
    }

    /** Mana spendable only to cast spells with flashback from a graveyard (Altar of the Lost). */
    record FlashbackSpellsFromGraveyard() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AllOf(List.of(
                    new ManaPaymentPredicate.SpellsCastFrom(Zone.GRAVEYARD, false),
                    new ManaPaymentPredicate.FlashbackSpells()));
        }

        @Override
        public String description() {
            return "flashback spells from a graveyard only";
        }
    }

    /** Mana spendable only to cast spells from exile (Interdimensional Web Watch). */
    record ExiledSpells() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.SpellsCastFrom(Zone.EXILE, false);
        }

        @Override
        public String description() {
            return "spells from exile only";
        }
    }

    /** Mana spendable only to cast the exiled card {@code cardId} (Ice Cauldron). */
    record ExiledCardSpell(UUID cardId) implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AllOf(List.of(
                    new ManaPaymentPredicate.SpellsCastFrom(Zone.EXILE, false),
                    new ManaPaymentPredicate.CardSpell(cardId)));
        }

        @Override
        public String description() {
            return "the exiled card only";
        }
    }

    /** Mana spendable only to cast spells that aren't from the controller's starting deck (The Mystical Archive). */
    record NonStartingDeckSpells() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AllOf(List.of(new ManaPaymentPredicate.Spells(null),
                    new ManaPaymentPredicate.Not(new ManaPaymentPredicate.StartingDeckSpells())));
        }

        @Override
        public String description() {
            return "spells not from your starting deck only";
        }
    }

    /**
     * Mana spendable only to cast artifact spells or activate abilities of artifacts (Grand Architect, Slobad), or of
     * artifact sources when {@code artifactSources} (Oaken Siren, Cargo Ship: an artifact card in a hand or graveyard
     * too, per their rulings; CR 109.2).
     */
    record ArtifactSpells(boolean artifactSources) implements UnitRestriction {
        public ArtifactSpells() {
            this(false);
        }

        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new ArtifactSpellsOnly().payments(),
                    new ArtifactAbilities(artifactSources).payments()));
        }

        @Override
        public String description() {
            return "artifact spells or artifact abilities only";
        }
    }

    /** Mana spendable only to cast artifact spells (Mishra's Workshop, Castle Doom). */
    record ArtifactSpellsOnly() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardTypePredicate(CardType.ARTIFACT);
        }

        @Override
        public String description() {
            return "artifact spells only";
        }
    }

    /**
     * Mana spendable only to cast artifact spells or activate any ability (Guidelight Optimizer, whose rulings allow
     * any activated ability, not only an artifact's).
     */
    record ArtifactSpellsOrAbilities() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new ArtifactSpellsOnly().payments(),
                    new ManaPaymentPredicate.Abilities(null, null)));
        }

        @Override
        public String description() {
            return "artifact spells or abilities only";
        }
    }

    /**
     * Mana that can't be spent to cast a nonartifact spell (Hydraulic Helper). Broader than
     * {@link ArtifactSpellsOrAbilities}: besides artifact spells and abilities, it can pay special actions and costs
     * paid while a spell or ability resolves, such as a ward cost (Karn, Legacy Reforged's rulings).
     */
    record NonartifactSpellsProhibited() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.Not(new ManaPaymentPredicate.Spells(
                    new CardNotPredicate(new CardTypePredicate(CardType.ARTIFACT))));
        }

        @Override
        public String description() {
            return "nonartifact spells prohibited";
        }
    }

    /**
     * Mana spendable only to activate abilities of artifacts (Soldevi Machinist), or of artifact sources when
     * {@code artifactSources} (Steelswarm Operator: an artifact card in a hand or graveyard too, per its rulings;
     * CR 109.2). Narrower than {@link ArtifactSpells}: it can't pay for artifact spells.
     */
    record ArtifactAbilities(boolean artifactSources) implements UnitRestriction {
        public ArtifactAbilities() {
            this(false);
        }

        @Override
        public ManaPaymentPredicate payments() {
            return artifactSources ? new ManaPaymentPredicate.SourceAbilities(new PermanentIsArtifactPredicate(),
                    new CardTypePredicate(CardType.ARTIFACT))
                    : new ManaPaymentPredicate.Abilities(null, new PermanentIsArtifactPredicate());
        }

        @Override
        public String description() {
            return "artifact abilities only";
        }
    }

    /**
     * Mana spendable only to cast creature spells or activate abilities of creatures (Lukka, Bound to Ruin), or of
     * creature sources when {@code creatureSources} (Gwenna, Eyes of Gaea; CR 109.2).
     */
    record CreatureSpellsOrAbilities(boolean creatureSources) implements UnitRestriction {
        public CreatureSpellsOrAbilities() {
            this(false);
        }

        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new CreatureSpells().payments(),
                    new CreatureAbilities(creatureSources).payments()));
        }

        @Override
        public String description() {
            return "creature spells or creature abilities only";
        }
    }

    /**
     * Mana spendable only to cast spells with one of {@code subtypes} or to activate abilities of permanents with one
     * of them (Smokebraider: "abilities of Elementals"), or, when {@code anyZoneSources}, of sources with one of them in
     * any zone, cards in hand or a graveyard included (Ixalli's Lorekeeper: "an ability of a Dinosaur source"; CR
     * 109.2). {@link CardSubtype#OUTLAW} stands for the five outlaw types and {@link CardSubtype#ASSASSIN_OR_FREERUNNING}
     * for Assassin spells, spells with freerunning and Assassin sources (Brotherhood Headquarters).
     */
    record SubtypeSpellsOrAbilities(Set<CardSubtype> subtypes, boolean anyZoneSources) implements UnitRestriction {
        public SubtypeSpellsOrAbilities {
            subtypes = Set.copyOf(subtypes);
        }

        /** Spells of {@code subtype} or abilities of permanents of {@code subtype}. */
        public SubtypeSpellsOrAbilities(CardSubtype subtype) {
            this(Set.of(subtype), false);
        }

        /** Spells of {@code subtype} or abilities of {@code subtype} sources, in any zone when {@code anyZoneSources}. */
        public SubtypeSpellsOrAbilities(CardSubtype subtype, boolean anyZoneSources) {
            this(Set.of(subtype), anyZoneSources);
        }

        @Override
        public ManaPaymentPredicate payments() {
            PermanentPredicate permanents = new PermanentAnyOfPredicate(sourceSubtypes(subtypes).stream()
                    .<PermanentPredicate>map(PermanentHasSubtypePredicate::new)
                    .toList());
            ManaPaymentPredicate abilities = anyZoneSources
                    ? new ManaPaymentPredicate.SourceAbilities(permanents, new CardAnyOfPredicate(
                    sourceSubtypes(subtypes).stream().<CardPredicate>map(CardSubtypePredicate::new).toList()))
                    : new ManaPaymentPredicate.Abilities(null, permanents);
            return new ManaPaymentPredicate.AnyOf(List.of(
                    new ManaPaymentPredicate.Spells(spellSubtypes(subtypes)), abilities));
        }

        @Override
        public String description() {
            return subtypes.stream().map(CardSubtype::getDisplayName).sorted().collect(Collectors.joining("/"))
                    + " spells or abilities only";
        }
    }

    /** "Spend this mana only to cast an Equipment spell or activate an equip ability" (Freya Crescent). */
    record EquipmentSpellsOrEquipAbilities() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(
                    new ManaPaymentPredicate.Spells(new CardSubtypePredicate(CardSubtype.EQUIPMENT)),
                    new ManaPaymentPredicate.Abilities(ManaPaidFor.AbilityKind.EQUIP, null)));
        }

        @Override
        public String description() {
            return "Equipment spells or equip abilities only";
        }
    }

    /**
     * Mana spendable only to cast creature spells of {@code subtype} or to activate abilities of creature sources of
     * {@code subtype}, creature cards in any zone included (Secluded Courtyard; CR 109.2).
     */
    record SubtypeCreatureSourceSpellsOrAbilities(CardSubtype subtype) implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(
                    new ManaPaymentPredicate.Spells(new SubtypeCreatureSpells(subtype).spellPredicate()),
                    new ManaPaymentPredicate.SourceAbilities(
                            new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                                    new PermanentHasSubtypePredicate(subtype))),
                            new SubtypeCreatureSpells(subtype).spellPredicate())));
        }

        @Override
        public String description() {
            return subtype + " creature spells or abilities of " + subtype + " creature sources only";
        }
    }

    /** A spell with one of {@code subtypes}, the outlaw and Assassin-or-freerunning stand-ins expanded. */
    private static CardPredicate spellSubtypes(Set<CardSubtype> subtypes) {
        List<CardPredicate> options = new ArrayList<>();
        for (CardSubtype subtype : subtypes.stream().sorted().toList()) {
            if (subtype == CardSubtype.ASSASSIN_OR_FREERUNNING) {
                options.add(new CardSubtypePredicate(CardSubtype.ASSASSIN));
                options.add(new CardKeywordPredicate(Keyword.FREERUNNING));
            } else {
                sourceSubtypes(Set.of(subtype)).forEach(type -> options.add(new CardSubtypePredicate(type)));
            }
        }
        return new CardAnyOfPredicate(options);
    }

    /** The subtypes an ability's source may have, the outlaw and Assassin-or-freerunning stand-ins expanded. */
    private static List<CardSubtype> sourceSubtypes(Set<CardSubtype> subtypes) {
        List<CardSubtype> types = new ArrayList<>();
        for (CardSubtype subtype : subtypes.stream().sorted().toList()) {
            switch (subtype) {
                case OUTLAW -> types.addAll(List.of(CardSubtype.ASSASSIN, CardSubtype.MERCENARY, CardSubtype.PIRATE,
                        CardSubtype.ROGUE, CardSubtype.WARLOCK));
                case ASSASSIN_OR_FREERUNNING -> types.add(CardSubtype.ASSASSIN);
                default -> types.add(subtype);
            }
        }
        return types;
    }

    /** "Spend this mana only to activate abilities" (Cryptic Trilobite). */
    record Abilities() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.Abilities(null, null);
        }

        @Override
        public String description() {
            return "abilities only";
        }
    }

    /**
     * "This mana can't be spent to cast spells" (Thran Turbine). Broader than {@link Abilities}:
     * besides abilities, it can pay special actions such as foretelling a card.
     */
    record SpellsProhibited() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.Not(new ManaPaymentPredicate.Spells(null));
        }

        @Override
        public String description() {
            return "spells prohibited";
        }
    }

    /** Mana spendable only to activate Power-up abilities (Quinjet Technician). */
    record PowerUpAbilities() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.Abilities(ManaPaidFor.AbilityKind.POWER_UP, null);
        }

        @Override
        public String description() {
            return "Power-up abilities only";
        }
    }

    /**
     * Mana spendable only to activate abilities of land sources (Sunken Citadel, Eumidian Lifeseed): a land card in any
     * zone is a land source, so a cycling land in hand qualifies (CR 109.2; Sunken Citadel's ruling).
     */
    record LandAbilities() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.SourceAbilities(new PermanentIsLandPredicate(),
                    new CardTypePredicate(CardType.LAND));
        }

        @Override
        public String description() {
            return "land abilities only";
        }
    }

    /**
     * Mana that can't be spent to cast nonartifact spells (Powerstone tokens, The Mightstone and Weakstone), which
     * lasts until end of turn when {@code persistsUntilEndOfTurn} (Karn, Legacy Reforged). Its units carry
     * {@link NonartifactSpellsProhibited}; how long they last is their expiry.
     */
    record Powerstone(boolean persistsUntilEndOfTurn) implements UnitRestriction {
        public Powerstone() {
            this(false);
        }

        @Override
        public ManaPaymentPredicate payments() {
            return new NonartifactSpellsProhibited().payments();
        }

        @Override
        public UnitRestriction unitRestriction() {
            return new NonartifactSpellsProhibited();
        }

        @Override
        public void applyTo(ManaPool pool, ManaColor color, int amount, ManaProvenance provenance) {
            pool.add(new ManaUnit(color, unitRestriction(), riders(), provenance,
                    persistsUntilEndOfTurn ? ManaExpiry.END_OF_TURN : ManaExpiry.STEP), amount);
        }

        @Override
        public String description() {
            return "nonartifact spells prohibited";
        }
    }

    /**
     * Mana spendable only to cast legendary spells â€” any spell with the legendary supertype
     * (Untaidake, the Cloud Keeper; Plaza of Heroes). Spell-only: it cannot pay activation costs.
     */
    record LegendarySpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardSupertypePredicate(CardSupertype.LEGENDARY);
        }

        @Override
        public String description() {
            return "legendary spells only";
        }
    }

    /**
     * Mana spendable only to cast legendary spells, and the spell it pays for can't be countered
     * (Delighted Halfling).
     */
    record LegendarySpellsUncounterable() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new LegendarySpells().spellPredicate();
        }

        @Override
        public Set<ManaRider> riders() {
            return Set.of(new ManaRider.CantBeCountered(false));
        }

        @Override
        public SpellRestriction unitRestriction() {
            return new LegendarySpells();
        }

        @Override
        public String description() {
            return "legendary spells only, and that spell can't be countered";
        }
    }

    /** Mana spendable only to cast spells with one of the given subtypes (Master of Dark Rites, Sliver Hive). */
    record SubtypeSpellOnly(Set<CardSubtype> subtypes) implements SpellRestriction {
        public SubtypeSpellOnly {
            subtypes = Set.copyOf(subtypes);
        }

        @Override
        public CardPredicate spellPredicate() {
            return spellSubtypes(subtypes);
        }

        @Override
        public String description() {
            return subtypes + " spells only";
        }
    }

    /**
     * Mana spendable only to cast colorless spells of {@code subtype} or to activate abilities of colorless permanents
     * of {@code subtype} (Eldrazi Temple), not of such cards in other zones (its ruling).
     */
    record ColorlessSubtypeSpellsOrAbilities(CardSubtype subtype) implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(
                    new ManaPaymentPredicate.Spells(new CardAllOfPredicate(List.of(new CardIsColorlessPredicate(),
                            new CardSubtypePredicate(subtype)))),
                    new ManaPaymentPredicate.Abilities(null, new PermanentAllOfPredicate(List.of(
                            new PermanentIsColorlessPredicate(), new PermanentHasSubtypePredicate(subtype))))));
        }

        @Override
        public String description() {
            return "colorless " + subtype + " spells or abilities only";
        }
    }

    /** Mana spendable only to cast spells with devoid. */
    record DevoidSpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardKeywordPredicate(Keyword.DEVOID);
        }

        @Override
        public String description() {
            return "spells with devoid only";
        }
    }

    /**
     * Mana spendable only to cast colorless spells, activate abilities of colorless permanents, or pay costs
     * containing {C} (Cultivator Drone). The last is judged by the cost being paid, any cost with a {C} symbol.
     */
    record ColorlessSpellsOrPermanentAbilities() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new ColorlessSpells().payments(),
                    new ManaPaymentPredicate.Abilities(null, new PermanentIsColorlessPredicate())));
        }

        @Override
        public String description() {
            return "colorless spells, colorless permanent abilities, or costs containing {C} only";
        }
    }

    /** Mana spendable only to cast colorless spells (Shrine of the Forsaken Gods). */
    record ColorlessSpells() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardIsColorlessPredicate();
        }

        @Override
        public String description() {
            return "colorless spells only";
        }
    }

    /**
     * Mana spendable only to cast creature spells of the given subtype (Gnarlroot Trapper: "Add
     * {G}. Spend this mana only to cast an Elf creature spell."), also made by
     * {@link AwardAnyColorChosenSubtypeCreatureManaEffect}. Unlike {@link SubtypeSpellsOrAbilities}, it can't pay for
     * noncreature spells of that subtype or for activated abilities.
     */
    record SubtypeCreatureSpells(CardSubtype subtype) implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE),
                    new CardSubtypePredicate(subtype)));
        }

        @Override
        public String description() {
            return subtype + " creature spells only";
        }
    }

    /**
     * Mana spendable only to cast a creature spell of {@code subtype} or a legendary creature spell (The Ringhart
     * Crest). A {@code null} subtype is the type chosen for the mana's source, which the mana takes as it is added;
     * mana from a source with no chosen type can be spent only on legendary creature spells.
     */
    record SubtypeOrLegendaryCreatureSpells(CardSubtype subtype) implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            CardPredicate legendary = new CardSupertypePredicate(CardSupertype.LEGENDARY);
            return new CardAllOfPredicate(List.of(new CardTypePredicate(CardType.CREATURE), subtype == null ? legendary
                    : new CardAnyOfPredicate(List.of(new CardSubtypePredicate(subtype), legendary))));
        }

        @Override
        public void applyTo(ManaPool pool, ManaColor color, int amount, CardSubtype sourceChosenSubtype) {
            applyTo(pool, color, amount, ManaProvenance.NONE, sourceChosenSubtype);
        }

        @Override
        public void applyTo(ManaPool pool, ManaColor color, int amount, ManaProvenance provenance,
                            CardSubtype sourceChosenSubtype) {
            CardSubtype effectiveSubtype = subtype != null ? subtype : sourceChosenSubtype;
            pool.add(new ManaUnit(color, new SubtypeOrLegendaryCreatureSpells(effectiveSubtype), riders(), provenance,
                    ManaExpiry.STEP), amount);
        }

        @Override
        public String description() {
            return (subtype == null ? "chosen creature type" : subtype) + " or legendary creature spells only";
        }
    }

    /**
     * Mana spendable only to cast spells with {@code spellSubtype} or planeswalker spells of {@code planeswalkerSubtype}
     * (Chandra's Embercat: "an Elemental spell or a Chandra planeswalker spell"); with neither, any planeswalker spell
     * (Gideon's Memorial).
     */
    record SubtypeOrPlaneswalkerSpells(CardSubtype spellSubtype, CardSubtype planeswalkerSubtype)
            implements SpellRestriction {
        /** Mana spendable only to cast planeswalker spells. */
        public SubtypeOrPlaneswalkerSpells() {
            this(null, null);
        }

        @Override
        public CardPredicate spellPredicate() {
            List<CardPredicate> options = new ArrayList<>();
            if (spellSubtype != null) {
                options.add(new CardSubtypePredicate(spellSubtype));
            }
            CardPredicate planeswalker = new CardTypePredicate(CardType.PLANESWALKER);
            options.add(planeswalkerSubtype == null ? planeswalker
                    : new CardAllOfPredicate(List.of(planeswalker, new CardSubtypePredicate(planeswalkerSubtype))));
            return new CardAnyOfPredicate(options);
        }

        @Override
        public String description() {
            if (spellSubtype == null && planeswalkerSubtype == null) {
                return "planeswalker spells only";
            }
            return spellSubtype + " or " + planeswalkerSubtype + " planeswalker spells only";
        }
    }

    /** Mana spendable only on costs that contain {X}, on any part of such a cost (Rosheen Meanderer). */
    record XCosts() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.CostsWithX();
        }

        @Override
        public String description() {
            return "costs that contain {X} only";
        }
    }

    /** Mana spendable only to cast spells with {X} in their mana costs (Anina, Natural Parallelist). */
    record XSpellCosts() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardHasXInManaCostPredicate();
        }

        @Override
        public String description() {
            return "spells with {X} in their mana costs only";
        }
    }

    /** Mana spendable only to cast spells with mana value 5 or greater or with {X} in their mana costs (Troyan). */
    record ManaValueAtLeastFiveOrXCosts() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardAnyOfPredicate(List.of(new CardMinManaValuePredicate(5, true),
                    new CardHasXInManaCostPredicate()));
        }

        @Override
        public String description() {
            return "spells with mana value 5 or greater or {X} in their costs only";
        }
    }

    /** Mana spendable only to cast kicked spells (Elfhame Druid). */
    record KickedCosts() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.KickedSpells();
        }

        @Override
        public String description() {
            return "kicked spells only";
        }
    }

    /** Mana spendable only to cast an instant or sorcery spell or a kicked spell (Volshe Tideturner). */
    record KickedOrInstantSorceryCosts() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new ManaPaymentPredicate.KickedSpells(),
                    new ManaPaymentPredicate.Spells(new CardAnyOfPredicate(List.of(
                            new CardTypePredicate(CardType.INSTANT), new CardTypePredicate(CardType.SORCERY))))));
        }

        @Override
        public String description() {
            return "instant or sorcery spells or kicked spells only";
        }
    }

    /** Mana spendable only to pay cumulative upkeep costs (Adarkar Unicorn, Snowfall). */
    record CumulativeUpkeepCosts() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.CumulativeUpkeepCosts();
        }

        @Override
        public String description() {
            return "cumulative upkeep costs only";
        }
    }

    /**
     * "Spend this mana only to cast a face-down creature spell, pay a mana cost to turn a manifested creature face
     * up, or pay a morph cost" (Qarsi Deceiver): not a disguise cost, nor a cloaked creature's mana cost.
     */
    record FaceDownSpellsOrTurnFaceUp() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new ManaPaymentPredicate.FaceDownSpells(),
                    new ManaPaymentPredicate.TurnFaceUp(Set.of(ManaPaidFor.FaceUpCost.MORPH,
                            ManaPaidFor.FaceUpCost.MANIFESTED_MANA_COST), null)));
        }

        @Override
        public String description() {
            return "face-down spells or turning creatures face up only";
        }
    }

    /**
     * "Spend this mana only to cast face-down spells or to turn creatures face up" (Tin Street Gossip), whichever way
     * they were turned face down (morph, disguise, manifest, cloak).
     */
    record FaceDownSpellsOrTurnCreaturesFaceUp() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(new ManaPaymentPredicate.FaceDownSpells(),
                    new ManaPaymentPredicate.TurnFaceUp(null, new PermanentIsCreaturePredicate())));
        }

        @Override
        public String description() {
            return "face-down spells or turning creatures face up only";
        }
    }

    /** Mana spendable only to cast colored spells whose mana cost does not contain {X} (Titans' Nest). */
    record ColoredSpellsWithoutX() implements SpellRestriction {
        @Override
        public CardPredicate spellPredicate() {
            return new CardAllOfPredicate(List.of(new CardNotPredicate(new CardIsColorlessPredicate()),
                    new CardNotPredicate(new CardHasXInManaCostPredicate())));
        }

        @Override
        public String description() {
            return "colored spells without {X} only";
        }
    }

    /**
     * Mana that can't be spent to pay generic mana costs (Jegantha, the Wellspring): it may pay for anything, but only
     * its colored and {C} symbols ({@link #coloredSymbolsOnly()}).
     */
    record ColoredCosts() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AllPayments();
        }

        @Override
        public boolean coloredSymbolsOnly() {
            return true;
        }

        @Override
        public String description() {
            return "colored costs only";
        }
    }

    /**
     * "Spend this mana only to cast an enchantment spell, unlock a door, or turn a permanent face up" (Creeping
     * Peeper).
     */
    record EnchantmentOrRoomUnlockOrTurnFaceUp() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(
                    new ManaPaymentPredicate.Spells(new CardTypePredicate(CardType.ENCHANTMENT)),
                    new ManaPaymentPredicate.UnlockDoors(),
                    new ManaPaymentPredicate.TurnFaceUp(null, null)));
        }

        @Override
        public String description() {
            return "enchantment spells, unlocking a Room door, or turning a permanent face up only";
        }
    }

    /** "Spend this mana only to cast Room spells and unlock doors" (Smoky Lounge). */
    record RoomSpellsOrUnlocks() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.AnyOf(List.of(
                    new ManaPaymentPredicate.Spells(new CardSubtypePredicate(CardSubtype.ROOM)),
                    new ManaPaymentPredicate.UnlockDoors()));
        }

        @Override
        public String description() {
            return "Room spells or unlocking Room doors only";
        }
    }

    /** "Spend this mana only to turn permanents face up" (Overgrown Zealot). */
    record TurnPermanentsFaceUp() implements UnitRestriction {
        @Override
        public ManaPaymentPredicate payments() {
            return new ManaPaymentPredicate.TurnFaceUp(null, null);
        }

        @Override
        public String description() {
            return "turning permanents face up only";
        }
    }
}
