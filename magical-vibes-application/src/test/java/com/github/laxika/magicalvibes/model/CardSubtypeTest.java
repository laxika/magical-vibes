package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CardSubtypeTest {

    /** The creature types as CR 205.3m lists them, with straight apostrophes as the card data has them. */
    private static final String RULES_CREATURE_TYPES =
            "Advisor, Aenar, Aetherborn, Alien, Ally, Andorian, Android, Angel, Antelope, Ape, Archer, Archon, " +
            "Armadillo, Army, Artificer, Assassin, Assembly-Worker, Astartes, Atog, Aurochs, Avatar, Azra, " +
            "Badger, Bajoran, Balloon, Barbarian, Bard, Basilisk, Bat, Bear, Beast, Beaver, Beeble, Beholder, " +
            "Berserker, Betazoid, Bird, Bison, Blinkmoth, Boar, Bolian, Borg, Brikar, Bringer, Brushwagg, " +
            "Caitian, Camarid, Camel, Capybara, Cardassian, Caribou, Carrier, Cat, Centaur, Child, Chimera, " +
            "Citizen, Cleric, Clown, Cockatrice, Construct, Coward, Coyote, Crab, Crocodile, C'tan, Custodes, " +
            "Cyberman, Cyclops, Dalek, Dauthi, Demigod, Demon, Denobulan, Deserter, Detective, Devil, " +
            "Dinosaur, Djinn, Doctor, Dog, Dragon, Drake, Dreadnought, Drix, Drone, Druid, Dryad, Dwarf, " +
            "Echidna, Edosian, Efreet, Egg, El-Aurian, Elder, Eldrazi, Elemental, Elephant, Elf, Elk, " +
            "Employee, Eternal, Excalbian, Eye, Faerie, Ferengi, Ferret, Fish, Flagbearer, Fox, Fractal, Frog, " +
            "Fungus, Gamer, Gamma, Gargoyle, Germ, Giant, Giraffe, Gith, Glimmer, Gnoll, Gnome, Goat, Goblin, " +
            "God, Golem, Gorgon, Gorn, Graveborn, Gremlin, Griffin, Guest, Hag, Halfling, Hamster, Harpy, " +
            "Hedgehog, Hellion, Hero, Hippo, Hippogriff, Hirogen, Homarid, Homunculus, Horror, Horse, Human, " +
            "Hydra, Hyena, Illusion, Illyrian, Imp, Incarnation, Inhuman, Inkling, Inquisitor, Insect, Jackal, " +
            "Jellyfish, Jem'Hadar, Juggernaut, Kangaroo, Kavu, Kelpien, Kirin, Kithkin, Klingon, Knight, " +
            "Kobold, Kor, Kraken, Kree, Kwejian, Llama, Lamia, Lammasu, Lanthanite, Leech, Lemur, Leviathan, " +
            "Lhurgoyf, Licid, Lizard, Lobster, Manticore, Masticore, Medusan, Melkotian, Mercenary, Merfolk, " +
            "Metathran, Minion, Minotaur, Mite, Mole, Monger, Mongoose, Monk, Monkey, Moogle, Moonfolk, Mount, " +
            "Mouse, Mutant, Myr, Mystic, Na'kuhl, Nautilus, Necron, Nephilim, Nightmare, Nightstalker, Ninja, " +
            "Noble, Noggle, Nomad, Nymph, Ocampa, Octopus, Officer, Ogre, Ooze, Orb, Orc, Orgg, Orion, Otter, " +
            "Ouphe, Ox, Oyster, Pangolin, Peasant, Pegasus, Pentavite, Performer, Pest, Phelddagrif, Phoenix, " +
            "Phyrexian, Pilot, Pincher, Pirate, Plant, Platypus, Porcupine, Possum, Praetor, Primarch, Prism, " +
            "Processor, Q, Qu, Rabbit, Raccoon, Ranger, Rat, Rebel, Reflection, Rhino, Rigger, Robot, Rogue, " +
            "Romulan, Sable, Salamander, Samurai, Sand, Saproling, Satyr, Scarecrow, Scientist, Scion, " +
            "Scorpion, Scout, Sculpture, Seal, Serf, Serpent, Servo, Shade, Shaman, Shapeshifter, Shark, " +
            "Sheep, Shi'ar, Siren, Skeleton, Skrull, Skunk, Slith, Sliver, Sloth, Slug, Snail, Snake, Soldier, " +
            "Soltari, Sorcerer, Spawn, Specter, Spellshaper, Sphinx, Spider, Spike, Spirit, Splinter, Sponge, " +
            "Spy, Squid, Squirrel, Starfish, Surrakar, Survivor, Symbiote, Synth, Talaxian, Talosian, " +
            "Tamarian, Tellarite, Tentacle, Tetravite, Thalakos, Tholian, Thopter, Thrull, Tiefling, Tosk, " +
            "Toy, Treefolk, Tribble, Trill, Trilobite, Triskelavite, Troll, Turtle, Tyranid, Unicorn, Utrom, " +
            "Vampire, Varmint, Vau-N'Akat, Vedalken, Villain, Volver, Vorta, Vulcan, Wall, Walrus, Warlock, " +
            "Warrior, Weasel, Weird, Werewolf, Whale, Wizard, Wolf, Wolverine, Wombat, Worm, Wraith, Wurm, " +
            "Xindi, Yeti, Zombie, Zubera, Time Lord";

    @Test
    @DisplayName("The creature types a player can choose are exactly those the rules list")
    void rulesCreatureTypesAreThoseOfTheRules() {
        assertThat(CardSubtype.rulesCreatureTypes()).extracting(CardSubtype::getDisplayName)
                .containsExactlyInAnyOrder(RULES_CREATURE_TYPES.split(", "));
    }

    @Test
    @DisplayName("Types only playtest cards or outdated type lines have are creature types that can't be chosen")
    void unlistedCreatureTypesCannotBeChosen() {
        Set<CardSubtype> unlisted = EnumSet.copyOf(CardSubtype.creatureTypes());
        CardSubtype.rulesCreatureTypes().forEach(unlisted::remove);

        assertThat(unlisted).containsExactlyInAnyOrder(CardSubtype.ARMORED, CardSubtype.ATHLETE, CardSubtype.CEPHALID,
                CardSubtype.COW, CardSubtype.GORILLA, CardSubtype.HALF, CardSubtype.HOUND,
                CardSubtype.LOCUS_CREATURE, CardSubtype.NAGA, CardSubtype.NAUTILID, CardSubtype.SPUZZEM, CardSubtype.VIASHINO);
        assertThat(unlisted).allMatch(CardSubtype::isCreatureType);
    }

    @Test
    @DisplayName("Artifact, enchantment, land, planeswalker, spell and other noncreature subtypes aren't creature types")
    void otherSubtypesAreNotCreatureTypes() {
        assertThat(CardSubtype.artifactTypes()).noneMatch(CardSubtype::isCreatureType);
        assertThat(CardSubtype.enchantmentTypes()).noneMatch(CardSubtype::isCreatureType);
        assertThat(CardSubtype.landTypes()).noneMatch(CardSubtype::isCreatureType);
        assertThat(CardSubtype.planeswalkerTypes()).noneMatch(CardSubtype::isCreatureType);
        assertThat(List.of(CardSubtype.VIBRANIUM, CardSubtype.JUNK, CardSubtype.BOBBLEHEAD, CardSubtype.OUTLAW,
                CardSubtype.ASSASSIN_OR_FREERUNNING, CardSubtype.CASE, CardSubtype.CLASS, CardSubtype.BACKGROUND,
                CardSubtype.CHORUS, CardSubtype.ADVENTURE, CardSubtype.LESSON, CardSubtype.SIEGE, CardSubtype.UNDERCITY,
                CardSubtype.MIRRODIN)).noneMatch(CardSubtype::isCreatureType);
        assertThat(CardSubtype.TOY.isCreatureType()).isTrue();
    }

    @Test
    @DisplayName("No two subtypes have the same name, except the land type and the creature type Locus")
    void displayNamesAreUnique() {
        assertThat(EnumSet.complementOf(EnumSet.of(CardSubtype.LOCUS_CREATURE)))
                .extracting(CardSubtype::getDisplayName).doesNotHaveDuplicates();
        assertThat(CardSubtype.LOCUS_CREATURE.getDisplayName()).isEqualTo(CardSubtype.LOCUS.getDisplayName());
    }

    @Test
    @DisplayName("A subtype belongs to the card types whose list has it")
    void isSubtypeOfItsCardTypes() {
        assertThat(typesOf(CardSubtype.ZOMBIE)).containsExactlyInAnyOrder(CardType.CREATURE, CardType.KINDRED);
        assertThat(typesOf(CardSubtype.FOREST)).containsExactly(CardType.LAND);
        assertThat(typesOf(CardSubtype.EQUIPMENT)).containsExactly(CardType.ARTIFACT);
        assertThat(typesOf(CardSubtype.SAGA)).containsExactly(CardType.ENCHANTMENT);
        assertThat(typesOf(CardSubtype.JACE)).containsExactly(CardType.PLANESWALKER);
        assertThat(typesOf(CardSubtype.ARCANE)).containsExactlyInAnyOrder(CardType.INSTANT, CardType.SORCERY);
        assertThat(typesOf(CardSubtype.SIEGE)).containsExactly(CardType.BATTLE);
    }

    private static List<CardType> typesOf(CardSubtype subtype) {
        return EnumSet.allOf(CardType.class).stream().filter(subtype::isSubtypeOf).toList();
    }
}
