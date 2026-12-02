package com.g12k.papai;

/**
 * One node of the chapter map: what it plays, the short name on the map banner and, for an adventure, its stage.
 * A node only opens the screens it announces (see announces): nothing else may start while it is played. No Android classes.
 */
final class Node {
    final NodeKind kind;
    final String label;
    /** The stage of an ADVENTURE, or the crossing stage of the SCHOOL (NONE when there is none). */
    final int stage;
    static final int NONE = -1;

    Node(NodeKind kind, String label, int stage) {
        this.kind = kind;
        this.label = label;
        this.stage = stage;
    }

    Node(NodeKind kind, String label) {
        this(kind, label, NONE);
    }

    boolean isRun() {
        return kind == NodeKind.RUN || kind == NodeKind.RUN2;
    }

    /**
     * True when this node may open that screen: a bonus kind (Bonuses) or a stage kind (Stages). The runs announce only the
     * scenes of their own ride (the airport flight, the police fine), shown behind a passage with their name.
     */
    boolean announces(boolean isStage, int kind) {
        switch (this.kind) {
            case WAKE: return !isStage && kind == Bonuses.WAKE;
            case MORNING: return !isStage && Bonuses.in(Bonuses.ROUTINE, kind);
            case RUN:
            case RUN2: return isStage && (kind == Stages.FLIGHT || kind == Stages.HELICOPTER || kind == Stages.FINE || kind == Stages.FINE_CLASSIC_CAR);
            case ADVENTURE: return isStage && kind == stage;
            case SCHOOL: return isStage && (kind == Stages.BOSS || kind == Stages.FINALE || (stage != NONE && kind == stage));
            case CLASS: return !isStage && Bonuses.in(Bonuses.SCHOOL, kind);
            case LUNCH: return !isStage && kind == Bonuses.LUNCH;
            case NIGHT: return !isStage && (kind == Bonuses.SLEEP || kind == Bonuses.DINNER);
            default: return false;
        }
    }
}
