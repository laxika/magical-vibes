package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CatalogEntry;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LisetteDeanOfTheRoot;
import com.github.laxika.magicalvibes.cards.v.ValentinDeanOfTheVein;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link DiscordRandomCardCopyEffectHandler}'s name pool: a modal double-faced card's nonland back face has a name
 * that may be chosen (CR 712.16), and the copy of a card with that name has only that face's characteristics; so do a
 * split card's halves (CR 709.4a) and an Adventure (CR 716.5), whose copy may be cast only as the named spell.
 */
class DiscordRandomCardCopyEffectHandlerTest {

    private static final String VALENTIN = "Valentin, Dean of the Vein";
    private static final String LISETTE = "Lisette, Dean of the Root";
    private static final String BONECRUSHER = "Bonecrusher Giant";

    private final CardCatalog cardCatalog = mock(CardCatalog.class);
    private final DiscordRandomCardCopyEffectHandler handler = new DiscordRandomCardCopyEffectHandler(
            cardCatalog, new CopySupport(), mock(ExileService.class), mock(ExileSupport.class),
            mock(GameLogService.class));

    @BeforeAll
    static void registerOracleData() {
        Card.registerOracleIfAbsent(ValentinDeanOfTheVein.class.getSimpleName(),
                oracle(VALENTIN, CardType.CREATURE, "{B}"));
        Card.registerOracleIfAbsent(LisetteDeanOfTheRoot.class.getSimpleName(),
                oracle(LISETTE, CardType.CREATURE, "{2}{G}{G}"));
        Card.registerOracleIfAbsent(BonecrusherGiant.class.getSimpleName(),
                oracle(BONECRUSHER, CardType.CREATURE, "{2}{R}"));
    }

    @Test
    @DisplayName("Offers both names of a modal double-faced card")
    void offersBothFacesOfModalDoubleFacedCard() {
        when(cardCatalog.getEntries()).thenReturn(List.of(new CatalogEntry(valentinPrinting(),
                oracle(VALENTIN, CardType.CREATURE, "{B}"), oracle(LISETTE, CardType.CREATURE, "{2}{G}{G}"))));

        assertThat(handler.nonlandNamePool()).extracting(DiscordRandomCardCopyEffectHandler.CardName::backFace)
                .containsExactly(false, true);
    }

    @Test
    @DisplayName("Doesn't offer a land back face's name, nor the back face of a card that isn't modal")
    void skipsLandAndNonModalBackFaces() {
        when(cardCatalog.getEntries()).thenReturn(List.of(
                new CatalogEntry(valentinPrinting(), oracle(VALENTIN, CardType.CREATURE, "{B}"),
                        oracle(LISETTE, CardType.LAND, null)),
                new CatalogEntry(new CardPrinting("M10", "189", GrizzlyBears.class.getName(),
                        GrizzlyBears.class.getSimpleName(), true, GrizzlyBears::new),
                        oracle("Grizzly Bears", CardType.CREATURE, "{1}{G}"),
                        oracle("Bear Back", CardType.CREATURE, "{1}"))));

        assertThat(handler.nonlandNamePool()).extracting(DiscordRandomCardCopyEffectHandler.CardName::backFace)
                .containsExactly(false, false);
    }

    @Test
    @DisplayName("A copy with a back face's name is that face alone, and one with the front face's name has no back face")
    void copyHasOnlyTheNamedFace() {
        Card back = handler.copyNamed(new DiscordRandomCardCopyEffectHandler.CardName(valentinPrinting(), true));
        Card front = handler.copyNamed(new DiscordRandomCardCopyEffectHandler.CardName(valentinPrinting(), false));

        assertThat(back.getName()).isEqualTo(LISETTE);
        assertThat(back.getManaCost()).isEqualTo("{2}{G}{G}");
        assertThat(back.getBackFaceCard()).isNull();
        assertThat(front.getName()).isEqualTo(VALENTIN);
        assertThat(front.getBackFaceCard()).isNull();
    }

    @Test
    @DisplayName("Offers each half's name of a split card, not the two names together")
    void offersEachHalfOfSplitCard() {
        when(cardCatalog.getEntries()).thenReturn(List.of(new CatalogEntry(new CardPrinting("APC", "128",
                FireIce.class.getName(), FireIce.class.getSimpleName(), false, FireIce::new),
                oracle("Fire // Ice", CardType.INSTANT, "{1}{R}"), null)));

        assertThat(handler.nonlandNamePool()).extracting(DiscordRandomCardCopyEffectHandler.CardName::castName)
                .containsExactly("Fire", "Ice");
    }

    @Test
    @DisplayName("Offers an adventurer card's Adventure name, cast as that Adventure from a copy of the whole card")
    void offersAdventureName() {
        when(cardCatalog.getEntries()).thenReturn(List.of(new CatalogEntry(bonecrusherPrinting(),
                oracle(BONECRUSHER, CardType.CREATURE, "{2}{R}"), oracle("Stomp", CardType.INSTANT, "{1}{R}"))));

        assertThat(handler.nonlandNamePool())
                .extracting(DiscordRandomCardCopyEffectHandler.CardName::backFace,
                        DiscordRandomCardCopyEffectHandler.CardName::castName)
                .containsExactly(tuple(false, null), tuple(false, "Stomp"));
    }

    @Test
    @DisplayName("The copy of a card named for its Adventure may be cast only as the spell with that name")
    void copyNamedForPartOfACardMayBeCastOnlyAsThatSpell() {
        GameData gameData = new GameData(UUID.randomUUID(), "test-game", UUID.randomUUID(), "Alice");
        UUID controllerId = UUID.randomUUID();
        StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, new GrizzlyBears(), controllerId,
                "Discord", List.of());

        handler.exileCopyNamed(gameData, entry,
                new DiscordRandomCardCopyEffectHandler.CardName(bonecrusherPrinting(), false, "Stomp"));

        assertThat(ExilePlayPermissions.holders(gameData)).containsValue(controllerId);
        UUID copyId = ExilePlayPermissions.holders(gameData).keySet().iterator().next();
        assertThat(gameData.exilePlayPermission(copyId)).get()
                .extracting(ExilePlayPermissionEffect::spellFilter)
                .isEqualTo(new CardNamedPredicate("Stomp"));
        assertThat(ExilePlayPermissions.anyManaTypeCardIds(gameData)).contains(copyId);
    }

    private static CardPrinting bonecrusherPrinting() {
        return new CardPrinting("ELD", "115", BonecrusherGiant.class.getName(),
                BonecrusherGiant.class.getSimpleName(), true, BonecrusherGiant::new);
    }

    private static CardPrinting valentinPrinting() {
        return new CardPrinting("STX", "161", ValentinDeanOfTheVein.class.getName(),
                ValentinDeanOfTheVein.class.getSimpleName(), true, ValentinDeanOfTheVein::new);
    }

    private static OracleData oracle(String name, CardType type, String manaCost) {
        return new OracleData(name, type, Set.of(), manaCost, null, List.of(), List.of(),
                Set.of(), List.of(), null, null, null, Set.of(), null, null, null, null);
    }
}
