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
}
