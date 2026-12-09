package com.github.laxika.magicalvibes.model.text;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Text a player reads that may name a card, spell or permanent, kept as references rather than names, so the same text
 * reads differently to different players: a face-down object is named only to the players who may look at it
 * (CR 708.5, 708.6) and is its public label to everyone else.
 *
 * <p>Who may look at each referenced object is fixed when the text is built ({@link ObjectRef#mayLook()}), so
 * rendering never reads the game again and a {@code GameText} can be rendered anywhere, after the object has moved,
 * changed controller or turned face up. Render it only where the text leaves the engine, for the player who reads it
 * ({@link #renderFor(UUID)}), or with {@link #renderPublic()} for text every player reads. References come only from
 * the engine's {@code FaceDownVisibility}.
 *
 * @param segments the text's parts, in order
 */
public record GameText(List<Segment> segments) {

    /** Stands for every player in {@link #ALL}: no player has the nil id. */
    private static final UUID EVERYONE = new UUID(0L, 0L);

    /** The {@link ObjectRef#mayLook()} of an object every player may look at, such as a face-up permanent. */
    public static final Set<UUID> ALL = Set.of(EVERYONE);

    private static final GameText EMPTY = new GameText(List.of());

    public GameText {
        segments = List.copyOf(segments);
    }

    /** One part of a {@link GameText}: fixed text or a reference to an object. */
    public sealed interface Segment permits Plain, ObjectRef {
    }

    /**
     * Fixed text, the same for every reader.
     *
     * @param value the text
     */
    public record Plain(String value) implements Segment {
        public Plain {
            Objects.requireNonNull(value);
        }
    }

    /**
     * A card, spell or permanent: what a player who may look at it reads, what everybody else is told, and who may
     * look at it.
     *
     * @param card        the real card; null only for an object with no card, such as an emblem's ability on the
     *                    stack
     * @param label       what a player in {@code mayLook} reads: normally the card's name ({@link Permanent#displayName},
     *                    so a card with no name is described), or, for a stack entry's description, that description
     * @param publicLabel what every other player reads, such as "a face-down permanent"
     * @param mayLook     the players who may look at it, fixed when the text is built; {@link #ALL} for everybody
     */
    public record ObjectRef(Card card, String label, String publicLabel, Set<UUID> mayLook) implements Segment {
        public ObjectRef {
            Objects.requireNonNull(label);
            Objects.requireNonNull(publicLabel);
            mayLook = Set.copyOf(mayLook);
        }

        /** A reference read by its card's name ({@link Permanent#displayName}) by the players in {@code mayLook}. */
        public ObjectRef(Card card, String publicLabel, Set<UUID> mayLook) {
            this(card, Permanent.displayName(card), publicLabel, mayLook);
        }

        /** A reference to {@code card} that every player may look at: it always reads as the card's name. */
        public static ObjectRef visible(Card card) {
            String name = Permanent.displayName(card);
            return new ObjectRef(card, name, name, ALL);
        }

        /** Whether {@code viewerId}, or nobody in particular when null, may look at the object. */
        public boolean mayBeSeenBy(UUID viewerId) {
            return mayLook.contains(EVERYONE) || viewerId != null && mayLook.contains(viewerId);
        }

        /** What {@code viewerId}, or nobody in particular when null, reads for this object. */
        public String renderFor(UUID viewerId) {
            return mayBeSeenBy(viewerId) ? label : publicLabel;
        }

        /** What every player may read for this object: its public label unless every player may look at it. */
        public String renderPublic() {
            return renderFor(null);
        }
    }

    /** Text with no reference. */
    public static GameText plain(String text) {
        return new GameText(List.of(new Plain(text)));
    }

    /** Text that is just {@code ref}. */
    public static GameText of(ObjectRef ref) {
        return new GameText(List.of(ref));
    }

    /** Text that is {@code ref} followed by {@code rest}, such as "Exalted Angel has shroud". */
    public static GameText of(ObjectRef ref, String rest) {
        return builder().ref(ref).text(rest).build();
    }

    /** Text with nothing in it. */
    public static GameText empty() {
        return EMPTY;
    }

    /** {@code refs} in order, separated by {@code delimiter}, or {@code ifEmpty} when there are none. */
    public static GameText join(List<ObjectRef> refs, String delimiter, String ifEmpty) {
        if (refs.isEmpty()) {
            return plain(ifEmpty);
        }
        Builder text = builder();
        for (int i = 0; i < refs.size(); i++) {
            text.text(i == 0 ? "" : delimiter).ref(refs.get(i));
        }
        return text.build();
    }

    /** A builder that joins fixed text and references in order. */
    public static Builder builder() {
        return new Builder();
    }

    /** This text as {@code viewerId} reads it: each reference by its name if that player may look at it. */
    public String renderFor(UUID viewerId) {
        StringBuilder text = new StringBuilder();
        for (Segment segment : segments) {
            switch (segment) {
                case Plain plain -> text.append(plain.value());
                case ObjectRef ref -> text.append(ref.renderFor(viewerId));
            }
        }
        return text.toString();
    }

    /** This text as every player may read it: a hidden object by its public label. */
    public String renderPublic() {
        return renderFor(null);
    }

    /**
     * Whether every player reads this text alike: it holds no reference to an object only some players may look at,
     * so its {@link #renderPublic()} is what each player reads.
     */
    public boolean isSameForEveryone() {
        return segments.stream().noneMatch(segment -> segment instanceof ObjectRef ref && !ref.mayBeSeenBy(null));
    }

    /** The public rendering, so logging a {@code GameText} never names a hidden object. */
    @Override
    public String toString() {
        return renderPublic();
    }

    /** Builds a {@link GameText} part by part. */
    public static final class Builder {

        private final List<Segment> segments = new ArrayList<>();

        private Builder() {
        }

        /** Appends fixed text; empty text adds nothing. */
        public Builder text(String value) {
            if (!value.isEmpty()) {
                segments.add(new Plain(value));
            }
            return this;
        }

        /** Appends a reference. */
        public Builder ref(ObjectRef ref) {
            segments.add(Objects.requireNonNull(ref));
            return this;
        }

        /** Appends every part of {@code text}. */
        public Builder append(GameText text) {
            segments.addAll(text.segments());
            return this;
        }

        /** The text built so far. */
        public GameText build() {
            return new GameText(segments);
        }
    }
}
