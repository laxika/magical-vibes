package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CopyExceptionApplierTest {

    @Test
    @DisplayName("Without exceptions the copied values stay as they are")
    void noExceptions() {
        Card copy = copied();

        CopyExceptionApplier.apply(copy, own(), CopyExceptions.NONE);

        assertThat(copy.getName()).isEqualTo("Copied");
        assertThat(copy.getType()).isEqualTo(CardType.ARTIFACT);
        assertThat(copy.getAdditionalTypes()).containsExactlyInAnyOrder(CardType.CREATURE, CardType.LAND);
        assertThat(copy.getSubtypes())
                .containsExactly(CardSubtype.EQUIPMENT, CardSubtype.BEAR, CardSubtype.FOREST);
        assertThat(copy.getColors()).containsExactly(CardColor.GREEN);
        assertThat(copy.getManaCost()).isEqualTo("{1}{G}");
        assertThat(copy.getPower()).isEqualTo(2);
        assertThat(copy.getKeywords()).containsExactlyInAnyOrder(Keyword.CHANGELING, Keyword.DEVOID);
    }

    @Test
    @DisplayName("Card types it is given replace the copied ones, and the subtypes of the lost types go with them")
    void cardTypesReplaceTheCopiedOnes() {
        Card copy = copied();

        CopyExceptionApplier.apply(copy, own(),
                CopyExceptions.onlyA(CardType.ARTIFACT).alsoWithSubtypes(CardSubtype.VEHICLE, CardSubtype.ZOMBIE));

        assertThat(copy.getType()).isEqualTo(CardType.ARTIFACT);
        assertThat(copy.getAdditionalTypes()).isEmpty();
        // No creature, so it is no Zombie either (CR 205.3d).
        assertThat(copy.getSubtypes()).containsExactly(CardSubtype.EQUIPMENT, CardSubtype.VEHICLE);
    }

    @Test
    @DisplayName("Creature types it is given replace only its creature types, and changeling isn't copied")
    void creatureTypesReplaceTheCopiedOnes() {
        Card copy = copied();

        CopyExceptionApplier.apply(copy, own(), CopyExceptions.NONE.alsoOfCreatureTypes(CardSubtype.FROG));

        assertThat(copy.getSubtypes())
                .containsExactly(CardSubtype.EQUIPMENT, CardSubtype.FOREST, CardSubtype.FROG);
        assertThat(copy.getKeywords()).doesNotContain(Keyword.CHANGELING);
    }

    @Test
    @DisplayName("A kept or given color leaves out the copied abilities that define the color")
    void colorExceptionsLeaveOutColorDefiningAbilities() {
        Card keeping = copied();
        Card given = copied();

        CopyExceptionApplier.apply(keeping, own(), CopyExceptions.keepingColor());
        CopyExceptionApplier.apply(given, own(), CopyExceptions.ofColor(CardColor.WHITE).alsoWithoutManaCost());

        assertThat(keeping.getColors()).containsExactly(CardColor.BLUE);
        assertThat(given.getColors()).containsExactly(CardColor.WHITE);
        assertThat(given.getManaCost()).isEmpty();
        assertThat(List.of(keeping, given)).allSatisfy(copy -> {
            assertThat(copy.getKeywords()).doesNotContain(Keyword.DEVOID);
            assertThat(copy.getStaticEffects()).isEmpty();
        });
    }

    @Test
    @DisplayName("Keeps the power and toughness it had, or has the ones it is given")
    void powerAndToughness() {
        Card keeping = copied();
        Card given = copied();

        CopyExceptionApplier.apply(keeping, own(), CopyExceptions.keepingPowerToughness());
        CopyExceptionApplier.apply(given, own(), CopyExceptions.withBasePowerToughness(7, 8));

        assertThat(keeping.getPower()).isEqualTo(3);
        assertThat(keeping.getToughness()).isEqualTo(4);
        assertThat(given.getPower()).isEqualTo(7);
        assertThat(given.getToughness()).isEqualTo(8);
    }

    @Test
    @DisplayName("Has a name, colors, supertypes and keywords in addition to the copied ones, without those it excludes")
    void additions() {
        Card copy = copied();

        CopyExceptionApplier.apply(copy, own(), CopyExceptions.named("Olag").alsoColored(CardColor.BLACK)
                .alsoWithSupertypes(CardSupertype.SNOW).alsoNotLegendary().alsoWithKeywords(Keyword.FLYING)
                .alsoWithout(Set.of(GrantColorEffect.class), Set.of(Keyword.DEVOID)).alsoWithStartingLoyalty(5));

        assertThat(copy.getName()).isEqualTo("Olag");
        assertThat(copy.getColors()).containsExactlyInAnyOrder(CardColor.GREEN, CardColor.BLACK);
        assertThat(copy.getSupertypes()).containsExactly(CardSupertype.SNOW);
        assertThat(copy.getKeywords()).containsExactlyInAnyOrder(Keyword.CHANGELING, Keyword.FLYING);
        assertThat(copy.getStaticEffects()).isEmpty();
        assertThat(copy.getLoyalty()).isEqualTo(5);
    }

    private static Card copied() {
        Card card = new Card();
        card.setName("Copied");
        card.setManaCost("{1}{G}");
        card.setType(CardType.ARTIFACT);
        card.setAdditionalTypes(Set.of(CardType.CREATURE, CardType.LAND));
        card.setSubtypes(List.of(CardSubtype.EQUIPMENT, CardSubtype.BEAR, CardSubtype.FOREST));
        card.setSupertypes(Set.of(CardSupertype.LEGENDARY));
        card.setColor(CardColor.GREEN);
        card.setColors(List.of(CardColor.GREEN));
        card.setPower(2);
        card.setToughness(2);
        card.setKeywords(Set.of(Keyword.CHANGELING, Keyword.DEVOID));
        card.addStaticEffect(new GrantColorEffect(CardColor.RED, Subjects.source(), true, null, false));
        return card;
    }

    private static Card own() {
        Card card = new Card();
        card.setName("Own");
        card.setType(CardType.CREATURE);
        card.setColor(CardColor.BLUE);
        card.setColors(List.of(CardColor.BLUE));
        card.setPower(3);
        card.setToughness(4);
        return card;
    }
}
