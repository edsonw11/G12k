package com.g12k.papai;

/** What a node of the chapter map plays. The order of the day: wake up, morning, the way to school, the school, the night. */
enum NodeKind {
    /** ACORDAR: the boy wakes up (the story start of every day). */
    WAKE,
    /** MANHÃ: one morning routine screen (breakfast in chapter 2, then the others in turn; none in chapter 1). */
    MORNING,
    /** RUA: the run on foot, from the house to the park. */
    RUN,
    /** AVENTURA: one special stage of the chapter. */
    ADVENTURE,
    /** RUA 2: from the park to the school stop: the crossing, the cars, the airport flight, the police fine. */
    RUN2,
    /** ESCOLA: the arrival (the traffic light crossing when it exists, the boss at the gate in the last chapter). */
    SCHOOL,
    /** AULA: one learning screen. */
    CLASS,
    /** ALMOÇO: lunch at the school. */
    LUNCH,
    /** NOITE: going to sleep (dinner first in the last chapter). */
    NIGHT
}
