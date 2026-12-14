package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.normalfx.CastOfferRounds;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Accepting an exiled card's offer from a round of "up to N" free casts proposes the cast; the round's other offers are
 * withdrawn and its next round made only once the spell is cast (CR 601.2, 608.2g).
 */
@ExtendWith(MockitoExtension.class)
class MayPlayExiledCardWithoutPayingManaCostHandlerTest {

    private static final UUID PLAYER_ID = UUID.randomUUID();

    @Mock private ExileFreeCastSupport exileFreeCastSupport;
    @Mock private ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Mock private GameLogService gameLogService;
    @Mock private InputCompletionService inputCompletionService;
    @Mock private GameQueryService gameQueryService;
    @Mock private PermanentRemovalService permanentRemovalService;

    @InjectMocks
    private MayPlayExiledCardWithoutPayingManaCostHandler handler;

    private GameData gd;
    private Player player;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER_ID, "Alice");
        player = new Player(PLAYER_ID, "Alice");
    }

    @Test
    @DisplayName("Accepting an offer keeps the round's other offers and makes no next round while the spell isn't cast")
    void uncastSpellKeepsTheRound() {
        Card card = sorcery("Divination");
        MayPlayExiledCardWithoutPayingManaCostEffect offer = roundOffer(new DrawCardEffect(1));
        PendingMayAbility sibling = siblingOffer(offer);
        StackEntry resolving = resolvingEntry();

        handler.handle(gd, player, true, offerFor(card, offer));

        verify(exileFreeCastSupport).castFromExileWithoutPaying(eq(gd), eq(player), eq(card.getId()), anyBoolean());
        assertThat(gd.pendingMayAbilities).containsExactly(sibling);
        assertThat(resolving.getEffectsToResolve()).isEmpty();
    }

    @Test
    @DisplayName("Once the spell is cast, the round's other offers are withdrawn and its next round made")
    void castSpellWithdrawsTheRoundAndMakesTheNextOne() {
        Card card = sorcery("Divination");
        CardEffect nextRound = new DrawCardEffect(1);
        MayPlayExiledCardWithoutPayingManaCostEffect offer = roundOffer(nextRound);
        PendingMayAbility sibling = siblingOffer(offer);
        StackEntry resolving = resolvingEntry();
        doAnswer(invocation -> {
            CastOfferRounds.cast(gd, card.getId());
            return null;
        }).when(exileFreeCastSupport).castFromExileWithoutPaying(eq(gd), eq(player), eq(card.getId()), anyBoolean());

        handler.handle(gd, player, true, offerFor(card, offer));

        assertThat(gd.pendingMayAbilities).doesNotContain(sibling);
        assertThat(resolving.getEffectsToResolve()).containsExactly(nextRound);
    }

    @Test
    @DisplayName("Declining an offer leaves the round's other offers")
    void decliningKeepsTheRound() {
        Card card = sorcery("Divination");
        MayPlayExiledCardWithoutPayingManaCostEffect offer = roundOffer(new DrawCardEffect(1));
        PendingMayAbility sibling = siblingOffer(offer);
        StackEntry resolving = resolvingEntry();

        handler.handle(gd, player, false, offerFor(card, offer));

        assertThat(gd.pendingMayAbilities).containsExactly(sibling);
        assertThat(resolving.getEffectsToResolve()).isEmpty();
        verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
    }

    @Test
    @DisplayName("Accepting an exclusive offer keeps the other exclusive offers while its spell isn't cast")
    void uncastExclusiveSpellKeepsTheOtherOffers() {
        Card card = sorcery("Divination");
        MayPlayExiledCardWithoutPayingManaCostEffect offer = new MayPlayExiledCardWithoutPayingManaCostEffect(true);
        PendingMayAbility sibling = siblingOffer(offer);

        handler.handle(gd, player, true, offerFor(card, offer));

        assertThat(gd.pendingMayAbilities).containsExactly(sibling);
    }

    @Test
    @DisplayName("Once an exclusive offer's spell is cast, the other exclusive offers are withdrawn")
    void castExclusiveSpellWithdrawsTheOtherOffers() {
        Card card = sorcery("Divination");
        MayPlayExiledCardWithoutPayingManaCostEffect offer = new MayPlayExiledCardWithoutPayingManaCostEffect(true);
        PendingMayAbility sibling = siblingOffer(offer);
        doAnswer(invocation -> {
            CastOfferRounds.cast(gd, card.getId());
            return null;
        }).when(exileFreeCastSupport).castFromExileWithoutPaying(eq(gd), eq(player), eq(card.getId()), anyBoolean());

        handler.handle(gd, player, true, offerFor(card, offer));

        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("An offer limited to a kind of spell casts only a face its filter admits")
    void filteredOfferCastsOnlyAnAdmittedFace() {
        Card card = sorcery("Divination");
        CardTypePredicate artifact = new CardTypePredicate(CardType.ARTIFACT);
        MayPlayExiledCardWithoutPayingManaCostEffect offer =
                new MayPlayExiledCardWithoutPayingManaCostEffect(true).castingOnly(artifact);

        handler.handle(gd, player, true, offerFor(card, offer));

        verify(exileFreeCastSupport).castAsAdmittedSpell(gd, player, card.getId(), null, artifact, false, 0);
        verify(exileFreeCastSupport, never()).castFromExileWithoutPaying(any(), any(), any(), anyBoolean());
    }

    @Test
    @DisplayName("Accepting the sole offer of a cast-from-among effect casts that card through the free-cast queue")
    void acceptedSoleOfferIsCastThroughTheQueue() {
        Card card = sorcery("Divination");

        handler.handle(gd, player, true, offerFor(card, MayPlayExiledCardWithoutPayingManaCostEffect.soleOffer(3)));

        assertThat(gd.pendingFreeCastSpellManaValueCap).isEqualTo(3);
        verify(exileFreeCastQueueSupport).castChosenSpellsWithoutPaying(gd, player, List.of(card.getId()));
        verify(exileFreeCastSupport, never()).castFromExileWithoutPaying(any(), any(), any(), anyBoolean());
    }

    @Test
    @DisplayName("Declining the sole offer of a cast-from-among effect casts no spell")
    void declinedSoleOfferCastsNoSpell() {
        Card card = sorcery("Divination");

        handler.handle(gd, player, false, offerFor(card, MayPlayExiledCardWithoutPayingManaCostEffect.soleOffer(null)));

        verify(exileFreeCastQueueSupport).castChosenSpellsWithoutPaying(gd, player, List.of());
        verify(inputCompletionService, never()).processMayAbilitiesThenAutoPass(gd);
    }

    private static MayPlayExiledCardWithoutPayingManaCostEffect roundOffer(CardEffect nextRound) {
        return MayPlayExiledCardWithoutPayingManaCostEffect.inChoiceGroup(UUID.randomUUID(), null, nextRound);
    }

    private static PendingMayAbility offerFor(Card card, MayPlayExiledCardWithoutPayingManaCostEffect offer) {
        return new PendingMayAbility(card, PLAYER_ID, List.of(offer), GameText.plain("Cast it?"), card.getId());
    }

    /** Another exiled card's offer from the same round as {@code offer}, still pending. */
    private PendingMayAbility siblingOffer(MayPlayExiledCardWithoutPayingManaCostEffect offer) {
        Card other = sorcery("Tome Scour");
        PendingMayAbility sibling = offerFor(other, offer);
        gd.pendingMayAbilities.add(sibling);
        return sibling;
    }

    /** The ability making the offers, resolving with nothing left after them. */
    private StackEntry resolvingEntry() {
        StackEntry resolving = new StackEntry(StackEntryType.SORCERY_SPELL, sorcery("Invoke Calamity"),
                PLAYER_ID, "Invoke Calamity", new ArrayList<>());
        gd.pendingEffectResolutionEntry = resolving;
        gd.pendingEffectResolutionIndex = 0;
        return resolving;
    }

    private static Card sorcery(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.SORCERY);
        card.setManaCost("{2}{U}");
        return card;
    }
}
