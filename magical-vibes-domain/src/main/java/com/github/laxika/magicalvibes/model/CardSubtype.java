package com.github.laxika.magicalvibes.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@RequiredArgsConstructor
public enum CardSubtype {

    FRACTAL("Fractal"),
    FOREST("Forest"),
    MOUNTAIN("Mountain"),
    ISLAND("Island"),
    PLAINS("Plains"),
    SWAMP("Swamp"),
    CLOUD("Cloud"),
    DESERT("Desert"),
    CAVE("Cave"),
    LAIR("Lair"),
    URZAS("Urza's"),
    ULAMOGS("Ulamog's"),
    MINE("Mine"),
    POWER_PLANT("Power-Plant"),
    TOWER("Tower"),
    ANGEL("Angel"),
    ARCHON("Archon"),
    ARMORED("Armored"),
    AETHERBORN("Aetherborn"),
    ALIEN("Alien"),
    ANTELOPE("Antelope"),
    ASTARTES("Astartes"),
    AUROCHS("Aurochs"),
    APE("Ape"),
    MONKEY("Monkey"),
    MOUSE("Mouse"),
    ATOG("Atog"),
    ARCHER("Archer"),
    ARTIFICER("Artificer"),
    ADVISOR("Advisor"),
    ASSASSIN("Assassin"),
    ATHLETE("Athlete"),
    ASSASSIN_OR_FREERUNNING("Assassin or Freerunning"),
    OUTLAW("Outlaw"),
    WALL("Wall"),
    BARD("Bard"),
    BARBARIAN("Barbarian"),
    BEAR("Bear"),
    BEHOLDER("Beholder"),
    BERSERKER("Berserker"),
    BADGER("Badger"),
    BALLOON("Balloon"),
    BAT("Bat"),
    BASILISK("Basilisk"),
    BOAR("Boar"),
    RHINO("Rhino"),
    REFLECTION("Reflection"),
    ELF("Elf"),
    ELK("Elk"),
    SHAMAN("Shaman"),
    SIEGE("Siege"),
    DRUID("Druid"),
    DRYAD("Dryad"),
    DWARF("Dwarf"),
    RANGER("Ranger"),
    SPIDER("Spider"),
    SPUZZEM("Spuzzem"),
    SYMBIOTE("Symbiote"),
    GAMMA("Gamma"),
    VILLAIN("Villain"),
    SPIKE("Spike"),
    BEAST("Beast"),
    HUMAN("Human"),
    KREE("Kree"),
    HERO("Hero"),
    CLERIC("Cleric"),
    TIEFLING("Tiefling"),
    HALFLING("Halfling"),
    HALF("Half"),
    CLOWN("Clown"),
    BIRD("Bird"),
    BISON("Bison"),
    CAT("Cat"),
    CAMARID("Camarid"),
    HOMARID("Homarid"),
    CEPHALID("Cephalid"),
    NAUTILID("Nautilid"),
    NAGA("Naga"),
    CENTAUR("Centaur"),
    SOLDIER("Soldier"),
    SERVO("Servo"),
    REBEL("Rebel"),
    KNIGHT("Knight"),
    SPIRIT("Spirit"),
    SQUIRREL("Squirrel"),
    STARFISH("Starfish"),
    SNAIL("Snail"),
    GRAVEBORN("Graveborn"),
    INKLING("Inkling"),
    AURA("Aura"),
    ROLE("Role"),
    CASE("Case"),
    RUNE("Rune"),
    PLAN("Plan"),
    ROOM("Room"),
    REALM("Realm"),
    NOMAD("Nomad"),
    ALLY("Ally"),
    KOR("Kor"),
    KOBOLD("Kobold"),
    WIZARD("Wizard"),
    SORCERER("Sorcerer"),
    ELSPETH("Elspeth"),
    MUTANT("Mutant"),
    WEREWOLF("Werewolf"),
    WOLF("Wolf"),
    MONK("Monk"),
    MOONFOLK("Moonfolk"),
    GRIFFIN("Griffin"),
    SKELETON("Skeleton"),
    ELEPHANT("Elephant"),
    ELEMENTAL("Elemental"),
    EFREET("Efreet"),
    EYE("Eye"),
    FAERIE("Faerie"),
    FOX("Fox"),
    FISH("Fish"),
    SHARK("Shark"),
    FROG("Frog"),
    FUNGUS("Fungus"),
    OTTER("Otter"),
    SEAL("Seal"),
    MERFOLK("Merfolk"),
    OCTOPUS("Octopus"),
    SQUID("Squid"),
    OOZE("Ooze"),
    OGRE("Ogre"),
    ORB("Orb"),
    ORC("Orc"),
    SERPENT("Serpent"),
    EGG("Egg"),
    ECHIDNA("Echidna"),
    ELDRAZI("Eldrazi"),
    ELDER("Elder"),
    SHADE("Shade"),
    HORSE("Horse"),
    HARPY("Harpy"),
    HUATLI("Huatli"),
    NIGHTMARE("Nightmare"),
    SHAPESHIFTER("Shapeshifter"),
    CRAB("Crab"),
    COWARD("Coward"),
    DALEK("Dalek"),
    COW("Cow"),
    COYOTE("Coyote"),
    VARMINT("Varmint"),
    DESERTER("Deserter"),
    DJINN("Djinn"),
    DOG("Dog"),
    TIME_LORD("Time Lord"),
    DOCTOR("Doctor"),
    ROGUE("Rogue"),
    RABBIT("Rabbit"),
    RACCOON("Raccoon"),
    RAT("Rat"),
    DETECTIVE("Detective"),
    ILLUSION("Illusion"),
    DRAKE("Drake"),
    DRONE("Drone"),
    DOVIN("Dovin"),
    SPAWN("Spawn"),
    SCION("Scion"),
    SCULPTURE("Sculpture"),
    SCORPION("Scorpion"),
    WARRIOR("Warrior"),
    WARLOCK("Warlock"),
    METATHRAN("Metathran"),
    VAMPIRE("Vampire"),
    NOBLE("Noble"),
    NOGGLE("Noggle"),
    PHYREXIAN("Phyrexian"),
    KITHKIN("Kithkin"),
    AJANI("Ajani"),
    BASRI("Basri"),
    GARRUK("Garruk"),
    KOTH("Koth"),
    WRAITH("Wraith"),
    GNOME("Gnome"),
    GARGOYLE("Gargoyle"),
    GORGON("Gorgon"),
    GORILLA("Gorilla"),
    MERCENARY("Mercenary"),
    ZOMBIE("Zombie"),
    ARMY("Army"),
    CROCODILE("Crocodile"),
    CONSTRUCT("Construct"),
    GOLEM("Golem"),
    IMP("Imp"),
    OX("Ox"),
    INSECT("Insect"),
    VEDALKEN("Vedalken"),
    GIANT("Giant"),
    GOBLIN("Goblin"),
    GOAT("Goat"),
    GOD("God"),
    DEMIGOD("Demigod"),
    KAVU("Kavu"),
    CYCLOPS("Cyclops"),
    HORROR("Horror"),
    GITH("Gith"),
    HIPPO("Hippo"),
    PHELDDAGRIF("Phelddagrif"),
    PHOENIX("Phoenix"),
    SPECTER("Specter"),
    DEMON("Demon"),
    DRAGON("Dragon"),
    WURM("Wurm"),
    WEIRD("Weird"),
    WORM("Worm"),
    WHALE("Whale"),
    SATYR("Satyr"),
    JUGGERNAUT("Juggernaut"),
    THOPTER("Thopter"),
    THRULL("Thrull"),
    EQUIPMENT("Equipment"),
    FORTIFICATION("Fortification"),
    INCUBATOR("Incubator"),
    LEECH("Leech"),
    LEMUR("Lemur"),
    LIZARD("Lizard"),
    LLAMA("Llama"),
    LHURGOYF("Lhurgoyf"),
    LICID("Licid"),
    SCOUT("Scout"),
    SIREN("Siren"),
    AVATAR("Avatar"),
    MINION("Minion"),
    VIASHINO("Viashino"),
    SAPROLING("Saproling"),
    TREEFOLK("Treefolk"),
    TRILOBITE("Trilobite"),
    TROLL("Troll"),
    TURTLE("Turtle"),
    MASTICORE("Masticore"),
    DINOSAUR("Dinosaur"),
    SPHINX("Sphinx"),
    SPLINTER("Splinter"),
    SURVIVOR("Survivor"),
    SHEEP("Sheep"),
    SNAKE("Snake"),
    SLIVER("Sliver"),
    SLUG("Slug"),
    GERM("Germ"),
    LOCUS("Locus"),
    /** The creature type Locus only the playtest card Swarm of Locus has: not the land type {@link #LOCUS}, by its ruling. */
    LOCUS_CREATURE("Locus"),
    SPHERE("Sphere"),
    MYR("Myr"),
    HOUND("Hound"),
    HAMSTER("Hamster"),
    GREMLIN("Gremlin"),
    BLINKMOTH("Blinkmoth"),
    HOMUNCULUS("Homunculus"),
    PRAETOR("Praetor"),
    ASHIOK("Ashiok"),
    KARN("Karn"),
    GIDEON("Gideon"),
    LILIANA("Liliana"),
    JACE("Jace"),
    NISSA("Nissa"),
    OKO("Oko"),
    SARKHAN("Sarkhan"),
    CURSE("Curse"),
    CARTOUCHE("Cartouche"),
    CHANDRA("Chandra"),
    CHIMERA("Chimera"),
    HELLION("Hellion"),
    BOLAS("Bolas"),
    DOMRI("Domri"),
    DEVIL("Devil"),
    SAGA("Saga"),
    UNICORN("Unicorn"),
    ASSEMBLY_WORKER("Assembly-Worker"),
    PEGASUS("Pegasus"),
    PEASANT("Peasant"),
    PENTAVITE("Pentavite"),
    TRISKELAVITE("Triskelavite"),
    PINCHER("Pincher"),
    PERFORMER("Performer"),
    PEST("Pest"),
    PILOT("Pilot"),
    BRUSHWAGG("Brushwagg"),
    PIRATE("Pirate"),
    TEZZERET("Tezzeret"),
    VIVIEN("Vivien"),
    PLANT("Plant"),
    PRISM("Prism"),
    KRAKEN("Kraken"),
    TENTACLE("Tentacle"),
    LEVIATHAN("Leviathan"),
    TEFERI("Teferi"),
    LUKKA("Lukka"),
    TYVAR("Tyvar"),
    UGIN("Ugin"),
    TREASURE("Treasure"),
    MUTAGEN("Mutagen"),
    CLUE("Clue"),
    BLOOD("Blood"),
    MAP("Map"),
    GOLD("Gold"),
    LANDER("Lander"),
    FOOD("Food"),
    POWERSTONE("Powerstone"),
    VIBRANIUM("Vibranium"),
    JUNK("Junk"),
    TOY("Toy"),
    SHARD("Shard"),
    MOUNT("Mount"),
    VEHICLE("Vehicle"),
    SPACECRAFT("Spacecraft"),
    PLANET("Planet"),
    NIGHTSTALKER("Nightstalker"),
    LESSON("Lesson"),
    BOOK("Book"),
    BOBBLEHEAD("Bobblehead"),
    CITIZEN("Citizen"),
    SCARECROW("Scarecrow"),
    CARIBOU("Caribou"),
    SERF("Serf"),
    MINOTAUR("Minotaur"),
    HYDRA("Hydra"),
    MANTICORE("Manticore"),
    JACKAL("Jackal"),
    SALAMANDER("Salamander"),
    TRAP("Trap"),
    SAMURAI("Samurai"),
    NINJA("Ninja"),
    SHRINE("Shrine"),
    SAMUT("Samut"),
    ROWAN("Rowan"),
    ARCANE("Arcane"),
    GATE("Gate"),
    SOLTARI("Soltari"),
    ZUBERA("Zubera"),
    YANGGU("Yanggu"),
    YANLING("Yanling"),
    WRENN("Wrenn"),
    MITE("Mite"),
    OMEN("Omen"),
    FLAGBEARER("Flagbearer"),
    MOOGLE("Moogle"),
    TOWN("Town"),
    ROBOT("Robot"),
    CYBERMAN("Cyberman"),
    GLIMMER("Glimmer"),
    NEPHILIM("Nephilim"),
    SAND("Sand"),
    CHORUS("Chorus"),
    RIGGER("Rigger"),
    MIRRODIN("Mirrodin"),
    SERRAS_REALM("Serra's Realm"),
    SYNTH("Synth"),
    NECRON("Necron"),
    TYRANID("Tyranid"),
    AENAR("Aenar"),
    ANDORIAN("Andorian"),
    ANDROID("Android"),
    ARMADILLO("Armadillo"),
    AZRA("Azra"),
    BAJORAN("Bajoran"),
    BEAVER("Beaver"),
    BEEBLE("Beeble"),
    BETAZOID("Betazoid"),
    BOLIAN("Bolian"),
    BORG("Borg"),
    BRIKAR("Brikar"),
    BRINGER("Bringer"),
    CAITIAN("Caitian"),
    CAMEL("Camel"),
    CAPYBARA("Capybara"),
    CARDASSIAN("Cardassian"),
    CARRIER("Carrier"),
    CHILD("Child"),
    COCKATRICE("Cockatrice"),
    CTAN("C'tan"),
    CUSTODES("Custodes"),
    DAUTHI("Dauthi"),
    DENOBULAN("Denobulan"),
    DREADNOUGHT("Dreadnought"),
    DRIX("Drix"),
    EDOSIAN("Edosian"),
    EL_AURIAN("El-Aurian"),
    EMPLOYEE("Employee"),
    ETERNAL("Eternal"),
    EXCALBIAN("Excalbian"),
    FERENGI("Ferengi"),
    FERRET("Ferret"),
    GAMER("Gamer"),
    GIRAFFE("Giraffe"),
    GNOLL("Gnoll"),
    GORN("Gorn"),
    GUEST("Guest"),
    HAG("Hag"),
    HEDGEHOG("Hedgehog"),
    HIPPOGRIFF("Hippogriff"),
    HIROGEN("Hirogen"),
    HYENA("Hyena"),
    ILLYRIAN("Illyrian"),
    INCARNATION("Incarnation"),
    INHUMAN("Inhuman"),
    INQUISITOR("Inquisitor"),
    JELLYFISH("Jellyfish"),
    JEMHADAR("Jem'Hadar"),
    KANGAROO("Kangaroo"),
    KELPIEN("Kelpien"),
    KIRIN("Kirin"),
    KLINGON("Klingon"),
    KWEJIAN("Kwejian"),
    LAMIA("Lamia"),
    LAMMASU("Lammasu"),
    LANTHANITE("Lanthanite"),
    LOBSTER("Lobster"),
    MEDUSAN("Medusan"),
    MELKOTIAN("Melkotian"),
    MOLE("Mole"),
    MONGER("Monger"),
    MONGOOSE("Mongoose"),
    MYSTIC("Mystic"),
    NAKUHL("Na'kuhl"),
    NAUTILUS("Nautilus"),
    NYMPH("Nymph"),
    OCAMPA("Ocampa"),
    OFFICER("Officer"),
    ORGG("Orgg"),
    ORION("Orion"),
    OUPHE("Ouphe"),
    OYSTER("Oyster"),
    PANGOLIN("Pangolin"),
    PLATYPUS("Platypus"),
    PORCUPINE("Porcupine"),
    POSSUM("Possum"),
    PRIMARCH("Primarch"),
    PROCESSOR("Processor"),
    Q("Q"),
    QU("Qu"),
    ROMULAN("Romulan"),
    SABLE("Sable"),
    SCIENTIST("Scientist"),
    SHIAR("Shi'ar"),
    SKRULL("Skrull"),
    SKUNK("Skunk"),
    SLITH("Slith"),
    SLOTH("Sloth"),
    SPELLSHAPER("Spellshaper"),
    SPONGE("Sponge"),
    SPY("Spy"),
    SURRAKAR("Surrakar"),
    TALAXIAN("Talaxian"),
    TALOSIAN("Talosian"),
    TAMARIAN("Tamarian"),
    TELLARITE("Tellarite"),
    TETRAVITE("Tetravite"),
    THALAKOS("Thalakos"),
    THOLIAN("Tholian"),
    TOSK("Tosk"),
    TRIBBLE("Tribble"),
    TRILL("Trill"),
    UTROM("Utrom"),
    VAU_NAKAT("Vau-N'Akat"),
    VOLVER("Volver"),
    VORTA("Vorta"),
    VULCAN("Vulcan"),
    WALRUS("Walrus"),
    WEASEL("Weasel"),
    WOLVERINE("Wolverine"),
    WOMBAT("Wombat"),
    XINDI("Xindi"),
    YETI("Yeti"),
    ATTRACTION("Attraction"),
    COMMUNICATOR("Communicator"),
    CONTRAPTION("Contraption"),
    HEARTWOOD("Heartwood"),
    INFINITY("Infinity"),
    STONE("Stone"),
    BACKGROUND("Background"),
    CLASS("Class"),
    ADVENTURE("Adventure"),
    UNDERCITY("Undercity"),
    AMINATOU("Aminatou"),
    ANGRATH("Angrath"),
    ARLINN("Arlinn"),
    ARZAKON("Arzakon"),
    BAHAMUT("Bahamut"),
    CALIX("Calix"),
    COMET("Comet"),
    DACK("Dack"),
    DAKKON("Dakkon"),
    DARETTI("Daretti"),
    DAVRIEL("Davriel"),
    DELLIAN("Dellian"),
    DIHADA("Dihada"),
    DYFED("Dyfed"),
    ELLYWICK("Ellywick"),
    ELMINSTER("Elminster"),
    ESTRID("Estrid"),
    FEROZ("Feroz"),
    FREYALISE("Freyalise"),
    GREENSLEEVES("Greensleeves"),
    GRIST("Grist"),
    GUFF("Guff"),
    JARED("Jared"),
    JAYA("Jaya"),
    JESKA("Jeska"),
    KAITO("Kaito"),
    KASMINA("Kasmina"),
    KAYA("Kaya"),
    KIORA("Kiora"),
    LOLTH("Lolth"),
    MINSC("Minsc"),
    MORDENKAINEN("Mordenkainen"),
    NAHIRI("Nahiri"),
    NARSET("Narset"),
    NIKO("Niko"),
    NIXILIS("Nixilis"),
    QUINTORIUS("Quintorius"),
    RAL("Ral"),
    SAHEELI("Saheeli"),
    SERRA("Serra"),
    SIFA("Sifa"),
    SIVITRI("Sivitri"),
    SORIN("Sorin"),
    SZAT("Szat"),
    TAMIYO("Tamiyo"),
    TASHA("Tasha"),
    TEYO("Teyo"),
    THOMIL("Thomil"),
    TIBALT("Tibalt"),
    URZA("Urza"),
    VENSER("Venser"),
    VRASKA("Vraska"),
    VRONOS("Vronos"),
    WILL("Will"),
    WINDGRACE("Windgrace"),
    WORZEL("Worzel"),
    XENAGOS("Xenagos"),
    ZARIEL("Zariel");

    private static final List<CardSubtype> BASIC_LAND_TYPES = List.of(
            PLAINS, ISLAND, SWAMP, MOUNTAIN, FOREST);

    private static final List<CardSubtype> LAND_TYPES = List.of(
            PLAINS, ISLAND, SWAMP, MOUNTAIN, FOREST, CLOUD, DESERT, CAVE, LAIR, GATE, LOCUS, TOWN,
            URZAS, ULAMOGS, MINE, POWER_PLANT, TOWER, SPHERE, PLANET, OMEN);

    /** Land types that appear only on playtest cards and are absent from the Comprehensive Rules list (CR 205.3i). */
    private static final Set<CardSubtype> PLAYTEST_ONLY_LAND_TYPES = EnumSet.of(CLOUD, ULAMOGS, OMEN);

    private static final List<CardSubtype> RULES_LAND_TYPES = LAND_TYPES.stream()
            .filter(subtype -> !PLAYTEST_ONLY_LAND_TYPES.contains(subtype))
            .toList();

    /** The planeswalker types (CR 205.3j). */
    private static final List<CardSubtype> PLANESWALKER_TYPES = List.of(
            AJANI, AMINATOU, ANGRATH, ARLINN, ARZAKON, ASHIOK, BAHAMUT, BASRI, BOLAS, CALIX, CHANDRA, COMET, DACK,
            DAKKON, DARETTI, DAVRIEL, DELLIAN, DIHADA, DOMRI, DOVIN, DYFED, ELLYWICK, ELMINSTER, ELSPETH, ESTRID,
            FEROZ, FREYALISE, GARRUK, GIDEON, GREENSLEEVES, GRIST, GUFF, HUATLI, JACE, JARED, JAYA, JESKA, KAITO,
            KARN, KASMINA, KAYA, KIORA, KOTH, LILIANA, LOLTH, LUKKA, MINSC, MORDENKAINEN, NAHIRI, NARSET, NIKO,
            NISSA, NIXILIS, OKO, QUINTORIUS, RAL, ROWAN, SAHEELI, SAMUT, SARKHAN, SERRA, SIFA, SIVITRI, SORIN, SZAT,
            TAMIYO, TASHA, TEFERI, TEYO, TEZZERET, THOMIL, TIBALT, TYVAR, UGIN, URZA, VENSER, VIVIEN, VRASKA,
            VRONOS, WILL, WINDGRACE, WORZEL, WRENN, XENAGOS, YANGGU, YANLING, ZARIEL);

    /** The artifact types (CR 205.3g). */
    private static final Set<CardSubtype> ARTIFACT_TYPES = Collections.unmodifiableSet(EnumSet.of(
            ATTRACTION, BLOOD, BOBBLEHEAD, BOOK, CLUE, COMMUNICATOR, CONTRAPTION, EQUIPMENT, FOOD, FORTIFICATION,
            GOLD, HEARTWOOD, INCUBATOR, INFINITY, JUNK, LANDER, MAP, MUTAGEN, POWERSTONE, SPACECRAFT, STONE,
            TREASURE, VEHICLE, VIBRANIUM));

    /** The enchantment types (CR 205.3h). */
    private static final Set<CardSubtype> ENCHANTMENT_TYPES = Collections.unmodifiableSet(EnumSet.of(
            AURA, BACKGROUND, CARTOUCHE, CASE, CLASS, CURSE, PLAN, ROLE, ROOM, RUNE, SAGA, SHARD, SHRINE));

    /** The spell types (CR 205.3k), and Chorus, which only cards of the digital-only set YLCI have. */
    private static final Set<CardSubtype> SPELL_TYPES = EnumSet.of(ADVENTURE, ARCANE, LESSON, OMEN, TRAP, CHORUS);

    /**
     * The noncreature subtypes of none of the other lists: the battle type (CR 205.3q), the dungeon type
     * (CR 205.3p), planar types (CR 205.3n), and two names for a group of cards rather than a subtype ("outlaw",
     * CR 700.12).
     */
    private static final Set<CardSubtype> OTHER_NONCREATURE_TYPES = EnumSet.of(
            SIEGE, UNDERCITY, MIRRODIN, SERRAS_REALM, REALM, ASSASSIN_OR_FREERUNNING, OUTLAW);

    private static final Set<CardSubtype> NON_CREATURE_TYPES = EnumSet.noneOf(CardSubtype.class);

    /** Creature types only playtest cards or cards before their Oracle update have, absent from the list of CR 205.3m. */
    private static final Set<CardSubtype> UNLISTED_CREATURE_TYPES = EnumSet.of(
            ARMORED, ATHLETE, CEPHALID, COW, GORILLA, HALF, HOUND, LOCUS_CREATURE, NAGA, NAUTILID, SPUZZEM,
            VIASHINO);

    private static final List<CardSubtype> CREATURE_TYPES;

    private static final List<CardSubtype> RULES_CREATURE_TYPES;

    static {
        NON_CREATURE_TYPES.addAll(LAND_TYPES);
        NON_CREATURE_TYPES.addAll(PLANESWALKER_TYPES);
        NON_CREATURE_TYPES.addAll(ARTIFACT_TYPES);
        NON_CREATURE_TYPES.addAll(ENCHANTMENT_TYPES);
        NON_CREATURE_TYPES.addAll(SPELL_TYPES);
        NON_CREATURE_TYPES.addAll(OTHER_NONCREATURE_TYPES);
        CREATURE_TYPES = Arrays.stream(values())
                .filter(subtype -> !NON_CREATURE_TYPES.contains(subtype))
                .toList();
        RULES_CREATURE_TYPES = CREATURE_TYPES.stream()
                .filter(subtype -> !UNLISTED_CREATURE_TYPES.contains(subtype))
                .toList();
    }

    public static List<CardSubtype> basicLandTypes() {
        return BASIC_LAND_TYPES;
    }

    public static List<CardSubtype> landTypes() {
        return LAND_TYPES;
    }

    /** The land types other than the basic ones ("a nonbasic land type", CR 205.3i), such as Desert, Gate and Urza's. */
    public static Set<CardSubtype> nonbasicLandTypes() {
        return LAND_TYPES.stream().filter(type -> !BASIC_LAND_TYPES.contains(type))
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    /**
     * The land types listed in CR 205.3i, i.e. {@link #landTypes()} without the playtest-only
     * ones. What "every land type" grants (Omo, Queen of Vesuva).
     */
    public static List<CardSubtype> rulesLandTypes() {
        return RULES_LAND_TYPES;
    }

    public static List<CardSubtype> planeswalkerTypes() {
        return PLANESWALKER_TYPES;
    }

    /** The artifact types (CR 205.3g). */
    public static Set<CardSubtype> artifactTypes() {
        return ARTIFACT_TYPES;
    }

    /** The enchantment types (CR 205.3h). */
    public static Set<CardSubtype> enchantmentTypes() {
        return ENCHANTMENT_TYPES;
    }

    /** Every subtype that is a creature type, i.e. what "all creature types" grants. */
    public static List<CardSubtype> creatureTypes() {
        return CREATURE_TYPES;
    }

    /**
     * The creature types listed in CR 205.3m, i.e. {@link #creatureTypes()} without those only playtest cards or cards
     * before their Oracle update have. What a player told to choose a creature type chooses from: it must be an
     * existing one (CR 205.3e).
     */
    public static List<CardSubtype> rulesCreatureTypes() {
        return RULES_CREATURE_TYPES;
    }

    /** True unless this subtype is a land, planeswalker, artifact, enchantment, or other noncreature type. */
    public boolean isCreatureType() {
        return !NON_CREATURE_TYPES.contains(this);
    }

    /** Whether this is a subtype of {@code type}, so an object without that type can't have it (CR 205.3d). */
    public boolean isSubtypeOf(CardType type) {
        return switch (type) {
            case ARTIFACT -> ARTIFACT_TYPES.contains(this);
            case BATTLE -> this == SIEGE;
            case CREATURE, KINDRED -> isCreatureType();
            case ENCHANTMENT -> ENCHANTMENT_TYPES.contains(this);
            case INSTANT, SORCERY -> SPELL_TYPES.contains(this);
            case LAND -> LAND_TYPES.contains(this);
            case PLANESWALKER -> PLANESWALKER_TYPES.contains(this);
            default -> false;
        };
    }

    @Getter
    private final String displayName;
}
