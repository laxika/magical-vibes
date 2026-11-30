package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.service.exile.ExileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GameDataExileTrackingTest {

    private GameData gd;
    private UUID ownerId;
    private UUID sourcePermanentId;

    @BeforeEach
    void setUp() {
        ownerId = UUID.randomUUID();
        sourcePermanentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", ownerId, "Player1");
    }

    private Card card(String name) {
        Card c = new Card();
        c.setName(name);
        return c;
    }

    @Test
    @DisplayName("Exile entries default to face up (CR 406.3 exiles are face up unless stated)")
    void entriesDefaultToFaceUp() {
        Card plain = card("Plain");
        Card tracked = card("Tracked");
        gd.addToExile(ownerId, plain);
        gd.addToExile(ownerId, tracked, sourcePermanentId);

        assertThat(gd.findExiledCard(plain.getId()).faceDown()).isFalse();
        assertThat(gd.findExiledCard(tracked.getId()).faceDown()).isFalse();
        assertThat(new ExiledCardEntry(plain, ownerId, null).faceDown()).isFalse();
    }

    @Test
    @DisplayName("The four-argument addToExile records the face-down status")
    void fourArgAddToExileSetsFaceDown() {
        Card hidden = card("Hidden");
        gd.addToExile(ownerId, hidden, sourcePermanentId, true);

        ExiledCardEntry entry = gd.findExiledCard(hidden.getId());
        assertThat(entry.faceDown()).isTrue();
        assertThat(entry.sourcePermanentId()).isEqualTo(sourcePermanentId);
        assertThat(entry.ownerId()).isEqualTo(ownerId);
    }

    @Test
    @DisplayName("linkExiledCardToAbility records the exiling ability's link on that card only")
    void linkExiledCardToAbilityMarksOnlyThatCard() {
        Card linked = card("Linked");
        Card other = card("Other");
        gd.addToExile(ownerId, linked, sourcePermanentId);
        gd.addToExile(ownerId, other, sourcePermanentId);

        gd.linkExiledCardToAbility(linked.getId(), "imprint");

        assertThat(gd.findExiledCard(linked.getId()).abilityLink()).isEqualTo("imprint");
        assertThat(gd.findExiledCard(linked.getId()).sourcePermanentId()).isEqualTo(sourcePermanentId);
        assertThat(gd.findExiledCard(other.getId()).abilityLink()).isNull();
    }

    @Test
    @DisplayName("clearAllSourceTracking drops the source link but keeps the face-down status")
    void clearAllSourceTrackingPreservesFaceDown() {
        Card hidden = card("Hidden");
        Card shown = card("Shown");
        gd.addToExile(ownerId, hidden, sourcePermanentId, true);
        gd.addToExile(ownerId, shown, sourcePermanentId);

        gd.clearAllSourceTracking();

        ExiledCardEntry hiddenEntry = gd.findExiledCard(hidden.getId());
        assertThat(hiddenEntry.sourcePermanentId()).isNull();
        assertThat(hiddenEntry.faceDown()).isTrue();
        ExiledCardEntry shownEntry = gd.findExiledCard(shown.getId());
        assertThat(shownEntry.sourcePermanentId()).isNull();
        assertThat(shownEntry.faceDown()).isFalse();
    }

    @Test
    @DisplayName("ExileService.exileCardFaceDown records a face-down entry; exileCard stays face up")
    void exileServiceFaceDownVariant() {
        ExileService exileService = new ExileService(null);
        Card hidden = card("Hidden");
        Card shown = card("Shown");

        exileService.exileCardFaceDown(gd, ownerId, hidden, sourcePermanentId);
        exileService.exileCard(gd, ownerId, shown, sourcePermanentId);

        assertThat(gd.findExiledCard(hidden.getId()).faceDown()).isTrue();
        assertThat(gd.findExiledCard(shown.getId()).faceDown()).isFalse();
    }

    private Permanent sourceOnBattlefield(UUID copyScopeId) {
        Card sourceCard = card("Source");
        sourceCard.setCopyScopeId(copyScopeId);
        Permanent source = new Permanent(sourceCard);
        gd.playerBattlefields.put(ownerId, new ArrayList<>(List.of(source)));
        return source;
    }

    private Card readerOfScope(UUID copyScopeId) {
        Card reader = card("Reader");
        reader.setCopyScopeId(copyScopeId);
        return reader;
    }

    @Test
    @DisplayName("An exile with a permanent records the copy effect supplying its abilities, and only that scope's readers read it")
    void exileRecordsTheSourcesCopyScope() {
        UUID scope = UUID.randomUUID();
        Permanent source = sourceOnBattlefield(scope);
        Card exiled = card("Exiled");

        gd.addToExile(ownerId, exiled, source.getId());

        assertThat(gd.findExiledCard(exiled.getId()).copyScopeId()).isEqualTo(scope);
        assertThat(gd.getCardsExiledWith(source.getId(), readerOfScope(scope))).containsExactly(exiled);
        assertThat(gd.getCardsExiledWith(source.getId(), readerOfScope(null))).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(source.getId())).containsExactly(exiled);
    }

    @Test
    @DisplayName("An exile made by the source's resolving ability records that ability's copy effect, not the source's current one")
    void exileByTheResolvingAbilityRecordsItsScope() {
        Permanent source = sourceOnBattlefield(UUID.randomUUID());
        gd.resolvingEntry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card("Before the copy"), ownerId,
                "ability", List.of(), null, source.getId());
        Card exiled = card("Exiled");

        gd.addToExile(ownerId, exiled, source.getId(), true);

        assertThat(gd.findExiledCard(exiled.getId()).copyScopeId()).isNull();
        assertThat(gd.getCardsExiledWith(source.getId(), readerOfScope(null))).containsExactly(exiled);
    }

    @Test
    @DisplayName("An exile with a source not on the battlefield records no copy effect")
    void exileWithAnAbsentSourceRecordsNoScope() {
        Card exiled = card("Exiled");

        gd.addToExile(ownerId, exiled, sourcePermanentId, false, ownerId);

        assertThat(gd.findExiledCard(exiled.getId()).copyScopeId()).isNull();
        assertThat(gd.getCardsExiledWith(sourcePermanentId, null)).containsExactly(exiled);
    }

    @Test
    @DisplayName("Linking, re-associating and clearing an exile keep its copy effect consistent with its source")
    void scopeFollowsTheSource() {
        UUID scope = UUID.randomUUID();
        Permanent source = sourceOnBattlefield(scope);
        Card exiled = card("Exiled");
        gd.addToExile(ownerId, exiled);

        gd.associateExiledCardWithSource(exiled.getId(), source.getId());
        assertThat(gd.findExiledCard(exiled.getId()).copyScopeId()).isEqualTo(scope);

        gd.linkExiledCardToAbility(exiled.getId(), "imprint");
        gd.recordExiler(exiled.getId(), ownerId);
        assertThat(gd.findExiledCard(exiled.getId()).copyScopeId()).isEqualTo(scope);

        gd.clearAllSourceTracking();
        assertThat(gd.findExiledCard(exiled.getId()).copyScopeId()).isNull();
        assertThat(gd.findExiledCard(exiled.getId()).abilityLink()).isEqualTo("imprint");
    }

    @Test
    @DisplayName("An exile for a permanent still entering records the copy effect it is given")
    void exileUnderScopeRecordsTheGivenScope() {
        UUID scope = UUID.randomUUID();
        Card exiled = card("Exiled");

        gd.addToExileUnderScope(ownerId, exiled, sourcePermanentId, scope);

        assertThat(gd.findExiledCard(exiled.getId()).copyScopeId()).isEqualTo(scope);
        assertThat(gd.getCardsExiledWith(sourcePermanentId, readerOfScope(scope))).containsExactly(exiled);
    }
}
