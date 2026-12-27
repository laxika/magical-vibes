package com.github.laxika.magicalvibes.carddata;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class TypeLineParserTest {
    @Test
    @DisplayName("Maps a legacy \"Summon\" type line to a creature")
    void parsesLegacySummonCreatureTypeLine() {
        var licid = TypeLineParser.parse("Summon Licid");
        assertThat(licid.type()).isEqualTo(CardType.CREATURE);
        assertThat(licid.subtypes()).containsExactly(CardSubtype.LICID);
    }

    @Test
    @DisplayName("Maps planar card types and keeps a multiword planar subtype together")
    void parsesPlanarTypesAndKeepsMultiwordPlanarSubtypeTogether() {
        var plane = TypeLineParser.parse("Plane \u2014 Serra's Realm");
        assertThat(plane.type()).isEqualTo(CardType.PLANE);
        assertThat(plane.subtypes()).containsExactly(CardSubtype.SERRAS_REALM);
        assertThat(plane.type().isPermanentType()).isFalse();
        var phenomenon = TypeLineParser.parse("Phenomenon");
        assertThat(phenomenon.type()).isEqualTo(CardType.PHENOMENON);
        assertThat(phenomenon.type().isPermanentType()).isFalse();
    }

    @Test
    @DisplayName("Maps an ordinary multitype card with several creature subtypes")
    void stillParsesOrdinaryMultitypeCardsAndMultipleCreatureSubtypes() {
        var creature = TypeLineParser.parse("Artifact Creature \u2014 Human Wizard");
        assertThat(creature.type()).isEqualTo(CardType.ARTIFACT);
        assertThat(creature.additionalTypes()).containsExactly(CardType.CREATURE);
        assertThat(creature.subtypes()).containsExactly(CardSubtype.HUMAN, CardSubtype.WIZARD);
    }

    @Test
    @DisplayName("Maps the two-word Time Lord type alongside Doctor")
    void parsesTimeLordAlongsideDoctor() {
        var doctor = TypeLineParser.parse("Legendary Creature \u2014 Time Lord Doctor");
        assertThat(doctor.subtypes()).containsExactly(CardSubtype.TIME_LORD, CardSubtype.DOCTOR);
    }

    @Test
    @DisplayName("Maps the Lukka planeswalker type on a Lukka type line")
    void parsesLukkaPlaneswalkerType() {
        var lukka = TypeLineParser.parse("Legendary Planeswalker \u2014 Lukka");
        assertThat(lukka.type()).isEqualTo(CardType.PLANESWALKER);
        assertThat(lukka.subtypes()).containsExactly(CardSubtype.LUKKA);
    }

    @Test
    @DisplayName("Maps rarer creature types, those with an apostrophe included")
    void parsesRarerCreatureTypes() {
        assertThat(TypeLineParser.parse("Creature \u2014 Sloth Beast").subtypes())
                .containsExactly(CardSubtype.SLOTH, CardSubtype.BEAST);
        assertThat(TypeLineParser.parse("Legendary Artifact Creature \u2014 C'tan").subtypes())
                .containsExactly(CardSubtype.CTAN);
    }

    @Test
    @DisplayName("Maps planeswalker, enchantment and spell types")
    void parsesNoncreatureTypes() {
        assertThat(TypeLineParser.parse("Legendary Planeswalker \u2014 Kaya").subtypes())
                .containsExactly(CardSubtype.KAYA);
        assertThat(TypeLineParser.parse("Enchantment \u2014 Class").subtypes()).containsExactly(CardSubtype.CLASS);
        assertThat(TypeLineParser.parse("Instant \u2014 Adventure").subtypes()).containsExactly(CardSubtype.ADVENTURE);
    }

    @Test
    @DisplayName("Locus is a land type on a land and a creature type on a creature that isn't a land")
    void tellsLocusLandTypeFromLocusCreatureType() {
        assertThat(TypeLineParser.parse("Land \u2014 Locus").subtypes()).containsExactly(CardSubtype.LOCUS);
        assertThat(TypeLineParser.parse("Artifact Land \u2014 Locus").subtypes()).containsExactly(CardSubtype.LOCUS);
        assertThat(TypeLineParser.parse("Creature \u2014 Insect Locus").subtypes())
                .containsExactly(CardSubtype.INSECT, CardSubtype.LOCUS_CREATURE);
    }
}
