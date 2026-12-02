package com.g12k.papai.finale;

import java.util.ArrayList;
import java.util.List;

import com.g12k.papai.finale.CreditsRoll.Line;

/** The text of the end credits (English, "cast" style): only the characters of the game, no brand and no real person. */
public final class CreditsCast {
    private CreditsCast() {
    }

    public static List<Line> lines() {
        List<Line> l = new ArrayList<>();
        l.add(new Line(CreditsRoll.TITLE, "PAPAI VAI ME LEVAR"));
        l.add(new Line(CreditsRoll.TITLE, "À ESCOLA"));
        l.add(new Line(CreditsRoll.GAP, ""));
        l.add(new Line(CreditsRoll.HEADING, "STARRING"));
        l.add(new Line(CreditsRoll.NAME, "THE BOY"));
        l.add(new Line(CreditsRoll.GAP, ""));
        l.add(new Line(CreditsRoll.HEADING, "WITH"));
        for (String n : new String[]{"PAPAI", "MAMÃE", "VOVÓ", "VOVÔ", "TIA", "PEDRO", "BIA"}) l.add(new Line(CreditsRoll.NAME, n));
        l.add(new Line(CreditsRoll.GAP, ""));
        l.add(new Line(CreditsRoll.HEADING, "AS THE VILLAIN"));
        l.add(new Line(CreditsRoll.NAME, "DOUTOR PARAFUSO"));
        l.add(new Line(CreditsRoll.GAP, ""));
        l.add(new Line(CreditsRoll.HEADING, "AND"));
        l.add(new Line(CreditsRoll.NAME, "THE TEACHERS"));
        l.add(new Line(CreditsRoll.NAME, "THE LITTLE FRIENDS"));
        l.add(new Line(CreditsRoll.GAP, ""));
        l.add(new Line(CreditsRoll.GAP, ""));
        l.add(new Line(CreditsRoll.THANKS, "THANK YOU"));
        l.add(new Line(CreditsRoll.THANKS, "FOR PLAYING"));
        return l;
    }
}
