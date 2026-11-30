package com.g12k.papai;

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

    private Chapter(int number, String name, int first, int second, int weather, int... landmarks) {
        this.number = number;
        this.name = name;
        this.first = first;
        this.second = second;
        this.weather = weather;
        this.landmarks = landmarks;
        this.difficulty = 1f + (number - 1) * 0.25f;
        this.boss = number == COUNT;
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

    /** What the phase shows, in order, for the validation menu of the dev build. */
    String[] plan() {
        String[] run = {"CORRIDA NO BAIRRO", Stages.label(first), "TRAVESSIA", "CARRO, AVIÃO OU JIPE", Stages.label(second),
                boss ? "O VILÃO NO PORTÃO" : "CHEGADA NA ESCOLA", "ESCOLA: 1 BÔNUS DE APRENDER", "ALMOÇO"};
        String[] all = new String[run.length + (number == 1 ? 0 : 1) + (boss ? 1 : 0)];
        int n = 0;
        if (number > 1) all[n++] = "NOITE E MANHÃ: DORMIR, ACORDAR, 1 ROTINA";
        for (String step : run) all[n++] = step;
        if (boss) all[n] = "JANTAR E DORMIR";
        return all;
    }
}
