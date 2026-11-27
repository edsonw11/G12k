package com.g12k.papai;

import java.util.List;
import java.util.Random;

/**
 * One of the 5 phases of the journey to school. Every time a phase is played it draws two adventures on foot from the
 * whole pool (never the ones just played), a weather and gets a bit harder than the one before. No Android classes.
 */
final class Chapter {
    static final int COUNT = 5;

    final int number;
    final String name;
    /** The two special stages on the way on foot: the first near the park, the second in the last neighborhood. */
    final int first, second;
    final int weather;
    /** 1 in the first phase, up to 2 in the last: more traffic, more obstacles. */
    final float difficulty;
    /** The last phase: the boss is waiting at the school gate. */
    final boolean boss;

    private Chapter(int number, int first, int second, int weather) {
        this.number = number;
        this.first = first;
        this.second = second;
        this.weather = weather;
        this.difficulty = 1f + (number - 1) * 0.25f;
        this.boss = number == COUNT;
        this.name = boss ? "O GRANDE DESAFIO" : name(first);
    }

    /** The phase is named after its first adventure. */
    static String name(int stage) {
        switch (stage) {
            case Stages.BOTTLE: return "A HORA DO LANCHE";
            case Stages.TAXI: return "O PEQUENO TAXISTA";
            case Stages.POLICE_CAR: return "A PATRULHA";
            case Stages.FARM_RIDE: return "A FAZENDA";
            case Stages.CITY_RIDE: return "A CIDADE";
            case Stages.BRIDGE: return "A PONTE DO RIO";
            case Stages.MONSTERS: return "A INVASÃO DOS MONSTROS";
            case Stages.BOAT: return "O MAR";
            case Stages.DIVE: return "O FUNDO DO MAR";
            case Stages.SPACE: return "VIAGEM AO ESPAÇO";
            case Stages.MOON: return "PASSEIO NA LUA";
            default: return "A AVENTURA";
        }
    }

    /**
     * Phase `number` (1..5). `recent` are the adventures played lately (oldest first): they are avoided, so phase after
     * phase the child sees new things. The two picks are added to `recent`.
     */
    static Chapter make(int number, Random rnd, List<Integer> recent) {
        int n = Math.max(1, Math.min(COUNT, number));
        int first = pick(rnd, recent, -1), second = pick(rnd, recent, first);
        recent.add(first);
        recent.add(second);
        while (recent.size() > Stages.ON_FOOT.length - 3) recent.remove(0);
        return new Chapter(n, first, second, Weather.random(rnd, n));
    }

    private static int pick(Random rnd, List<Integer> recent, int not) {
        int[] pool = Stages.ON_FOOT;
        for (int tries = 0; tries < 40; tries++) {
            int k = pool[rnd.nextInt(pool.length)];
            if (k != not && !recent.contains(k)) return k;
        }
        for (int k : pool) if (k != not) return k;
        return pool[0];
    }
}
