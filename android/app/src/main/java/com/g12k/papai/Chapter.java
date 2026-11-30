package com.g12k.papai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One of the 5 phases of the journey to school. Each phase is always the same story, in the same order (a small child
 * needs to know what comes next): its two adventures on foot, its weather and its famous places. Only the bonus
 * screens are drawn at random. Each phase is a bit harder than the one before. No Android classes.
 */
final class Chapter {
    static final int COUNT = 5;

    final int number;
    final String name;
    /** The two special stages on the way on foot: the first near the park, the second in the last neighborhood. */
    final int first, second;
    final int weather;
    /** The famous places far behind the houses, in this order. */
    final int[] landmarks;
    /** 1 in the first phase, up to 2 in the last: more traffic, more obstacles. */
    final float difficulty;
    /** The last phase: the boss is waiting at the school gate. */
    final boolean boss;
    /** The crossing at the school node: the traffic light stage (Node.NONE would keep the old crossing inside RUA 2). */
    static final int CROSSING = Stages.TRAFFIC;
    /** The map of the phase: everything the child plays, in order (see MapState). */
    final List<Node> nodes;

    private Chapter(int number, String name, int first, int second, int weather, int... landmarks) {
        this.number = number;
        this.name = name;
        this.first = first;
        this.second = second;
        this.weather = weather;
        this.landmarks = landmarks;
        this.difficulty = 1f + (number - 1) * 0.25f;
        this.boss = number == COUNT;
        this.nodes = Collections.unmodifiableList(buildNodes());
    }

    /** ACORDAR, MANHÃ (not in phase 1), RUA, the first adventure, RUA 2, the second adventure, ESCOLA, AULA, ALMOÇO, NOITE. */
    private List<Node> buildNodes() {
        List<Node> n = new ArrayList<>();
        n.add(new Node(NodeKind.WAKE, "ACORDAR"));
        if (number > 1) n.add(new Node(NodeKind.MORNING, "MANHÃ"));
        n.add(new Node(NodeKind.RUN, "RUA"));
        n.add(new Node(NodeKind.ADVENTURE, Stages.label(first), first));
        n.add(new Node(NodeKind.RUN2, "RUA 2"));
        n.add(new Node(NodeKind.ADVENTURE, Stages.label(second), second));
        n.add(new Node(NodeKind.SCHOOL, "ESCOLA", CROSSING));
        n.add(new Node(NodeKind.CLASS, "AULA"));
        n.add(new Node(NodeKind.LUNCH, "ALMOÇO"));
        n.add(new Node(NodeKind.NIGHT, "NOITE"));
        return n;
    }

    /** The index of the first node of that kind, or -1. */
    int indexOf(NodeKind kind) {
        for (int i = 0; i < nodes.size(); i++) if (nodes.get(i).kind == kind) return i;
        return -1;
    }

    /** Phase `number` (clamped to 1..5). */
    static Chapter of(int number) {
        switch (Math.max(1, Math.min(COUNT, number))) {
            case 1:
                return new Chapter(1, "O BAIRRO", Stages.BOTTLE, Stages.TAXI, Weather.DAY,
                        Landmarks.SUGARLOAF, Landmarks.NEW_YORK_SKYLINE, Landmarks.EIFFEL_TOWER, Landmarks.BIG_BEN);
            case 2:
                return new Chapter(2, "A FAZENDA", Stages.FARM_RIDE, Stages.BRIDGE, Weather.SUNSET,
                        Landmarks.WINDMILLS_HOLLAND, Landmarks.LEANING_TOWER_PISA, Landmarks.COLOSSEUM, Landmarks.MOUNT_FUJI);
            case 3:
                return new Chapter(3, "A PRAIA", Stages.BOAT, Stages.DIVE, Weather.DAY,
                        Landmarks.STATUE_OF_LIBERTY, Landmarks.SYDNEY_OPERA, Landmarks.GOLDEN_GATE, Landmarks.SAGRADA_FAMILIA);
            case 4:
                return new Chapter(4, "CIDADE GRANDE", Stages.CITY_RIDE, Stages.MONSTERS, Weather.NIGHT,
                        Landmarks.NEW_YORK_SKYLINE, Landmarks.ARC_DE_TRIOMPHE, Landmarks.TAJ_MAHAL, Landmarks.BIG_BEN);
            default:
                return new Chapter(5, "O ESPAÇO", Stages.SPACE, Stages.MOON, Weather.SNOW,
                        Landmarks.PYRAMIDS, Landmarks.GREAT_WALL, Landmarks.EIFFEL_TOWER, Landmarks.SUGARLOAF);
        }
    }

    /** What each node of the map plays, in order, for the validation menu of the dev build. */
    String[] plan() {
        String[] out = new String[nodes.size()];
        for (int i = 0; i < out.length; i++) out[i] = describe(nodes.get(i));
        return out;
    }

    private String describe(Node n) {
        switch (n.kind) {
            case WAKE: return "ACORDAR";
            case MORNING: return number == 2 ? "MANHÃ: CAFÉ" : "MANHÃ: 1 ROTINA";
            case RUN: return "RUA: ATÉ O PARQUE";
            case ADVENTURE: return n.label;
            case RUN2: return "RUA 2: CARRO OU JIPE";
            case SCHOOL: return (CROSSING != Node.NONE ? "ESCOLA: SEMÁFORO" : "ESCOLA") + (boss ? ", VILÃO" : "");
            case CLASS: return "AULA: 1 BÔNUS";
            case LUNCH: return "ALMOÇO";
            default: return boss ? "NOITE: JANTAR, DORMIR" : "NOITE: DORMIR";
        }
    }
}
